package pl.Ljimmex.fractionCore.module;

import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class BaseModule {

    private final JavaPlugin plugin;
    private ModuleState state = ModuleState.DISABLED;
    private final List<Listener> listeners = new ArrayList<>();

    protected BaseModule(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public abstract String getName();

    public List<String> getDependencies() {
        return Collections.emptyList();
    }

    public boolean isEnabledByDefault() {
        return true;
    }

    public final JavaPlugin getPlugin() {
        return plugin;
    }

    public final ModuleState getState() {
        return state;
    }

    public final void setState(ModuleState state) {
        this.state = state;
    }

    public abstract void onEnable();

    public abstract void onDisable();

    public void onReload() {
        unregisterAll();
        onDisable();
        onEnable();
    }

    protected final void registerListener(Listener listener) {
        if (!listeners.contains(listener)) {
            plugin.getServer().getPluginManager().registerEvents(listener, plugin);
            listeners.add(listener);
        }
    }

    protected final void unregisterListeners() {
        for (Listener listener : new ArrayList<>(listeners)) {
            HandlerList.unregisterAll(listener);
        }
        listeners.clear();
    }

    public final void unregisterAll() {
        unregisterListeners();
    }

    public final List<Listener> getRegisteredListeners() {
        return new ArrayList<>(listeners);
    }
}
