package org.btuk.minecraft.config;

import lombok.extern.java.Log;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Generic configuration manager for a given config which it represents,
 * capable of managing the lifecycle of the default config or other config as located in the plugin's resources.
 */
@Log
public class PluginConfig {

    /** The key of the config field which holds the config version */
    private static final String CONFIG_VERSION_KEY = "version";

    /** A reference to the plugin which this config is for */
    private final JavaPlugin plugin;

    private final List<FieldMigration> fieldMigrations;

    /** The name of the config file as in the resources folder and plugin data folder */
    private final String CONFIG_FILE_NAME;

    /** Whether this config is the default config, 'config.yml' */
    private final boolean DEFAULT_CONFIG;

    /** A file representing the config file in the plugin's data folder */
    private final File CONFIG_FILE;

    /** A FileConfiguration representing the config */
    private FileConfiguration config;

    /** An internal hash map which contains all of the configuration values */
    private final Map<String, Object> configValues = new HashMap<>();

    public PluginConfig(JavaPlugin plugin, List<FieldMigration> migrationList, String configFileName) {
        this.plugin = plugin;
        this.fieldMigrations = migrationList;
        this.CONFIG_FILE_NAME = configFileName;
        this.CONFIG_FILE = new File(plugin.getDataFolder(), CONFIG_FILE_NAME);
        DEFAULT_CONFIG = configFileName.equalsIgnoreCase("config.yml");
        reload();
    }

    /**
     * Updates the config file to the latest version of the plugin's config file and reloads the values.
     */
    public void reload() {
        this.configValues.clear();
        updateConfig();
        loadConfig();
    }

    /**
     * Returns the value associated with the given key, or null if a kvp does not exist in the map for the given key.
     * @param key The key of the config value to fetch
     * @param type The type of the config value
     * @return The config value, or null.
     */
    public <T> T get(String key, Class<T> type) {
        Object value = configValues.get(key);
        if (value == null) {
            return null;
        }

        // Check that the type of the value matches the expected type,
        // or where the expected type is Long or Double, is an Integer or Float respectively.
        if (!type.isInstance(value) &&!(
                (type == Long.class || type == Integer.class || type == Double.class || type == Float.class)
                        && value instanceof Number)) {
            throw new IllegalArgumentException(
                "Config value '" + key + "' is " + value.getClass().getSimpleName() + ", expected " + type.getSimpleName()
            );
        }

        return switch (value) {
            case Number number when type == Long.class ->  type.cast(number.longValue());
            case Number number when type == Integer.class -> type.cast(number.intValue());
            case Number number when type == Double.class -> type.cast(number.doubleValue());
            case Number number when type == Float.class -> type.cast(number.floatValue());
            default -> type.cast(value);
        };
    }

    /**
     * Returns the value associated with the given key,
     * or the given default if a kvp does not exist in the map for the given key.
     * @param key The key of the config value to fetch
     * @param type The type of the config value
     * @param defaultValue The value to return if a kvp does not exist in the map for the given key.
     * @return The config value, or the default.
     */
    public <T> T get(String key, Class<T> type, T defaultValue) {
        Object value = configValues.getOrDefault(key, defaultValue);

        if (!type.isInstance(value) &&!(
                (type == Long.class || type == Integer.class || type == Double.class || type == Float.class)
                        && value instanceof Number)) {
            return defaultValue;
        }

        return switch (value) {
            case Number number when type == Long.class ->  type.cast(number.longValue());
            case Number number when type == Integer.class -> type.cast(number.intValue());
            case Number number when type == Double.class -> type.cast(number.doubleValue());
            case Number number when type == Float.class -> type.cast(number.floatValue());
            default -> type.cast(value);
        };
    }

    private void loadConfig() {
        configValues.putAll(config.getValues(true));
    }

