package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ModifierToTraitEntry;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.modifier.ModifierWrapperTrait;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ModifierTraitConverter {
    private static boolean registered = false;
    private static Set<String> registeredIds = new HashSet<>();

    public static void registerFromConfig() {
        if (registered) { Shiba.logger.debug("already called, skipping"); return; }
        Shiba.logger.info("========== Registering modifier to trait conversions ==========");
        ShibaConfig config = ConfigManager.get();
        processList(config.modifierToTrait, "tool");
        processList(config.armorModifierToTrait, "armor");
        registered = true;
        Shiba.logger.info("========== Completed ==========");
    }

    private static void processList(List<ModifierToTraitEntry> entries, String type) {
        if (entries == null || entries.isEmpty()) { Shiba.logger.info("No {} entries", type); return; }
        for (ModifierToTraitEntry entry : entries) {
            if (entry.modifierId == null || entry.modifierId.isEmpty()) continue;
            String traitId = entry.traitId;
            if (traitId == null || traitId.isEmpty()) { traitId = "shiba_" + entry.modifierId; entry.traitId = traitId; }
            if (registeredIds.contains(traitId)) continue;
            if (TinkerRegistry.getTrait(traitId) != null) { registeredIds.add(traitId); continue; }

            IModifier modifier = findModifier(entry.modifierId);
            if (modifier == null) { Shiba.logger.warn("Modifier '{}' not found", entry.modifierId); continue; }

            int level = entry.level;
            int color = entry.color == 0 ? 0xFFFFFF : entry.color;

            ModifierWrapperTrait trait = new ModifierWrapperTrait(traitId, color, entry.modifierId, level);
            try {
                TinkerRegistry.addTrait(trait);
                registeredIds.add(traitId);
                Shiba.logger.info("Registered {} modifier '{}' as trait '{}' (level={})", type, entry.modifierId, traitId, level);
            } catch (Exception e) {
                Shiba.logger.error("Failed to register {} trait '{}'", type, traitId, e);
            }
        }
    }

    private static IModifier findModifier(String modifierId) {
        IModifier mod = TinkerRegistry.getModifier(modifierId);
        if (mod != null) return mod;
        if (Loader.isModLoaded("conarm")) {
            try {
                Class<?> c = Class.forName("c4.conarm.lib.ArmoryRegistry");
                java.lang.reflect.Method m = c.getMethod("getArmorModifier", String.class);
                mod = (IModifier) m.invoke(null, modifierId);
                if (mod == null && !modifierId.endsWith("_armor"))
                    mod = (IModifier) m.invoke(null, modifierId + "_armor");
            } catch (Exception e) {}
        }
        return mod;
    }

    public static void reload() { registered = false; registeredIds.clear(); registerFromConfig(); }
}