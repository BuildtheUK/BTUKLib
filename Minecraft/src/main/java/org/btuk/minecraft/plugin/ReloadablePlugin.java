package org.btuk.minecraft.plugin;

import lombok.Getter;
import org.btuk.minecraft.config.FieldMigration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import org.btuk.minecraft.commands.CommandManager;
import org.btuk.minecraft.commands.ReloadCommand;
import org.btuk.minecraft.config.PluginConfig;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public abstract class ReloadablePlugin extends JavaPlugin {

    @Getter
    private PluginConfig mainConfig;

    private final List<FieldMigration> mainConfigFieldMigrations;

    protected ReloadablePlugin(List<FieldMigration> mainConfigFieldMigrations) {
        this.mainConfigFieldMigrations = mainConfigFieldMigrations;
    }

    @Override
    public void onEnable() {
        this.mainConfig = new PluginConfig(this, mainConfigFieldMigrations, "config.yml");

        CommandManager commandManager = new CommandManager(this);
        commandManager.registerCommand(getReloadCommand());

        startPlugin(commandManager);

        commandManager.enableCommands();
    }

    @Override
    public void onDisable() {
        // Run any logic required before disabling the plugin.
    }

    /**
     * Reloads the config.
     */
    public void reload() {
        if (mainConfig != null) {
            this.mainConfig.reload();
        }
    }

    @Override @Deprecated(since = "1.2.0 of BTUKLib")
    public @NotNull FileConfiguration getConfig() throws IllegalCallerException {
        throw new IllegalCallerException("You should use the custom config mechanism");
    }

    /**
     * Method to start the plugin.
     *
     * @param commandManager the commands manager to register commands with.
     */
    protected abstract void startPlugin(CommandManager commandManager);

    protected abstract ReloadCommand getReloadCommand();
}