    /**
     * Updates the config file to the latest version of the plugin's config file.
     * <p></p>
     * <p>Firstly, reads all configuration values from the current config.</p>
     * <p>Secondly, deletes the existing file, and then adds the new file from the plugin.</p>
     * <p>Thirdly, loads the config from the file and replaces any values from the old value set into the new one.</p>
     * <p>Finally, saves the config.</p>
     */
    private void updateConfig() {
        // Load the current config if available
        reloadConfigFromFile();

        if (this.config == null) {
            // If not there, create the config file and read it
            log.info("The config doesn't currently exist, creating config!");

            generateConfigFile();
            reloadConfigFromFile();
        }
        else {
            // 0) Read the current and target version
            String configVersion = getConfigVersion();
            String latestConfigVersion = getLatestConfigVersion();

            if (latestConfigVersion == null) {
                log.severe("The plugin config in resources has no version, can't update the config!");
                return;
            }

            if (configVersion != null && configVersion.equals(latestConfigVersion)) {
                log.info("The config is up to date!");
                return;
            }
            if (configVersion == null)
                log.info("The config version is not present in the current file, updating config!");
            else
                log.info("The config version is not equal the latest version, updating config!");

            // 1) Read all configuration values from the current config
            Map<String, Object> originalValues = config.getValues(true);

            // 2 Migrate the values if necessary.
            migrateConfig(originalValues, ConfigVersion.parse(configVersion), ConfigVersion.parse(latestConfigVersion));

            // 3 ) Delete the existing file, and then generate the new file from the plugin
            if (!CONFIG_FILE.delete()) {
                // Something went wrong.
                log.warning("The config file could not be cleared, updating config failed!");
                return;
            }

            // Save the plugin's resource into the data folder
            generateConfigFile();

            // Get the keys from the default config to know which values to migrate. We do this to recognise null-valued keys as real keys, which bukkit doesn't do.
            Set<String> defaultConfigKeys = ConfigUtils.loadDefaultConfigKeys(plugin, CONFIG_FILE_NAME);

            // 3) Load the config from the file and replaces any values from the old value set into the new one
            reloadConfigFromFile();

            // Replace any values from the previous config.
            for (Map.Entry<String, Object> originalValue : originalValues.entrySet()) {
                if (defaultConfigKeys.contains(originalValue.getKey())) {
                    // Skip any config sections which were either config sections in the old config or the new config
                    if (originalValue.getValue() instanceof ConfigurationSection
                            || config.isConfigurationSection(originalValue.getKey())) {
                        continue;
                    }

                    // Skip the version since that needs to be the latest value.
                    if (originalValue.getKey().equals(CONFIG_VERSION_KEY)) {
                        continue;
                    }
                    config.set(originalValue.getKey(), originalValue.getValue());
                }
                else {
                    log.info("The config key '" + originalValue.getKey() + "' from the old config is not present in the latest config, skipping it!");
                }
            }

            // 4) Save the data into the file
            ConfigUtils.saveConfig(config, CONFIG_FILE);

            // Reload config in order to update the defaults with the correct data
            reloadConfigFromFile();
            log.info("Updated config to version " + latestConfigVersion);
        }
    }

    private String getConfigVersion() {
        return config.getString(CONFIG_VERSION_KEY, null);
    }

    // Get the config version as in the plugin's resources..
    private String getLatestConfigVersion() {
        return Objects.requireNonNull(config.getDefaults()).getString(CONFIG_VERSION_KEY);
    }

    /**
     * Migrates configuration values based on defined migration rules and the supplied map of field name changes.
     *
     * @param values          the current configuration values
     * @param previousVersion the version of the config before the update
     * @param currentVersion  the version of the config after the update
     */
    private void migrateConfig(Map<String, Object> values, ConfigVersion previousVersion, ConfigVersion currentVersion) {
        for (FieldMigration migration : fieldMigrations) {
            // Check if the migration should be executed.
            // The migration is executed if the previous version is before the migration version,
            // and the current version is at or after the migration version.
            if (previousVersion.compareTo(migration.version()) < 0 && currentVersion.compareTo(migration.version()) >= 0) {
                // If the old key exists, migrate it to the new key.
                if (values.containsKey(migration.oldKey())) {
                    Object value = values.remove(migration.oldKey());
                    values.put(migration.newKey(), value);
                    log.info("Migrated config key '" + migration.oldKey() + "' to '" + migration.newKey() + "' (migration version " + migration.version() + ")");
                }
            }
        }
    }

    /**
     * Saves a given config file from the plugin's resources to the plugin's data folder if the given file does not exist there already.
     * <p>If it is concerned with the default config.yml, uses the default bukkit implementation to do the activity.</p>
     */
    private void generateConfigFile() {
        if (DEFAULT_CONFIG)
            plugin.saveDefaultConfig();
        else
            ConfigUtils.generateConfig(plugin, CONFIG_FILE_NAME);
    }

    /**
     * Reloads the config from the file and updates the config member of this object to be the loaded config.
     * <p>If it is concerned with the default config.yml, additionally uses the default bukkit implementation to
     * update the plugin's internal record of config.yml.</p>
     */
    private void reloadConfigFromFile() {
        if (DEFAULT_CONFIG) {
            plugin.reloadConfig();
        }
        this.config = ConfigUtils.loadYamlConfig(plugin, CONFIG_FILE_NAME);
    }
}
