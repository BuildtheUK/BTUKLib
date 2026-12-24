package org.btuk.minecraft.config;

import lombok.extern.java.Log;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.logging.Level;

/**
 * A series of utils for handling file IO of config files, including generation, loading and saving.
 */
@Log
public class ConfigUtils {

    /**
     * Saves a given config file from the plugin's resources to the plugin's data folder if the given file does not
     * exist there already.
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
        
        InputStream configStream = plugin.getResource(resourcePath);
        if (configStream == null) {
            return null;
        }

        config.setDefaults(YamlConfiguration.loadConfiguration(new InputStreamReader(configStream, StandardCharsets.UTF_8)));
        return config;
    }

    /**
     * Loads the given Yaml config file from the given plugin's resources and returns the full list of keys.
     * The keys will also include any keys which have a null value, which Bukkit's loader does not do.
     * @param plugin An instance of the plugin for which this config is of
     * @param resourcePath The filename of the resource, or path to the file relative to the plugin's data folder
     * @return A Set of config keys present in the config
     */
    public static Set<String> loadDefaultConfigKeys(JavaPlugin plugin, String resourcePath) {
        InputStream resource = plugin.getResource(resourcePath);
        if (resource == null) {
            throw new IllegalStateException("Config resource not found: " + resourcePath);
        }

        try (InputStreamReader reader = new InputStreamReader(resource, StandardCharsets.UTF_8)) {
            return ConfigUtils.getConfigKeys(reader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read config resource: " + resourcePath, exception);
        }
    }

    /**
     * Loads the given Yaml config file from the reader returns the full list of keys.
     * The keys will also include any keys which have a null value, which Bukkit's loader does not do.
     * @param reader An IO reader to read the config from, which should be a reader for a Yaml config
     * @return A Set of config keys present in the config
     */
    private static Set<String> getConfigKeys(Reader reader) {
        Node root = new Yaml().compose(reader);
        if (!(root instanceof MappingNode)) {
            throw new IllegalArgumentException("Config resource must contain a YAML mapping at its root");
        }

        Set<String> keys = new HashSet<>();
        collectConfigKeys(root, "", keys, Collections.newSetFromMap(new IdentityHashMap<>()));
        return keys;
    }

    /**
     * Recursively collects dotted paths for the keys in YAML mapping nodes.
     * Includes mapping paths and keys with null values. The ancestor set prevents recursive aliases from causing
     * infinite recursion.
     *
     * @param node the YAML node to inspect
     * @param parentPath the dotted path of the parent mapping, or an empty string for the root
     * @param keys the set to which discovered paths are added
     * @param ancestors the identity-based set tracking mapping nodes on the active recursion path to prevent cycles
     */
    private static void collectConfigKeys(Node node, String parentPath, Set<String> keys, Set<Node> ancestors) {
        if (!(node instanceof MappingNode mapping) || !ancestors.add(node)) {
            return;
        }

        try {
            for (NodeTuple entry : mapping.getValue()) {
                if (!(entry.getKeyNode() instanceof ScalarNode keyNode)) {
                    throw new IllegalArgumentException("Config resource contains a non-scalar YAML key");
                }

                String path = parentPath.isEmpty()
                        ? keyNode.getValue()
                        : parentPath + "." + keyNode.getValue();
                keys.add(path);
                collectConfigKeys(entry.getValueNode(), path, keys, ancestors);
            }
        } finally {
            ancestors.remove(node);
        }
    }

    /**
     * Saves the given config to the file system
     * @param config The config to save
     * @param plugin A reference to the plugin
     * @param filename The filename, or path to the file relative to the plugin's data folder to save to
     */
    public static void saveConfig(FileConfiguration config, JavaPlugin plugin, String filename) {
        saveConfig(config, new File(plugin.getDataFolder(), filename));
    }

    /**
     * Saves the given config to the file system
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
