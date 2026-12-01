package pl.Ljimmex.fractionCore.module.modules;

import org.bukkit.plugin.java.JavaPlugin;
import pl.Ljimmex.fractionCore.module.BaseModule;
import pl.Ljimmex.fractionCore.module.ModuleState;
import pl.Ljimmex.fractionCore.module.modules.guild.listener.CuboidProtectionListener;
import pl.Ljimmex.fractionCore.module.modules.guild.service.GuildService;

import java.util.List;

public class CuboidModule extends BaseModule {

    private GuildService guildService;

    public CuboidModule(JavaPlugin plugin) {
        super(plugin);
    }

    @Override
    public String getName() {
        return "cuboid";
    }

    @Override
    public List<String> getDependencies() {
        return List.of("guild");
    }

    @Override
    public void onEnable() {
        registerProtectionListener();
    }

    public void registerProtectionListener(GuildService guildService) {
        this.guildService = guildService;
        if (getState() == ModuleState.RUNNING) {
            unregisterAll();
            registerProtectionListener();
        }
    }

    private void registerProtectionListener() {
        if (guildService == null || guildService.getCuboidManager() == null) {
            return;
        }
        registerListener(new CuboidProtectionListener(guildService.getCuboidManager(), guildService.getLangManager()));
    }

    @Override
    public void onDisable() {
        unregisterAll();
    }
}
