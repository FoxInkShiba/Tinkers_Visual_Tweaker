package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.config.YoyoMaterialStats;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.materials.Material;
import com.foxink.shiba.override.StatNerfUtil;

import java.lang.reflect.Field;
import java.util.Map;

public class YoyoOverrideManager {

    public static void applyAll() {
        if (!Loader.isModLoaded("yoyos")) return;
        Shiba.logger.info("========== Applying yoyo material overrides ==========");

        ShibaConfig config = ConfigManager.get();
        Map<String, YoyoMaterialStats> overrides = config.yoyoMaterialOverrides;

        for (Material material : TinkerRegistry.getAllMaterials()) {
            if (material == Material.UNKNOWN || material.isHidden()) continue;
            String id = material.getIdentifier();

            YoyoMaterialStats override = overrides != null ? overrides.get(id) : null;

            // ===== Body: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (override != null && hasAnyNonD(override.bodyWeight, override.bodyAttack, override.bodyDurability)) {
                float weight = parseFloat(override.bodyWeight, 1f);
                float attack = parseFloat(override.bodyAttack, 0f);
                int durability = parseInt(override.bodyDurability, 100);
                attack = StatNerfUtil.nerfYoyoAttack(config.globalNerf, attack);
                weight = StatNerfUtil.nerfYoyoWeight(config.globalNerf, weight);
                durability = StatNerfUtil.nerfYoyoDurability(config.globalNerf, durability);
                applyBodyStats(material, attack, weight, durability);
                Shiba.logger.debug("Applied/Updated BODY stats for {}", id);
            } else if (override != null) {
                // 全部为 "d"：删除 Body
                removeStats(material, "body");
                Shiba.logger.debug("Removed BODY stats for {} (all 'd')", id);
            }

            // ===== Axle: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (override != null && hasAnyNonD(override.axleFriction, override.axleModifier)) {
                float friction = parseFloat(override.axleFriction, 0.5f);
                float modifier = parseFloat(override.axleModifier, 1f);
                friction = StatNerfUtil.nerfYoyoSpeed(config.globalNerf, friction);
                modifier = StatNerfUtil.nerfYoyoModifier(config.globalNerf, modifier);
                applyAxleStats(material, friction, modifier);
                Shiba.logger.debug("Applied/Updated AXLE stats for {}", id);
            } else if (override != null) {
                removeStats(material, "axle");
                Shiba.logger.debug("Removed AXLE stats for {} (all 'd')", id);
            }

            // ===== Cord: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (override != null && hasAnyNonD(override.cordFriction, override.cordLength)) {
                float friction = parseFloat(override.cordFriction, 0.5f);
                float length = parseFloat(override.cordLength, 8f);
                friction = StatNerfUtil.nerfYoyoSpeed(config.globalNerf, friction);
                length = StatNerfUtil.nerfYoyoRange(config.globalNerf, length);
                applyCordStats(material, friction, length);
                Shiba.logger.debug("Applied/Updated CORD stats for {}", id);
            } else if (override != null) {
                removeStats(material, "cord");
                Shiba.logger.debug("Removed CORD stats for {} (all 'd')", id);
            }
        }

        Shiba.logger.info("========== Yoyo material overrides applied ==========");
    }

    // ===== 检查是否有任何非 "d" 的值 =====
    private static boolean hasAnyNonD(String... values) {
        for (String v : values) {
            if (v != null && !v.equals("d")) {
                return true;
            }
        }
        return false;
    }

    // ===== 从 Material 中移除指定的 stats =====
    private static void removeStats(Material material, String statType) {
        try {
            Field statsField = Material.class.getDeclaredField("stats");
            statsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, IMaterialStats> statsMap = (Map<String, IMaterialStats>) statsField.get(material);
            if (statsMap.containsKey(statType)) {
                statsMap.remove(statType);
                Shiba.logger.debug("Removed stats '{}' from material {}", statType, material.getIdentifier());
            }
        } catch (Exception e) {
            Shiba.logger.error("Failed to remove stats from material {}", material.getIdentifier(), e);
        }
    }

    private static float parseFloat(String val, float def) {
        if (val == null || val.equals("d")) return def;
        try { return Float.parseFloat(val); } catch (NumberFormatException e) { return def; }
    }

    private static int parseInt(String val, int def) {
        if (val == null || val.equals("d")) return def;
        try { return Integer.parseInt(val); } catch (NumberFormatException e) { return def; }
    }

    // ===== 应用 Body stats =====
    private static void applyBodyStats(Material material, float attack, float weight, int durability) {
        try {
            Class<?> cls = Class.forName("com.jozufozu.yoyos.tinkers.materials.BodyMaterialStats");
            Object newStats = cls.getConstructor(float.class, float.class, int.class)
                    .newInstance(attack, weight, durability);
            material.addStats((IMaterialStats) newStats);
        } catch (Exception e) {
            Shiba.logger.warn("Failed to apply Body stats to {}", material.getIdentifier(), e);
        }
    }

    // ===== 应用 Axle stats =====
    private static void applyAxleStats(Material material, float friction, float modifier) {
        try {
            Class<?> cls = Class.forName("com.jozufozu.yoyos.tinkers.materials.AxleMaterialStats");
            Object newStats = cls.getConstructor(float.class, float.class)
                    .newInstance(friction, modifier);
            material.addStats((IMaterialStats) newStats);
        } catch (Exception e) {
            Shiba.logger.warn("Failed to apply Axle stats to {}", material.getIdentifier(), e);
        }
    }

    // ===== 应用 Cord stats =====
    private static void applyCordStats(Material material, float friction, float length) {
        try {
            Class<?> cls = Class.forName("com.jozufozu.yoyos.tinkers.materials.CordMaterialStats");
            Object newStats = cls.getConstructor(float.class, float.class)
                    .newInstance(friction, length);
            material.addStats((IMaterialStats) newStats);
        } catch (Exception e) {
            Shiba.logger.warn("Failed to apply Cord stats to {}", material.getIdentifier(), e);
        }
    }

    private static float getFloat(IMaterialStats stats, String field) {
        try {
            Field f = stats.getClass().getDeclaredField(field);
            f.setAccessible(true);
            return f.getFloat(stats);
        } catch (Exception e) { return 0f; }
    }

    private static int getInt(IMaterialStats stats, String field) {
        try {
            Field f = stats.getClass().getDeclaredField(field);
            f.setAccessible(true);
            return f.getInt(stats);
        } catch (Exception e) { return 0; }
    }

    public static void reload() { applyAll(); }
}