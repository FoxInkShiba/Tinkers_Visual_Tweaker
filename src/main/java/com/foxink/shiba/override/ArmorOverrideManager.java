package com.foxink.shiba.override;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.*;
import com.foxink.shiba.modifier.ModifierWrapperTrait;
import com.foxink.shiba.util.NumberUtils;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.traits.ITrait;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ArmorOverrideManager {

    private final ShibaConfig config;
    private final GlobalNerf nerf;
    private static final Map<String, ITrait> wrapperCache = new HashMap<>();

    // ConArm 类型名称
    private String coreType;
    private String platesType;
    private String trimType;

    public ArmorOverrideManager(ShibaConfig config) {
        this.config = config;
        this.nerf = config.globalNerf;
        initArmorTypes();
    }

    private void initArmorTypes() {
        if (!isConArmLoaded()) return;
        try {
            Class<?> armorMaterialType = Class.forName("c4.conarm.lib.materials.ArmorMaterialType");
            coreType = (String) armorMaterialType.getField("CORE").get(null);
            platesType = (String) armorMaterialType.getField("PLATES").get(null);
            trimType = (String) armorMaterialType.getField("TRIM").get(null);
        } catch (Exception e) {
            Shiba.logger.error("Failed to init armor types", e);
            coreType = "core";
            platesType = "plates";
            trimType = "trim";
        }
    }

    private boolean isConArmLoaded() {
        return Loader.isModLoaded("conarm");
    }

    // ========== 盔甲材料覆盖（只处理配置的材料） ==========
    public void applyOverrides() {
        if (!isConArmLoaded()) {
            Shiba.logger.info("Construct's Armory not loaded, skipping armor overrides");
            return;
        }

        Shiba.logger.info("========== Applying armor material overrides ==========");

        java.util.HashSet<String> configuredMaterials = new java.util.HashSet<>();

        for (Map.Entry<String, ArmorMaterialStats> entry : config.armorMaterialOverrides.entrySet()) {
            String materialId = entry.getKey();
            ArmorMaterialStats override = entry.getValue();
            Material material = TinkerRegistry.getMaterial(materialId);
            if (material == Material.UNKNOWN) {
                Shiba.logger.warn("Armor material not found: {}", materialId);
                continue;
            }

            Shiba.logger.info("Processing armor material: {}", materialId);
            configuredMaterials.add(materialId);

            // ===== Core: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.coreDurability, override.coreDefense)) {
                float dur = parseFloat(override.coreDurability, 0);
                float def = parseFloat(override.coreDefense, 0);
                dur = StatNerfUtil.nerfArmorDurability(nerf, dur);
                def = StatNerfUtil.nerfArmorDefense(nerf, def);
                addCoreStatsRaw(material, dur, def);
                Shiba.logger.debug("Applied CORE override for {}", materialId);
            } else {
                removeStats(material, coreType);
                Shiba.logger.debug("Removed CORE stats for {} (all 'd')", materialId);
            }

            // ===== Plates: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.platesModifier, override.platesDurability, override.platesToughness)) {
                float mod = parseFloat(override.platesModifier, 1f);
                float dur = parseFloat(override.platesDurability, 0);
                float tough = parseFloat(override.platesToughness, 0);
                mod = StatNerfUtil.nerfArmorModifier(nerf, mod);
                dur = StatNerfUtil.nerfArmorDurability(nerf, dur);
                tough = StatNerfUtil.nerfArmorToughness(nerf, tough);
                addPlatesStatsRaw(material, mod, dur, tough);
                Shiba.logger.debug("Applied PLATES override for {}", materialId);
            } else {
                removeStats(material, platesType);
                Shiba.logger.debug("Removed PLATES stats for {} (all 'd')", materialId);
            }

            // ===== Trim: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.trimExtraDurability)) {
                float extra = parseFloat(override.trimExtraDurability, 0);
                extra = StatNerfUtil.nerfArmorDurability(nerf, extra);
                addTrimStatsRaw(material, extra);
                Shiba.logger.debug("Applied TRIM override for {}", materialId);
            } else {
                removeStats(material, trimType);
                Shiba.logger.debug("Removed TRIM stats for {} (all 'd')", materialId);
            }
        }

        // 对不在 override 配置中的材料也应用全局 nerf
        if (nerf.armorDurability != 100 || nerf.armorDefense != 100 ||
                nerf.armorToughness != 100 || nerf.armorModifier != 100) {
            Shiba.logger.info("Applying global nerf to all armor materials...");
            for (Material material : TinkerRegistry.getAllMaterials()) {
                if (material == Material.UNKNOWN || material.isHidden()) continue;
                if (configuredMaterials.contains(material.getIdentifier())) continue;
                if (material.hasStats(coreType)) {
                    Object coreStats = getStatsObject(material, coreType);
                    if (coreStats != null) {
                        float dur = StatNerfUtil.nerfArmorDurability(nerf, getFloatField(coreStats, "durability"));
                        float def = StatNerfUtil.nerfArmorDefense(nerf, getFloatField(coreStats, "defense"));
                        addCoreStatsRaw(material, dur, def);
                    }
                }
                if (material.hasStats(platesType)) {
                    Object platesStats = getStatsObject(material, platesType);
                    if (platesStats != null) {
                        float mod = StatNerfUtil.nerfArmorModifier(nerf, getFloatField(platesStats, "modifier"));
                        float dur = StatNerfUtil.nerfArmorDurability(nerf, getFloatField(platesStats, "durability"));
                        float tough = StatNerfUtil.nerfArmorToughness(nerf, getFloatField(platesStats, "toughness"));
                        addPlatesStatsRaw(material, mod, dur, tough);
                    }
                }
                if (material.hasStats(trimType)) {
                    Object trimStats = getStatsObject(material, trimType);
                    if (trimStats != null) {
                        float extra = StatNerfUtil.nerfArmorDurability(nerf, getFloatField(trimStats, "extraDurability"));
                        addTrimStatsRaw(material, extra);
                    }
                }
            }
        }

        Shiba.logger.info("========== Armor material overrides applied ==========");
    }

    // ========== 应用盔甲特质（自动包装未注册的 Modifier） ==========
    public void applyTraits() {
        if (!isConArmLoaded()) {
            Shiba.logger.info("Construct's Armory not loaded, skipping armor traits");
            return;
        }

        Shiba.logger.info("========== Applying armor traits (overwrite mode) ==========");
        Map<String, Map<String, List<String>>> traits = config.armorMaterialTraits;
        if (traits == null || traits.isEmpty()) {
            Shiba.logger.info("No armor traits configured");
            return;
        }

        for (Map.Entry<String, Map<String, List<String>>> entry : traits.entrySet()) {
            String materialId = entry.getKey();
            Material material = TinkerRegistry.getMaterial(materialId);
            if (material == Material.UNKNOWN) {
                Shiba.logger.warn("Material not found for armor traits: {}", materialId);
                continue;
            }

            for (Map.Entry<String, List<String>> partEntry : entry.getValue().entrySet()) {
                String part = partEntry.getKey();
                String partType = part.equals("all") ? null : part;

                // 清除该部件上的所有现有词条
                if (partType != null) {
                    clearPartTraits(material, partType);
                } else {
                    // 清除盔甲三个部件类型
                    clearPartTraits(material, "core");
                    clearPartTraits(material, "plates");
                    clearPartTraits(material, "trim");
                }

                // 添加用户配置的词条
                for (String traitId : partEntry.getValue()) {
                    ITrait trait = ensureTraitRegistered(traitId);
                    if (trait != null) {
                        material.addTrait(trait, partType);
                        Shiba.logger.info("Added armor trait {} to {} for part {}", traitId, materialId, partType);
                    } else {
                        Shiba.logger.warn("Cannot add armor trait {} to {}", traitId, materialId);
                    }
                }
            }
        }
        Shiba.logger.info("========== Armor traits applied ==========");
    }

    // ========== 辅助方法 ==========

    private Object getStatsObject(Material material, String statType) {
        try {
            Method getStatsMethod = Material.class.getMethod("getStats", String.class);
            return getStatsMethod.invoke(material, statType);
        } catch (Exception e) {
            return null;
        }
    }

    private float getFloatField(Object stats, String fieldName) {
        try {
            Field field = stats.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            return field.getFloat(stats);
        } catch (Exception e) {
            try {
                Field field = stats.getClass().getDeclaredField(fieldName);
                field.setAccessible(true);
                return field.getInt(stats);
            } catch (Exception e2) {
                return 0f;
            }
        }
    }

    private void addCoreStatsRaw(Material material, float durability, float defense) {
        try {
            Class<?> coreClass = Class.forName("c4.conarm.lib.materials.CoreMaterialStats");
            Object coreStats = coreClass.getConstructor(float.class, float.class).newInstance(durability, defense);
            material.addStats((IMaterialStats) coreStats);
        } catch (Exception e) {
            Shiba.logger.error("Failed to add core stats", e);
        }
    }

    private void addPlatesStatsRaw(Material material, float modifier, float durability, float toughness) {
        try {
            Class<?> platesClass = Class.forName("c4.conarm.lib.materials.PlatesMaterialStats");
            Object platesStats = platesClass.getConstructor(float.class, float.class, float.class).newInstance(modifier, durability, toughness);
            material.addStats((IMaterialStats) platesStats);
        } catch (Exception e) {
            Shiba.logger.error("Failed to add plates stats", e);
        }
    }

    private void addTrimStatsRaw(Material material, float extraDurability) {
        try {
            Class<?> trimClass = Class.forName("c4.conarm.lib.materials.TrimMaterialStats");
            Object trimStats = trimClass.getConstructor(float.class).newInstance(extraDurability);
            material.addStats((IMaterialStats) trimStats);
        } catch (Exception e) {
            Shiba.logger.error("Failed to add trim stats", e);
        }
    }

    private float parseFloat(String val, float def) {
        if (val == null || val.equals("d")) return def;
        try { return Float.parseFloat(val); } catch (NumberFormatException e) { return def; }
    }

    // ===== 检查是否有任何非 "d" 的值 =====
    private boolean hasAnyNonD(String... values) {
        for (String v : values) {
            if (v != null && !v.equals("d")) {
                return true;
            }
        }
        return false;
    }

    // ===== 从 Material 中移除指定的 stats =====
    private void removeStats(Material material, String statType) {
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
            Shiba.logger.error("Failed to remove stats from material", e);
        }
    }

    // ========== 确保特质已注册（自动包装未注册的 Modifier） ==========
    private ITrait ensureTraitRegistered(String traitId) {
        if (traitId == null || traitId.isEmpty()) return null;

        Shiba.logger.debug("ensureTraitRegistered: trying to resolve '{}'", traitId);

        // 1. 直接查找 Trait
        ITrait trait = TinkerRegistry.getTrait(traitId);
        if (trait != null) {
            Shiba.logger.debug("Found as direct Trait: {}", traitId);
            return trait;
        }

        // 2. 查找 Modifier
        IModifier modifier = TinkerRegistry.getModifier(traitId);
        if (modifier != null) {
            Shiba.logger.debug("Found as Modifier, creating wrapper for: {}", traitId);
            return createWrapperForModifier(traitId, modifier);
        }

        // 3. 尝试带 _armor 后缀
        if (!traitId.endsWith("_armor")) {
            String armorVariant = traitId + "_armor";
            IModifier armorMod = TinkerRegistry.getModifier(armorVariant);
            if (armorMod != null) {
                Shiba.logger.debug("Found armor variant '{}' as Modifier, creating wrapper", armorVariant);
                return createWrapperForModifier(traitId, armorMod);
            }
        }

        // 4. 尝试去除 _armor 后缀
        if (traitId.endsWith("_armor")) {
            String baseVariant = traitId.substring(0, traitId.length() - 6);
            IModifier baseMod = TinkerRegistry.getModifier(baseVariant);
            if (baseMod != null) {
                Shiba.logger.debug("Found base variant '{}' as Modifier, creating wrapper", baseVariant);
                return createWrapperForModifier(traitId, baseMod);
            }
        }

        // 5. 常见变体
        String[] commonVariants = {
                traitId + "1", traitId + "2",
                traitId + "_armor1", traitId + "_armor2",
                "shiba_" + traitId, "shiba_" + traitId + "_armor"
        };
        for (String variant : commonVariants) {
            if (variant.equals(traitId)) continue;
            IModifier varMod = TinkerRegistry.getModifier(variant);
            if (varMod != null) {
                Shiba.logger.debug("Found common variant '{}' as Modifier, creating wrapper", variant);
                return createWrapperForModifier(traitId, varMod);
            }
        }

        // 6. 模糊匹配
        try {
            Field traitsField = TinkerRegistry.class.getDeclaredField("traits");
            traitsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, ITrait> traitsMap = (Map<String, ITrait>) traitsField.get(null);
            for (Map.Entry<String, ITrait> entry : traitsMap.entrySet()) {
                String key = entry.getKey();
                if (key.equalsIgnoreCase(traitId) ||
                        key.toLowerCase().contains(traitId.toLowerCase()) ||
                        traitId.toLowerCase().contains(key.toLowerCase())) {
                    Shiba.logger.debug("Found similar Trait by fuzzy match: '{}' -> '{}'", traitId, key);
                    return entry.getValue();
                }
            }
        } catch (Exception e) {
            Shiba.logger.debug("Fuzzy match failed: {}", e.getMessage());
        }

        Shiba.logger.warn("Cannot find or create trait: '{}'", traitId);
        return null;
    }

    // ========== 为 Modifier 创建包装 Trait（带缓存，避免重复注册崩溃） ==========
    private ITrait createWrapperForModifier(String desiredId, IModifier modifier) {
        String cacheKey = "wrapper_" + modifier.getIdentifier();

        if (wrapperCache.containsKey(cacheKey)) {
            Shiba.logger.debug("Returning cached wrapper for modifier: {}", modifier.getIdentifier());
            return wrapperCache.get(cacheKey);
        }

        int color = 0xFFFFFF;
        try {
            if (modifier instanceof Modifier) {
                Field colorField = Modifier.class.getDeclaredField("color");
                colorField.setAccessible(true);
                color = colorField.getInt(modifier);
            }
        } catch (Exception e) {
            // 使用默认颜色
        }

        int level = 1;
        try {
            Field maxLevelField = modifier.getClass().getDeclaredField("maxLevel");
            maxLevelField.setAccessible(true);
            level = maxLevelField.getInt(modifier);
            if (level <= 0) level = 1;
        } catch (Exception e) {
            // 使用默认等级
        }

        String wrapperId = "shiba_wrapped_" + modifier.getIdentifier();

        ITrait existing = TinkerRegistry.getTrait(wrapperId);
        if (existing != null) {
            wrapperCache.put(cacheKey, existing);
            return existing;
        }

        ModifierWrapperTrait wrapper = new ModifierWrapperTrait(wrapperId, color, modifier.getIdentifier(), level);
        TinkerRegistry.addTrait(wrapper);
        wrapperCache.put(cacheKey, wrapper);

        Shiba.logger.info("Created wrapper trait '{}' for modifier '{}' (level={})", wrapperId, modifier.getIdentifier(), level);
        return wrapper;
    }

    private void clearPartTraits(Material material, String partType) {
        try {
            Field traitsField = Material.class.getDeclaredField("traits");
            traitsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<String, List<ITrait>> traitsMap = (Map<String, List<ITrait>>) traitsField.get(material);
            if (traitsMap.containsKey(partType)) {
                traitsMap.get(partType).clear();
                Shiba.logger.debug("Cleared traits for material {} part {}", material.getIdentifier(), partType);
            }
        } catch (Exception e) {
            Shiba.logger.error("Failed to clear traits for material " + material.getIdentifier() + " part " + partType, e);
        }
    }
}