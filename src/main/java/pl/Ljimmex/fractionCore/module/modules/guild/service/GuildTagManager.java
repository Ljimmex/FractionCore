package pl.Ljimmex.fractionCore.module.modules.guild.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;
import org.bukkit.scoreboard.Team;
import pl.Ljimmex.fractionCore.config.ModuleConfig;
import pl.Ljimmex.fractionCore.database.async.DatabaseExecutor;
import pl.Ljimmex.fractionCore.database.dao.GuildDao;
import pl.Ljimmex.fractionCore.database.dao.PlayerDao;
import pl.Ljimmex.fractionCore.database.entity.Guild;
import pl.Ljimmex.fractionCore.database.entity.GuildRank;
import pl.Ljimmex.fractionCore.database.entity.PlayerData;
import pl.Ljimmex.fractionCore.module.modules.guild.service.impl.GuildRelationManager;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public class GuildTagManager {

    private final JavaPlugin plugin;
    private final DatabaseExecutor databaseExecutor;
    private final PlayerDao playerDao;
    private final GuildDao guildDao;
    private final ModuleConfig guildConfig;
    private final GuildRelationManager relationManager;
    private final Map<UUID, Scoreboard> scoreboards = new HashMap<>();

    public GuildTagManager(JavaPlugin plugin, DatabaseExecutor databaseExecutor, PlayerDao playerDao, GuildDao guildDao,
                           ModuleConfig guildConfig, GuildRelationManager relationManager) {
        this.plugin = plugin;
        this.databaseExecutor = databaseExecutor;
        this.playerDao = playerDao;
        this.guildDao = guildDao;
        this.guildConfig = guildConfig;
        this.relationManager = relationManager;
    }

    public void updatePlayerTag(Player player) {
        scheduleUpdate(Set.of(player.getUniqueId()));
    }

    public void updateTagsForGuild(UUID guildId) {
        if (guildId != null) {
            scheduleUpdate(null);
        }
    }

    public void updateAllTags() {
        scheduleUpdate(null);
    }

    private void scheduleUpdate(Set<UUID> observerIds) {
        List<OnlinePlayer> onlinePlayers = Bukkit.getOnlinePlayers().stream()
                .map(player -> new OnlinePlayer(player.getUniqueId(), player.getName()))
                .toList();
        if (onlinePlayers.isEmpty()) {
            return;
        }

        databaseExecutor.supplyAsync(() -> loadTagData(onlinePlayers))
                .thenAccept(data -> Bukkit.getScheduler().runTask(plugin, () -> applyTagData(onlinePlayers, data, observerIds)))
                .exceptionally(throwable -> {
                    plugin.getLogger().log(Level.WARNING, "Failed to load guild tag data", throwable);
                    return null;
                });
    }

    private TagData loadTagData(List<OnlinePlayer> onlinePlayers) {
        try {
            Map<UUID, PlayerData> playerData = new HashMap<>();
            for (OnlinePlayer player : onlinePlayers) {
                playerDao.findByUuid(player.uuid()).ifPresent(data -> playerData.put(player.uuid(), data));
            }

            Set<UUID> guildIds = new HashSet<>();
            for (PlayerData data : playerData.values()) {
                if (data.getGuildId() != null) {
                    guildIds.add(data.getGuildId());
                }
            }

            Map<UUID, Guild> guilds = new HashMap<>();
            for (UUID guildId : guildIds) {
                guildDao.findById(guildId).ifPresent(guild -> guilds.put(guildId, guild));
                relationManager.refreshRelationsForGuild(guildId);
            }
            return new TagData(playerData, guilds);
        } catch (SQLException e) {
            throw new IllegalStateException("Could not load guild tag data", e);
        }
    }

    private void applyTagData(List<OnlinePlayer> onlinePlayers, TagData data, Set<UUID> observerIds) {
        for (OnlinePlayer observer : onlinePlayers) {
            if (observerIds != null && !observerIds.contains(observer.uuid())) {
                continue;
            }
            Player player = Bukkit.getPlayer(observer.uuid());
            if (player != null && player.isOnline()) {
                updatePlayerTag(player, onlinePlayers, data);
            }
        }
    }

    private void updatePlayerTag(Player observer, List<OnlinePlayer> onlinePlayers, TagData data) {
        PlayerData observerData = data.players().get(observer.getUniqueId());
        UUID observerGuildId = observerData != null ? observerData.getGuildId() : null;
        Scoreboard scoreboard = getOrCreateScoreboard(observer);
        Set<String> activeEntries = new HashSet<>();

        for (OnlinePlayer target : onlinePlayers) {
            PlayerData targetData = data.players().get(target.uuid());
            if (targetData == null || targetData.getGuildId() == null) {
                continue;
            }
            Guild guild = data.guilds().get(targetData.getGuildId());
            if (guild == null) {
                continue;
            }

            UUID targetGuildId = targetData.getGuildId();
            boolean sameGuild = observerGuildId != null && observerGuildId.equals(targetGuildId);
            String rankLetter = sameGuild ? getRankLetter(targetData.getRank()) : "";
            Team team = getOrCreateTeam(scoreboard, target.uuid());
            team.prefix(buildTeamPrefix(guild.getTag(), observerGuildId, targetGuildId, targetData.getRank(), rankLetter));
            team.color(resolveNameplateColor(observerGuildId, targetGuildId));
            team.addEntry(target.name());
            activeEntries.add(target.name());
        }

        for (Team team : new ArrayList<>(scoreboard.getTeams())) {
            for (String entry : new HashSet<>(team.getEntries())) {
                if (!activeEntries.contains(entry)) {
                    team.removeEntry(entry);
                }
            }
            if (team.getEntries().isEmpty()) {
                team.unregister();
            }
        }
    }

    public void clearPlayerTag(Player player) {
        Scoreboard scoreboard = scoreboards.remove(player.getUniqueId());
        if (scoreboard != null) {
            for (Team team : new ArrayList<>(scoreboard.getTeams())) {
                team.unregister();
            }
        }
        ScoreboardManager manager = Bukkit.getScoreboardManager();
        if (manager != null) {
            player.setScoreboard(manager.getMainScoreboard());
        }
        player.displayName(null);
    }

    private Scoreboard getOrCreateScoreboard(Player player) {
        return scoreboards.computeIfAbsent(player.getUniqueId(), uuid -> {
            ScoreboardManager manager = Bukkit.getScoreboardManager();
            if (manager == null) {
                return player.getScoreboard();
            }
            Scoreboard scoreboard = manager.getNewScoreboard();
            player.setScoreboard(scoreboard);
            return scoreboard;
        });
    }

    private Team getOrCreateTeam(Scoreboard scoreboard, UUID targetUuid) {
        String teamName = buildTeamName(targetUuid);
        Team team = scoreboard.getTeam(teamName);
        if (team == null) {
            team = scoreboard.registerNewTeam(teamName);
        }
        return team;
    }

    private String buildTeamName(UUID targetUuid) {
        String hex = targetUuid.toString().replace("-", "");
        String suffix = hex.substring(Math.max(0, hex.length() - 12));
        String name = "fgc" + suffix;
        return name.length() > 16 ? name.substring(0, 16) : name;
    }

    private Component buildTeamPrefix(String tag, UUID observerGuildId, UUID targetGuildId, GuildRank rank, String rankLetter) {
        String color = relationManager.getCachedColor(observerGuildId, targetGuildId);
        String colorPrefix = color != null ? color : "";
        String full;
        if (rankLetter != null && !rankLetter.isBlank()) {
            String rankColor = getRankLetterColor(rank);
            full = colorPrefix + "[" + tag + "]" + rankColor + "[" + rankLetter + "]<reset> ";
        } else {
            full = colorPrefix + "[" + tag + "]<reset> ";
        }
        try {
            String normalized = full.replace('§', '&');
            if (normalized.contains("&")) {
                normalized = legacyToMiniMessage(normalized);
            }
            return MiniMessage.miniMessage().deserialize(normalized);
        } catch (Exception e) {
            return Component.text("[" + tag + "]" + (rankLetter == null || rankLetter.isBlank() ? "" : "[" + rankLetter + "]") + " ");
        }
    }

    private String legacyToMiniMessage(String input) {
        return input
                .replace("&0", "<black>")
                .replace("&1", "<dark_blue>")
                .replace("&2", "<dark_green>")
                .replace("&3", "<dark_aqua>")
                .replace("&4", "<dark_red>")
                .replace("&5", "<dark_purple>")
                .replace("&6", "<gold>")
                .replace("&7", "<gray>")
                .replace("&8", "<dark_gray>")
                .replace("&9", "<blue>")
                .replace("&a", "<green>")
                .replace("&b", "<aqua>")
                .replace("&c", "<red>")
                .replace("&d", "<light_purple>")
                .replace("&e", "<yellow>")
                .replace("&f", "<white>")
                .replace("&k", "<obfuscated>")
                .replace("&l", "<bold>")
                .replace("&m", "<strikethrough>")
                .replace("&n", "<underlined>")
                .replace("&o", "<italic>")
                .replace("&r", "<reset>");
    }

    private NamedTextColor resolveNameplateColor(UUID observerGuildId, UUID targetGuildId) {
        String colorString = relationManager.getCachedColor(observerGuildId, targetGuildId);
        if (colorString == null || colorString.isBlank()) {
            return NamedTextColor.WHITE;
        }

        String normalized = colorString.toLowerCase(Locale.ROOT).replace("§", "&");
        NamedTextColor named = switch (normalized) {
            case "<black>", "&0" -> NamedTextColor.BLACK;
            case "<dark_blue>", "&1" -> NamedTextColor.DARK_BLUE;
            case "<dark_green>", "&2" -> NamedTextColor.DARK_GREEN;
            case "<dark_aqua>", "&3" -> NamedTextColor.DARK_AQUA;
            case "<dark_red>", "&4" -> NamedTextColor.DARK_RED;
            case "<dark_purple>", "&5" -> NamedTextColor.DARK_PURPLE;
            case "<gold>", "&6" -> NamedTextColor.GOLD;
            case "<gray>", "&7" -> NamedTextColor.GRAY;
            case "<dark_gray>", "&8" -> NamedTextColor.DARK_GRAY;
            case "<blue>", "&9" -> NamedTextColor.BLUE;
            case "<green>", "&a" -> NamedTextColor.GREEN;
            case "<aqua>", "&b" -> NamedTextColor.AQUA;
            case "<red>", "&c" -> NamedTextColor.RED;
            case "<light_purple>", "&d" -> NamedTextColor.LIGHT_PURPLE;
            case "<yellow>", "&e" -> NamedTextColor.YELLOW;
            case "<white>", "&f" -> NamedTextColor.WHITE;
            default -> null;
        };
        if (named != null) {
            return named;
        }

        String hex = colorString.replaceAll("[<>]", "").replace("&", "");
        if (hex.startsWith("#")) {
            TextColor textColor = TextColor.fromHexString(hex);
            if (textColor != null) {
                return NamedTextColor.nearestTo(textColor);
            }
        }
        return NamedTextColor.WHITE;
    }

    private String getRankLetter(GuildRank rank) {
        if (rank == null) {
            return "";
        }
        String configKey = rankConfigKey(rank);
        String defaultLetter = switch (rank) {
            case LEADER -> "L";
            case CO_LEADER -> "Z";
            case MODERATOR -> "M";
            case MEMBER -> "C";
            case RECRUIT -> "R";
        };
        String letter = guildConfig.getString("chat.rank-letters." + configKey, defaultLetter);
        return letter != null && !letter.isBlank() ? letter.toUpperCase(Locale.ROOT) : defaultLetter;
    }

    private String getRankLetterColor(GuildRank rank) {
        if (rank == null) {
            return "<white>";
        }
        String configKey = rankConfigKey(rank);
        String defaultColor = switch (rank) {
            case LEADER -> "<gold>";
            case CO_LEADER -> "<aqua>";
            case MODERATOR -> "<green>";
            case MEMBER -> "<gray>";
            case RECRUIT -> "<dark_gray>";
        };
        String color = guildConfig.getString("chat.rank-letter-colors." + configKey, defaultColor);
        return color != null && !color.isBlank() ? color : defaultColor;
    }

    private String rankConfigKey(GuildRank rank) {
        return switch (rank) {
            case LEADER -> "leader";
            case CO_LEADER -> "coleader";
            case MODERATOR -> "moderator";
            case MEMBER -> "member";
            case RECRUIT -> "recruit";
        };
    }

    private record OnlinePlayer(UUID uuid, String name) {
    }

    private record TagData(Map<UUID, PlayerData> players, Map<UUID, Guild> guilds) {
    }
}
