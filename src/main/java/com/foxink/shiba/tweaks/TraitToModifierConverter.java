package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.config.TraitToModifierEntry;
import com.foxink.shiba.modifier.TraitAsModifier;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.mantle.util.RecipeMatch;

public class TraitToModifierConverter {
    private static boolean registered = false;

    public static void registerFromConfig() {
        if (registered) { Shiba.logger.debug("already called, skipping"); return; }
        Shiba.logger.info("========== Registering trait to modifier conversions ==========");
        ShibaConfig config = ConfigManager.get();
        if (config.traitToModifier == null || config.traitToModifier.isEmpty()) {
            Shiba.logger.info("No entries");
            registered = true;
            return;
        }
        for (TraitToModifierEntry def : config.traitToModifier) {
            if (def.traitId == null || def.traitId.isEmpty() || def.modifierId == null || def.modifierId.isEmpty()) continue;

            if (TinkerRegistry.getModifier(def.modifierId) != null) {
                Shiba.logger.info("Modifier '{}' already exists, skip", def.modifierId);
                continue;
            }

            ITrait trait = TinkerRegistry.getTrait(def.traitId);
            if (trait == null) { Shiba.logger.warn("Trait '{}' not found", def.traitId); continue; }

            TraitAsModifier modifier = new TraitAsModifier(def.modifierId, trait, def.maxLevel, def.requiredModifiers);

            if (def.recipes != null) {
                for (String r : def.recipes) {
                    RecipeMatch match = RecipeParser.parse(r);
                    if (match != null) {
                        modifier.addRecipeMatch(match);
                        if (Loader.isModLoaded("conarm")) {
                            try {
                                Class<?> holderClass = Class.forName("c4.conarm.lib.utils.RecipeMatchHolder");
                                java.lang.reflect.Method addMethod = holderClass.getMethod("addRecipeMatch", IModifier.class, RecipeMatch.class);
                                addMethod.invoke(null, modifier, match);
                                Shiba.logger.info("RecipeMatchHolder: added recipe for '{}'", def.modifierId);
                            } catch (Exception e) {
                                Shiba.logger.warn("RecipeMatchHolder: failed for '{}'", def.modifierId, e);
                            }
                        }
                    }
                }
            }

            if (Loader.isModLoaded("conarm")) {
                try {
                    Class<?> c = Class.forName("c4.conarm.lib.ArmoryRegistry");
                    c.getMethod("registerModifier", IModifier.class).invoke(null, modifier);
                    Shiba.logger.info("ArmoryRegistry: registered '{}'", def.modifierId);
                    Object check = c.getMethod("getArmorModifier", String.class).invoke(null, def.modifierId);
                    Shiba.logger.info("ArmoryRegistry: verify '{}' -> {}", def.modifierId, check != null ? "OK" : "MISSING");
                } catch (Exception e) {
                    Shiba.logger.error("ArmoryRegistry: failed for '{}'", def.modifierId, e);
                }
            }

            Shiba.logger.info("Registered trait '{}' as modifier '{}'", def.traitId, def.modifierId);
        }
        registered = true;
        Shiba.logger.info("========== Completed ==========");
    }

    public static void reload() { registered = false; registerFromConfig(); }
}