package com.foxink.shiba.override;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.*;
import com.foxink.shiba.modifier.ModifierWrapperTrait;
import com.foxink.shiba.util.NumberUtils;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.*;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.traits.ITrait;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MaterialOverrideManager {

    private final ShibaConfig config;
    private final GlobalNerf nerf;
    private static final Map<String, ITrait> wrapperCache = new HashMap<>();

    public MaterialOverrideManager(ShibaConfig config) {
        this.config = config;
        this.nerf = config.globalNerf;
    }

    // ========== 工具材料覆盖（只处理配置的材料） ==========
    public void applyOverrides() {
        Shiba.logger.info("========== Applying tool material overrides ==========");

        java.util.HashSet<String> configuredMaterials = new java.util.HashSet<>();

        for (Map.Entry<String, ToolMaterialStats> entry : config.toolMaterialOverrides.entrySet()) {
            String materialId = entry.getKey();
            ToolMaterialStats override = entry.getValue();
            Material material = TinkerRegistry.getMaterial(materialId);
            if (material == Material.UNKNOWN) {
                Shiba.logger.warn("Material not found: {}", materialId);
                continue;
            }

            Shiba.logger.info("Processing material: {}", materialId);
            configuredMaterials.add(materialId);

            // ===== Head: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.headDurability, override.headMiningSpeed,
                    override.headAttack, override.headHarvestLevel)) {
                int dur = NumberUtils.parseIntCeil(override.headDurability, 0);
                float speed = parseFloat(override.headMiningSpeed, 0f);
                float attack = parseFloat(override.headAttack, 0f);
                int level = NumberUtils.parseIntCeil(override.headHarvestLevel, 0);
                dur = StatNerfUtil.nerfDurability(nerf, dur);
                speed = StatNerfUtil.nerfMiningSpeed(nerf, speed);
                attack = StatNerfUtil.nerfAttack(nerf, attack);
                material.addStats(new HeadMaterialStats(dur, speed, attack, level));
                Shiba.logger.debug("Applied HEAD override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.HEAD);
                Shiba.logger.debug("Removed HEAD stats for {} (all 'd')", materialId);
            }

            // ===== Handle: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.handleModifier, override.handleDurability)) {
                float mod = parseFloat(override.handleModifier, 0f);
                int dur = NumberUtils.parseIntCeil(override.handleDurability, 0);
                mod = StatNerfUtil.nerfAttack(nerf, mod);
                dur = StatNerfUtil.nerfDurability(nerf, dur);
                material.addStats(new HandleMaterialStats(mod, dur));
                Shiba.logger.debug("Applied HANDLE override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.HANDLE);
                Shiba.logger.debug("Removed HANDLE stats for {} (all 'd')", materialId);
            }

            // ===== Extra: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.extraDurability)) {
                int dur = NumberUtils.parseIntCeil(override.extraDurability, 0);
                dur = StatNerfUtil.nerfDurability(nerf, dur);
                material.addStats(new ExtraMaterialStats(dur));
                Shiba.logger.debug("Applied EXTRA override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.EXTRA);
                Shiba.logger.debug("Removed EXTRA stats for {} (all 'd')", materialId);
            }

            // ===== Bow: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.bowDrawSpeed, override.bowRange, override.bowBonusDamage)) {
                float draw = parseFloat(override.bowDrawSpeed, 0f);
                float range = parseFloat(override.bowRange, 0f);
                float bonus = parseFloat(override.bowBonusDamage, 0f);
                draw = StatNerfUtil.nerfDrawSpeed(nerf, draw);
                range = StatNerfUtil.nerfRange(nerf, range);
                bonus = StatNerfUtil.nerfBonusDamage(nerf, bonus);
                material.addStats(new BowMaterialStats(draw, range, bonus));
                Shiba.logger.debug("Applied BOW override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.BOW);
                Shiba.logger.debug("Removed BOW stats for {} (all 'd')", materialId);
            }

            // ===== Shaft: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.shaftModifier, override.shaftBonusAmmo)) {
                float mod = parseFloat(override.shaftModifier, 0f);
                int ammo = NumberUtils.parseIntCeil(override.shaftBonusAmmo, 0);
                mod = StatNerfUtil.nerfDrawSpeed(nerf, mod);
                ammo = StatNerfUtil.nerfDurability(nerf, ammo);
                material.addStats(new ArrowShaftMaterialStats(mod, ammo));
                Shiba.logger.debug("Applied SHAFT override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.SHAFT);
                Shiba.logger.debug("Removed SHAFT stats for {} (all 'd')", materialId);
            }

            // ===== Bowstring: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.bowstringModifier)) {
                float mod = parseFloat(override.bowstringModifier, 0f);
                mod = StatNerfUtil.nerfDrawSpeed(nerf, mod);
                material.addStats(new BowStringMaterialStats(mod));
                Shiba.logger.debug("Applied BOWSTRING override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.BOWSTRING);
                Shiba.logger.debug("Removed BOWSTRING stats for {} (all 'd')", materialId);
            }

            // ===== Fletching: 有非 "d" 值则覆盖，全部为 "d" 则删除 =====
            if (hasAnyNonD(override.fletchingAccuracy, override.fletchingModifier)) {
                float acc = parseFloat(override.fletchingAccuracy, 0f);
                float mod = parseFloat(override.fletchingModifier, 0f);
                acc = StatNerfUtil.nerfDrawSpeed(nerf, acc);
                mod = StatNerfUtil.nerfDrawSpeed(nerf, mod);
                material.addStats(new FletchingMaterialStats(acc, mod));
                Shiba.logger.debug("Applied FLETCHING override for {}", materialId);
            } else {
                removeStats(material, MaterialTypes.FLETCHING);
                Shiba.logger.debug("Removed FLETCHING stats for {} (all 'd')", materialId);
            }
        }

        // 对不在 override 配置中的材料也应用全局 nerf
        if (nerf.durability != 100 || nerf.miningSpeed != 100 || nerf.attack != 100 ||
                nerf.drawSpeed != 100 || nerf.range != 100 || nerf.bonusDamage != 100) {
            Shiba.logger.info("Applying global nerf to all tool materials...");
            for (Material material : TinkerRegistry.getAllMaterials()) {
                if (material == Material.UNKNOWN || material.isHidden()) continue;
                if (configuredMaterials.contains(material.getIdentifier())) continue;
                if (material.hasStats(MaterialTypes.HEAD)) {
                    HeadMaterialStats old = material.getStats(MaterialTypes.HEAD);
                    material.addStats(new HeadMaterialStats(
                            StatNerfUtil.nerfDurability(nerf, old.durability),
                            StatNerfUtil.nerfMiningSpeed(nerf, old.miningspeed),
                            StatNerfUtil.nerfAttack(nerf, old.attack),
                            old.harvestLevel));
                }
                if (material.hasStats(MaterialTypes.HANDLE)) {
                    HandleMaterialStats old = material.getStats(MaterialTypes.HANDLE);
                    material.addStats(new HandleMaterialStats(old.modifier,
                            StatNerfUtil.nerfDurability(nerf, old.durability)));
                }
                if (material.hasStats(MaterialTypes.EXTRA)) {
                    ExtraMaterialStats old = material.getStats(MaterialTypes.EXTRA);
                    material.addStats(new ExtraMaterialStats(
                            StatNerfUtil.nerfDurability(nerf, old.extraDurability)));
                }
                if (material.hasStats(MaterialTypes.BOW)) {
                    BowMaterialStats old = material.getStats(MaterialTypes.BOW);
                    material.addStats(new BowMaterialStats(
                            StatNerfUtil.nerfDrawSpeed(nerf, old.drawspeed),
                            StatNerfUtil.nerfRange(nerf, old.range),
                            StatNerfUtil.nerfBonusDamage(nerf, old.bonusDamage)));
                }
            }
        }

        Shiba.logger.info("========== Tool material overrides applied ==========");
    }

    // ========== 应用特质（自动包装未注册的 Modifier） ==========
    public void applyTraits() {
        Shiba.logger.info("========== Applying material traits (overwrite mode) ==========");
        Map<String, Map<String, List<String>>> traits = config.materialTraits;
        if (traits == null || traits.isEmpty()) {
            Shiba.logger.info("No material traits configured");
            return;
        }

        for (Map.Entry<String, Map<String, List<String>>> entry : traits.entrySet()) {
            String materialId = entry.getKey();
            Material material = TinkerRegistry.getMaterial(materialId);
            if (material == Material.UNKNOWN) {
                Shiba.logger.warn("Material not found: {}", materialId);
                continue;
            }

            for (Map.Entry<String, List<String>> partEntry : entry.getValue().entrySet()) {
                String part = partEntry.getKey();
                String partType = part.equals("all") ? null : part;

                // 1. 清除该部件上的所有现有词条
                if (partType != null) {
                    clearPartTraits(material, partType);
                } else {
                    // "all" 表示清除所有部件类型
                    for (IMaterialStats stats : material.getAllStats()) {
                        clearPartTraits(material, stats.getIdentifier());
                    }
                }

                // 2. 添加用户配置的词条
                for (String traitId : partEntry.getValue()) {
                    ITrait trait = ensureTraitRegistered(traitId);
                    if (trait != null) {
                        material.addTrait(trait, partType);
                        Shiba.logger.debug("Added trait {} to {} for part {}", traitId, materialId, partType);
                    } else {
                        Shiba.logger.warn("Cannot add trait {} to {}", traitId, materialId);
                    }
                }
            }
        }
        Shiba.logger.info("========== Material traits applied ==========");
    }

    // ========== 确保特质已注册（核心：自动包装未注册的 Modifier） ==========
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

        // 检查缓存
        if (wrapperCache.containsKey(cacheKey)) {
            Shiba.logger.debug("Returning cached wrapper for modifier: {}", modifier.getIdentifier());
            return wrapperCache.get(cacheKey);
        }

        // 获取颜色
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

        // 获取等级
        int level = 1;
        try {
            Field maxLevelField = modifier.getClass().getDeclaredField("maxLevel");
            maxLevelField.setAccessible(true);
            level = maxLevelField.getInt(modifier);
            if (level <= 0) level = 1;
        } catch (Exception e) {
            // 使用默认等级
        }

        // 使用唯一 ID 避免与原版冲突
        String wrapperId = "shiba_wrapped_" + modifier.getIdentifier();

        // 检查是否已经存在
        ITrait existing = TinkerRegistry.getTrait(wrapperId);
        if (existing != null) {
            wrapperCache.put(cacheKey, existing);
            return existing;
        }

        // 创建并注册包装 Trait
        ModifierWrapperTrait wrapper = new ModifierWrapperTrait(wrapperId, color, modifier.getIdentifier(), level);
        TinkerRegistry.addTrait(wrapper);
        wrapperCache.put(cacheKey, wrapper);

        Shiba.logger.info("Created wrapper trait '{}' for modifier '{}' (level={})", wrapperId, modifier.getIdentifier(), level);
        return wrapper;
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