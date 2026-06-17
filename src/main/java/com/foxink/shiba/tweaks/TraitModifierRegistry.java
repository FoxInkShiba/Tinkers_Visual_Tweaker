package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.config.TraitToModifierEntry;
import com.foxink.shiba.modifier.TraitAsModifier;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.traits.ITrait;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TraitModifierRegistry {
    private static boolean registered = false;
    private static Set<String> registeredIds = new HashSet<>();

    public static void registerFromJson() {
        if (registered) {
            Shiba.logger.debug("TraitModifierRegistry already called, skipping");
            return;
        }

        Shiba.logger.info("========== Registering trait to modifier conversions ==========");

        ShibaConfig config = ConfigManager.get();
        List<TraitToModifierEntry> entries = config.traitToModifier;

        if (entries == null || entries.isEmpty()) {
            Shiba.logger.info("No trait to modifier conversions configured");
            registered = true;
            return;
        }

        for (TraitToModifierEntry entry : entries) {
            if (entry.traitId == null || entry.traitId.isEmpty()) {
                Shiba.logger.warn("Skipping entry with empty traitId");
                continue;
            }

            String modifierId = entry.modifierId;
            if (modifierId == null || modifierId.isEmpty()) {
                modifierId = "shiba_" + entry.traitId;
            }

            if (registeredIds.contains(modifierId)) {
                Shiba.logger.info("Modifier '{}' already registered in this session, skip", modifierId);
                continue;
            }

            if (TinkerRegistry.getModifier(modifierId) != null) {
                Shiba.logger.info("Modifier '{}' already exists in registry, skip", modifierId);
                registeredIds.add(modifierId);
                continue;
            }

            ITrait trait = TinkerRegistry.getTrait(entry.traitId);
            if (trait == null) {
                Shiba.logger.warn("Trait '{}' not found", entry.traitId);
                continue;
            }

            TraitAsModifier modifier = new TraitAsModifier(modifierId, trait, entry.maxLevel, entry.requiredModifiers);

            if (entry.recipes != null && !entry.recipes.isEmpty()) {
                for (String recipeStr : entry.recipes) {
                    if (recipeStr == null || recipeStr.isEmpty()) continue;
                    RecipeMatch match = RecipeParser.parse(recipeStr);
                    if (match != null) {
                        modifier.addRecipeMatch(match);
                        Shiba.logger.debug("Added recipe for {}: {}", modifierId, recipeStr);
                    } else {
                        Shiba.logger.warn("Failed to parse recipe for {}: {}", modifierId, recipeStr);
                    }
                }
            }

            try {
                TinkerRegistry.registerModifier(modifier);
                registeredIds.add(modifierId);
                Shiba.logger.info("Registered trait '{}' as modifier '{}' (maxLevel={}, reqModifiers={})",
                        entry.traitId, modifierId, entry.maxLevel, entry.requiredModifiers);
            } catch (Exception e) {
                if (e.getMessage() != null && e.getMessage().contains("already is registered")) {
                    Shiba.logger.warn("Modifier '{}' already registered (caught), skip", modifierId);
                    registeredIds.add(modifierId);
                } else {
                    Shiba.logger.error("Failed to register modifier '{}'", modifierId, e);
                }
            }
        }

        registered = true;
        Shiba.logger.info("========== Trait to modifier conversions completed ==========");
    }

    public static void reload() {
        registered = false;
        registeredIds.clear();
        registerFromJson();
    }
}