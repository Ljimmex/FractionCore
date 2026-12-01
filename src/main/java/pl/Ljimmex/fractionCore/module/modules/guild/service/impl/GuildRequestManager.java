package pl.Ljimmex.fractionCore.module.modules.guild.service.impl;

import org.bukkit.entity.Player;
import pl.Ljimmex.fractionCore.database.entity.Guild;
import pl.Ljimmex.fractionCore.database.entity.GuildJoinRequest;
import pl.Ljimmex.fractionCore.database.entity.PlayerData;
import pl.Ljimmex.fractionCore.lang.MessageType;
import pl.Ljimmex.fractionCore.lang.PlaceholderContext;
import pl.Ljimmex.fractionCore.util.TimeUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public class GuildRequestManager {

    private final GuildContext context;
    private final GuildJoinManager joinManager;

    public GuildRequestManager(GuildContext context, GuildJoinManager joinManager) {
        this.context = context;
        this.joinManager = joinManager;
    }

    public boolean sendRequestList(Player player) {
        RequestListResult result = fetchRequestList(player);
        renderRequestList(player, result);
        return result.success();
    }

    public RequestListResult fetchRequestList(Player player) {
        try {
            PlayerData data = context.getOrCreatePlayerData(player);
            if (data.getGuildId() == null) {
                return RequestListResult.error("guild.no_guild", PlaceholderContext.of(player));
            }
            if (!context.isLeaderOrCoLeader(data.getRank())) {
                return RequestListResult.error("guild.requests.error_no_permission", PlaceholderContext.of(player));
            }
            UUID guildId = data.getGuildId();
            Optional<Guild> guildOpt = context.guildDao.findById(guildId);
            String guildName = guildOpt.map(Guild::getName).orElse("?");
            String tag = guildOpt.map(Guild::getTag).orElse("?");
            List<RequestListEntry> requests = new java.util.ArrayList<>();
            for (GuildJoinRequest request : context.guildJoinRequestDao.findByGuild(guildId)) {
                String requesterName = context.playerDao.findByUuid(request.getPlayerUuid())
                        .map(PlayerData::getName)
                        .orElse("?");
                requests.add(new RequestListEntry(requesterName, request.getRequestedAt()));
            }
            return new RequestListResult(true, guildName, tag, List.copyOf(requests), null, PlaceholderContext.empty());
        } catch (SQLException e) {
            context.plugin.getLogger().severe("Failed to list join requests: " + e.getMessage());
            return RequestListResult.error("guild.create.error_generic", PlaceholderContext.of(player));
        }
    }

    public void renderRequestList(Player player, RequestListResult result) {
        if (!result.success()) {
            context.send(player, result.errorKey(), MessageType.ERROR, result.errorContext());
            return;
        }
        String guildName = result.guildName();
        String tag = result.tag();
        List<RequestListEntry> requests = result.requests();
        if (requests.isEmpty()) {
            context.send(player, "guild.requests.empty", MessageType.INFO,
                    PlaceholderContext.of(player).with("guild", guildName).with("tag", tag));
            return;
        }
        context.send(player, "guild.requests.header", MessageType.INFO,
                PlaceholderContext.of(player).with("guild", guildName).with("tag", tag).with("count", requests.size()));
        for (RequestListEntry request : requests) {
            context.send(player, "guild.requests.entry", MessageType.INFO,
                    PlaceholderContext.of(player)
                            .with("player", request.playerName())
                            .with("date", context.formatDate(request.requestedAt())));
        }
    }

    public CompletableFuture<RequestListResult> sendRequestListAsync(Player player) {
        return context.databaseExecutor.supplyAsync(() -> fetchRequestList(player));
    }

    public CompletableFuture<AcceptRequestResult> acceptJoinRequestAsync(Player player, String targetName) {
        return context.databaseExecutor.supplyAsync(() -> prepareAcceptJoinRequest(player, targetName));
    }

    private AcceptRequestResult prepareAcceptJoinRequest(Player player, String targetName) {
        try {
            PlayerData data = context.getOrCreatePlayerData(player);
            if (data.getGuildId() == null) {
                return AcceptRequestResult.error("guild.no_guild", PlaceholderContext.of(player));
            }
            if (!context.isLeaderOrCoLeader(data.getRank())) {
                return AcceptRequestResult.error("guild.joinaccept.error_no_permission", PlaceholderContext.of(player));
            }
            UUID guildId = data.getGuildId();
            Optional<Guild> guildOpt = context.guildDao.findById(guildId);
            if (guildOpt.isEmpty()) {
                return AcceptRequestResult.error("guild.not_found", PlaceholderContext.of(player));
            }
            Guild guild = guildOpt.get();
            Optional<PlayerData> targetOpt = context.resolveTargetData(targetName);
            if (targetOpt.isEmpty()) {
                return AcceptRequestResult.error("guild.not_member", PlaceholderContext.of(player).with("player", targetName));
            }
            PlayerData targetData = targetOpt.get();
            if (context.guildJoinRequestDao.find(guildId, targetData.getUuid()).isEmpty()) {
                return AcceptRequestResult.error("guild.joinaccept.error_no_request",
                        PlaceholderContext.of(player).with("player", targetData.getName()));
            }

            GuildJoinManager.JoinCheckResult check = joinManager.canJoinGuild(targetData.getUuid(), targetData, guildId);
            if (!check.allowed()) {
                PlaceholderContext ctx = PlaceholderContext.of(player).with("player", targetData.getName());
                if (check.key().equals("guild.join.error_cooldown")) {
                    int cooldownMinutes = context.guildConfig.getInt("member-management.cooldown-minutes-after-leave", 1440);
                    long remaining = Math.max(0, cooldownMinutes - (TimeUtil.currentEpochSeconds() - targetData.getLeftGuildAt()) / 60);
                    ctx.with("minutes", remaining);
                }
                return AcceptRequestResult.error(check.key(), ctx);
            }
            return new AcceptRequestResult(true, guild, targetData.getUuid(), targetData.getName(), null, PlaceholderContext.empty());
        } catch (SQLException e) {
            context.plugin.getLogger().severe("Failed to accept join request: " + e.getMessage());
            return AcceptRequestResult.error("guild.create.error_generic", PlaceholderContext.of(player));
        }
    }

    public CompletableFuture<DeclineRequestResult> declineJoinRequestAsync(Player player, String targetName) {
        return context.databaseExecutor.supplyAsync(() -> prepareDeclineJoinRequest(player, targetName));
    }

    private DeclineRequestResult prepareDeclineJoinRequest(Player player, String targetName) {
        try {
            PlayerData data = context.getOrCreatePlayerData(player);
            if (data.getGuildId() == null) {
                return DeclineRequestResult.error("guild.no_guild", PlaceholderContext.of(player));
            }
            if (!context.isLeaderOrCoLeader(data.getRank())) {
                return DeclineRequestResult.error("guild.joindecline.error_no_permission", PlaceholderContext.of(player));
            }
            Optional<PlayerData> targetOpt = context.resolveTargetData(targetName);
            if (targetOpt.isEmpty()) {
                return DeclineRequestResult.error("guild.not_member", PlaceholderContext.of(player).with("player", targetName));
            }
            PlayerData targetData = targetOpt.get();
            if (context.guildJoinRequestDao.find(data.getGuildId(), targetData.getUuid()).isEmpty()) {
                return DeclineRequestResult.error("guild.joindecline.error_no_request",
                        PlaceholderContext.of(player).with("player", targetData.getName()));
            }
            context.guildJoinRequestDao.delete(data.getGuildId(), targetData.getUuid());
            return new DeclineRequestResult(true, targetData.getName(), null, PlaceholderContext.empty());
        } catch (SQLException e) {
            context.plugin.getLogger().severe("Failed to decline join request: " + e.getMessage());
            return DeclineRequestResult.error("guild.create.error_generic", PlaceholderContext.of(player));
        }
    }

    public record RequestListEntry(String playerName, long requestedAt) {
    }

    public record RequestListResult(boolean success, String guildName, String tag, List<RequestListEntry> requests,
                                    String errorKey, PlaceholderContext errorContext) {
        public static RequestListResult error(String key, PlaceholderContext context) {
            return new RequestListResult(false, "?", "?", List.of(), key, context);
        }
    }

    public record AcceptRequestResult(boolean success, Guild guild, UUID targetUuid, String targetName,
                                      String errorKey, PlaceholderContext errorContext) {
        public static AcceptRequestResult error(String key, PlaceholderContext context) {
            return new AcceptRequestResult(false, null, null, null, key, context);
        }
    }

    public record DeclineRequestResult(boolean success, String targetName, String errorKey,
                                       PlaceholderContext errorContext) {
        public static DeclineRequestResult error(String key, PlaceholderContext context) {
            return new DeclineRequestResult(false, null, key, context);
        }
    }
}
