package org.btuk.minecraft.config;

import lombok.extern.java.Log;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;

/**
 * A series of utils for handling file IO of config files, including generation, loading and saving.
 */
@Log
public class ConfigUtils {

    /**
     * Saves a given config file from the plugin's resources to the plugin's data folder if the given file does not exist there already.
     * @param plugin An instance of the plugin for which this config is of
     * @param resourcePath The filename of the resource, or path to the file relative to the plugin's data folder
     */
    public static void generateConfig(JavaPlugin plugin, String resourcePath) {
        File file = new File(plugin.getDataFolder(), resourcePath);
        if (!file.exists()) {
            plugin.saveResource(resourcePath, false);
        }
    }

    /**
     * Loads a Yaml config file from the plugin's data folder and returns a FileConfiguration object for that config.
     * @param plugin An instance of the plugin for which this config is of
     * @param resourcePath The filename of the resource, or path to the file relative to the plugin's data folder
     * @return A FileConfiguration object for the given Yaml config, or null if the file does not exist.
     */
    public static FileConfiguration loadYamlConfig(JavaPlugin plugin, String resourcePath) {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), resourcePath));
        
        InputStream defConfigStream = plugin.getResource(resourcePath);
        if (defConfigStream == null) {
            return null;
        }

        config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(defConfigStream, StandardCharsets.UTF_8)));
        return config;
    }

    /**
     * Updates the given config to the file system
     * @param config The config to save
     * @param plugin A reference to the plugin
     * @param filename The filename, or path to the file relative to the plugin's data folder to save to
     */
    public static void saveConfig(FileConfiguration config, JavaPlugin plugin, String filename) {
        saveConfig(config, new File(plugin.getDataFolder(), filename));
    }

    /**
     * Updates the given config to the file system
     * @param config The config to save
     * @param configFile The location of the file to save to
     */
    public static void saveConfig(FileConfiguration config, File configFile) {
        try {
            config.save(configFile);
        } catch (IOException ex) {
            log.log(Level.SEVERE, "Could not save config to " + configFile, ex);
        }
    }
}
