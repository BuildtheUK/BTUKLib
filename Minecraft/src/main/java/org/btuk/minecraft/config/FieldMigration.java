package org.btuk.minecraft.config;

public record FieldMigration(ConfigVersion version, String oldKey, String newKey) {
}
