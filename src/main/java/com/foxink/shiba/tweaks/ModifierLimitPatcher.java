package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierAspect;
import slimeknights.tconstruct.library.modifiers.ModifierAspect.LevelAspect;
import slimeknights.tconstruct.library.modifiers.ModifierAspect.MultiAspect;
import slimeknights.tconstruct.library.modifiers.ModifierTrait;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

public class ModifierLimitPatcher {

    private static Field aspectsField = null;
    private static Field maxLevelField = null;
    private static Field innerAspectField = null;

    static {
        try {
            aspectsField = Modifier.class.getDeclaredField("aspects");
            aspectsField.setAccessible(true);

            maxLevelField = findFieldByType(LevelAspect.class, int.class, "maxLevel");
            if (maxLevelField != null) maxLevelField.setAccessible(true);

            innerAspectField = findFieldByType(MultiAspect.class, LevelAspect.class, "levelAspect");
            if (innerAspectField != null) innerAspectField.setAccessible(true);

        } catch (Exception e) {
            Shiba.logger.error("Failed to initialize ModifierLimitPatcher fields", e);
        }
    }

    private static Field findFieldByType(Class<?> clazz, Class<?> type, String nameHint) {
        for (Field f : clazz.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType()) && f.getName().toLowerCase().contains(nameHint.toLowerCase())) {
                return f;
            }
        }
        if (clazz.getSuperclass() != null && clazz.getSuperclass() != Object.class) {
            return findFieldByType(clazz.getSuperclass(), type, nameHint);
        }
        return null;
    }

    private static void makeAccessible(Field field) throws Exception {
        field.setAccessible(true);
        Field modifiersField = Field.class.getDeclaredField("modifiers");
        modifiersField.setAccessible(true);
        modifiersField.setInt(field, field.getModifiers() & ~java.lang.reflect.Modifier.FINAL);
    }

    private static boolean patchLevelAspect(LevelAspect aspect, String modifierId, int newMax) {
        if (maxLevelField == null) return false;
        try {
            makeAccessible(maxLevelField);
            int old = maxLevelField.getInt(aspect);
            if (old != newMax) {
                maxLevelField.setInt(aspect, newMax);
                Shiba.logger.debug("Patched LevelAspect for {} from {} to {}", modifierId, old, newMax);
                return true;
            }
        } catch (Exception e) {
            Shiba.logger.warn("Failed to patch LevelAspect for " + modifierId, e);
        }
        return false;
    }

    private static boolean patchModifierAspects(Modifier modifier, int newMax) {
        if (aspectsField == null) return false;
        try {
            @SuppressWarnings("unchecked")
            List<ModifierAspect> aspects = (List<ModifierAspect>) aspectsField.get(modifier);
            boolean patched = false;
            for (ModifierAspect aspect : aspects) {
                if (aspect instanceof LevelAspect) {
                    patched = patchLevelAspect((LevelAspect) aspect, modifier.getIdentifier(), newMax) || patched;
                } else if (aspect instanceof MultiAspect && innerAspectField != null) {
                    LevelAspect innerAspect = (LevelAspect) innerAspectField.get(aspect);
                    if (innerAspect != null) {
                        patched = patchLevelAspect(innerAspect, modifier.getIdentifier(), newMax) || patched;
                    }
                }
            }
            return patched;
        } catch (Exception e) {
            Shiba.logger.warn("Failed to patch aspects for " + modifier.getIdentifier(), e);
            return false;
        }
    }

    private static boolean patchTraitMaxLevel(ModifierTrait trait, int newMax) {
        try {
            Field maxLevelFieldTrait = ModifierTrait.class.getDeclaredField("maxLevel");
            makeAccessible(maxLevelFieldTrait);
            int old = maxLevelFieldTrait.getInt(trait);
            if (old != newMax) {
                maxLevelFieldTrait.setInt(trait, newMax);
                Shiba.logger.debug("Patched ModifierTrait {} from {} to {}", trait.getIdentifier(), old, newMax);
                return true;
            }
        } catch (Exception e) {
            Shiba.logger.warn("Failed to patch ModifierTrait maxLevel for " + trait.getIdentifier(), e);
        }
        return false;
    }

    private static boolean patchModifier(IModifier modifier, int newMax) {
        boolean patched = false;
        try {
            if (modifier instanceof ModifierTrait) {
                patched = patchTraitMaxLevel((ModifierTrait) modifier, newMax) || patched;
            }
            if (modifier instanceof Modifier) {
                patched = patchModifierAspects((Modifier) modifier, newMax) || patched;
            }
        } catch (Exception e) {
            Shiba.logger.error("Error patching " + modifier.getIdentifier(), e);
        }
        return patched;
    }

    public static void applyLimits() {
        Shiba.logger.info("========== Applying modifier limits from config ==========");

        ShibaConfig config = ConfigManager.get();
        Map<String, Integer> limits = config.modifierLimits;

        if (limits == null || limits.isEmpty()) {
            Shiba.logger.info("No modifier limits configured");
            return;
        }

        for (Map.Entry<String, Integer> entry : limits.entrySet()) {
            String id = entry.getKey();
            int newMax = entry.getValue();
            IModifier modifier = TinkerRegistry.getModifier(id);

            if (modifier != null) {
                if (patchModifier(modifier, newMax)) {
                    Shiba.logger.info("Patched {} to max level {}", id, newMax);
                } else {
                    Shiba.logger.warn("Failed to patch {} (no applicable aspect found)", id);
                }
            } else {
                Shiba.logger.warn("Modifier {} not found", id);
            }
        }

        Shiba.logger.info("========== Modifier limits applied ==========");
    }
}