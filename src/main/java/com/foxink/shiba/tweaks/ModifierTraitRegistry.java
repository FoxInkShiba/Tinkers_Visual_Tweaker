package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ModifierToTraitEntry;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.modifier.ModifierWrapperTrait;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ModifierTraitRegistry {
    private static boolean registered = false;
    private static Set<String> registeredIds = new HashSet<>();

    public static void registerFromJson() {
        if (registered) {
            Shiba.logger.debug("ModifierTraitRegistry already called, skipping");
            return;
        }

        Shiba.logger.info("========== Registering modifier to trait conversions ==========");

        ShibaConfig config = ConfigManager.get();
        List<ModifierToTraitEntry> entries = config.modifierToTrait;

        if (entries == null || entries.isEmpty()) {
            Shiba.logger.info("No modifier to trait conversions configured");
            registered = true;
            return;
        }

        for (ModifierToTraitEntry entry : entries) {
            if (entry.modifierId == null || entry.modifierId.isEmpty()) {
                Shiba.logger.warn("Skipping entry with empty modifierId");
                continue;
            }

            String traitId = entry.traitId;
            if (traitId == null || traitId.isEmpty()) {
                traitId = "shiba_" + entry.modifierId;
            }

            if (registeredIds.contains(traitId)) {
                Shiba.logger.info("Trait '{}' already registered in this session, skip", traitId);
                continue;
            }

            if (TinkerRegistry.getTrait(traitId) != null) {
                Shiba.logger.info("Trait '{}' already exists in registry, skip", traitId);
                registeredIds.add(traitId);
                continue;
            }

            IModifier modifier = TinkerRegistry.getModifier(entry.modifierId);
            if (modifier == null) {
                Shiba.logger.warn("Modifier '{}' not found", entry.modifierId);
                continue;
            }

            ModifierWrapperTrait trait = new ModifierWrapperTrait(traitId, entry.color, entry.modifierId, entry.level);

            try {
                TinkerRegistry.addTrait(trait);
                registeredIds.add(traitId);
                Shiba.logger.info("Registered modifier '{}' as trait '{}' (level={}, color=0x{})",
                        entry.modifierId, traitId, entry.level, Integer.toHexString(entry.color));
            } catch (Exception e) {
                Shiba.logger.error("Failed to register trait '{}'", traitId, e);
            }
        }

        registered = true;
        Shiba.logger.info("========== Modifier to trait conversions completed ==========");
    }

    public static void reload() {
        registered = false;
        registeredIds.clear();
        registerFromJson();
    }
}