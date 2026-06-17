package com.foxink.shiba.util;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.modifier.ModifierWrapperTrait;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.traits.ITrait;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;

public class TraitHelper {
    private static final Map<String, ITrait> wrapperCache = new HashMap<>();

    public static ITrait ensureTraitRegistered(String traitId) {
        if (traitId == null || traitId.isEmpty()) return null;

        Shiba.logger.debug("ensureTraitRegistered: trying to resolve '{}'", traitId);

        ITrait trait = TinkerRegistry.getTrait(traitId);
        if (trait != null) return trait;

        IModifier modifier = TinkerRegistry.getModifier(traitId);
        if (modifier != null) {
            return createWrapperForModifier(traitId, modifier);
        }

        // 尝试 _armor 后缀等...
        if (!traitId.endsWith("_armor")) {
            String armorVariant = traitId + "_armor";
            IModifier armorMod = TinkerRegistry.getModifier(armorVariant);
            if (armorMod != null) {
                return createWrapperForModifier(traitId, armorMod);
            }
        }

        // ... 其余查找逻辑

        Shiba.logger.warn("Cannot find or create trait: '{}'", traitId);
        return null;
    }

    private static ITrait createWrapperForModifier(String desiredId, IModifier modifier) {
        String cacheKey = "wrapper_" + modifier.getIdentifier();
        if (wrapperCache.containsKey(cacheKey)) {
            return wrapperCache.get(cacheKey);
        }

        int color = 0xFFFFFF;
        try {
            if (modifier instanceof Modifier) {
                Field colorField = Modifier.class.getDeclaredField("color");
                colorField.setAccessible(true);
                color = colorField.getInt(modifier);
            }
        } catch (Exception e) {}

        int level = 1;
        try {
            Field maxLevelField = modifier.getClass().getDeclaredField("maxLevel");
            maxLevelField.setAccessible(true);
            level = maxLevelField.getInt(modifier);
            if (level <= 0) level = 1;
        } catch (Exception e) {}

        String wrapperId = "shiba_wrapped_" + modifier.getIdentifier();
        ITrait existing = TinkerRegistry.getTrait(wrapperId);
        if (existing != null) {
            wrapperCache.put(cacheKey, existing);
            return existing;
        }

        ModifierWrapperTrait wrapper = new ModifierWrapperTrait(wrapperId, color, modifier.getIdentifier(), level);
        TinkerRegistry.addTrait(wrapper);
        wrapperCache.put(cacheKey, wrapper);
        return wrapper;
    }
}