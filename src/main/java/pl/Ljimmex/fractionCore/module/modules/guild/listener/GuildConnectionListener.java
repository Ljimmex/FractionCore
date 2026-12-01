package pl.Ljimmex.fractionCore.module.modules.guild.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import pl.Ljimmex.fractionCore.module.modules.guild.service.GuildService;

public class GuildConnectionListener implements Listener {

    private final GuildService guildService;

    public GuildConnectionListener(GuildService guildService) {
        this.guildService = guildService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        guildService.refreshPlayerCache(event.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        guildService.invalidatePlayerCache(event.getPlayer().getUniqueId());
    }
}
