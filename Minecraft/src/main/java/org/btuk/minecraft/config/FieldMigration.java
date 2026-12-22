package org.btuk.minecraft.config;

/**
 * Represents a change of name of a config field, alongside the config version at which this change occurred.
 * @param version The version from which the new name applies
 * @param oldKey The old key for the config field
 * @param newKey The new key for the config field
 */
public record FieldMigration(ConfigVersion version, String oldKey, String newKey) {
}
