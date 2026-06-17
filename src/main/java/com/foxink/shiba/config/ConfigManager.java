package com.foxink.shiba.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.foxink.shiba.Shiba;

import java.io.*;
import java.util.*;

public class ConfigManager {
    private static final File CONFIG_DIR = new File("config/shiba");
    private static final File CONFIG_FILE = new File(CONFIG_DIR, "shiba_config.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ShibaConfig instance = null;

    public static void load() {
        if (!CONFIG_DIR.exists()) {
            CONFIG_DIR.mkdirs();
        }
        if (!CONFIG_FILE.exists()) {
            instance = createDefault();
            save();
            Shiba.logger.info("Created default shiba_config.json");
            return;
        }
        try (Reader reader = new FileReader(CONFIG_FILE)) {
            instance = GSON.fromJson(reader, ShibaConfig.class);
            if (instance == null) {
                Shiba.logger.warn("Config file is empty or invalid, creating default");
                instance = createDefault();
                save();
            }
            Shiba.logger.info("Loaded shiba_config.json");
        } catch (IOException e) {
            Shiba.logger.error("Failed to load config", e);
            instance = createDefault();
        }
    }

    public static void save() {
        if (instance == null) return;
        try (Writer writer = new FileWriter(CONFIG_FILE)) {
            GSON.toJson(instance, writer);
            Shiba.logger.info("Saved shiba_config.json");
        } catch (IOException e) {
            Shiba.logger.error("Failed to save config", e);
        }
    }

    public static ShibaConfig get() {
        if (instance == null) load();
        return instance;
    }

    private static ShibaConfig createDefault() {
        ShibaConfig cfg = new ShibaConfig();

        // ========== 全局缩放默认值 ==========
        cfg.globalNerf.durability = 100;
        cfg.globalNerf.miningSpeed = 100;
        cfg.globalNerf.attack = 100;
        cfg.globalNerf.drawSpeed = 100;
        cfg.globalNerf.range = 100;
        cfg.globalNerf.bonusDamage = 100;
        cfg.globalNerf.armorDurability = 100;
        cfg.globalNerf.armorDefense = 100;
        cfg.globalNerf.armorToughness = 100;
        cfg.globalNerf.armorModifier = 100;
        cfg.globalNerf.hardcore = false;

        // ========== 修饰符上限默认值 ==========
        cfg.modifierLimits.put("haste", 10);
        cfg.modifierLimits.put("reinforced", 10);
        cfg.modifierLimits.put("sharpness", 10);
        cfg.modifierLimits.put("knockback", 5);
        cfg.modifierLimits.put("fiery", 5);
        cfg.modifierLimits.put("necrotic", 5);
        cfg.modifierLimits.put("smite", 10);
        cfg.modifierLimits.put("bane_of_arthropods", 10);

        // ========== 修饰符配方替换默认值 ==========
        cfg.modifierRecipes.put("haste", Arrays.asList(
                "minecraft:redstone=1",
                "minecraft:redstone_block=9",
                "minecraft:gold_ingot=5"
        ));
        cfg.modifierRecipes.put("sharpness", Arrays.asList(
                "minecraft:quartz=1",
                "minecraft:gold_ingot=10"
        ));
        cfg.modifierRecipes.put("knockback", Arrays.asList(
                "minecraft:piston=1",
                "minecraft:slime_ball=5"
        ));
        cfg.modifierRecipes.put("fiery", Arrays.asList(
                "minecraft:flint_and_steel=1",
                "minecraft:blaze_powder=5"
        ));
        cfg.modifierRecipes.put("necrotic", Arrays.asList(
                "minecraft:rotten_flesh=10",
                "minecraft:skull:0=1"
        ));

        // ========== 特质转修饰符默认值 ==========
        TraitToModifierEntry ecological = new TraitToModifierEntry();
        ecological.traitId = "ecological";
        ecological.modifierId = "shiba_ecological";
        ecological.maxLevel = 1;
        ecological.requiredModifiers = 1;
        ecological.recipes.add("minecraft:slime_ball");
        cfg.traitToModifier.add(ecological);

        TraitToModifierEntry writable = new TraitToModifierEntry();
        writable.traitId = "writable";
        writable.modifierId = "shiba_writable";
        writable.maxLevel = 3;
        writable.requiredModifiers = 1;
        writable.recipes.add("minecraft:paper=8");
        cfg.traitToModifier.add(writable);

        // ========== 修饰符转特质默认值 ==========
        ModifierToTraitEntry hasteTrait = new ModifierToTraitEntry();
        hasteTrait.modifierId = "haste";
        hasteTrait.traitId = "shiba_haste_trait";
        hasteTrait.level = 5;
        hasteTrait.color = 0xFFAA00;
        cfg.modifierToTrait.add(hasteTrait);

        ModifierToTraitEntry sharpTrait = new ModifierToTraitEntry();
        sharpTrait.modifierId = "sharpness";
        sharpTrait.traitId = "shiba_sharp_trait";
        sharpTrait.level = 3;
        sharpTrait.color = 0xAAFFAA;
        cfg.modifierToTrait.add(sharpTrait);

        ModifierToTraitEntry knockbackTrait = new ModifierToTraitEntry();
        knockbackTrait.modifierId = "knockback";
        knockbackTrait.traitId = "shiba_knockback_trait";
        knockbackTrait.level = 2;
        knockbackTrait.color = 0x44AA44;
        cfg.modifierToTrait.add(knockbackTrait);

        // ========== 工具材料覆盖示例 ==========
        ToolMaterialStats woodOverride = new ToolMaterialStats();
        woodOverride.headDurability = "60";
        woodOverride.headMiningSpeed = "2.0";
        woodOverride.headAttack = "0.0";
        woodOverride.headHarvestLevel = "0";
        woodOverride.handleModifier = "1.0";
        woodOverride.handleDurability = "0";
        woodOverride.extraDurability = "0";
        cfg.toolMaterialOverrides.put("wood", woodOverride);

        ToolMaterialStats ironOverride = new ToolMaterialStats();
        ironOverride.headDurability = "250";
        ironOverride.headMiningSpeed = "6.0";
        ironOverride.headAttack = "2.0";
        ironOverride.headHarvestLevel = "2";
        ironOverride.handleModifier = "1.0";
        ironOverride.handleDurability = "50";
        ironOverride.extraDurability = "30";
        cfg.toolMaterialOverrides.put("iron", ironOverride);

        // ========== 盔甲材料覆盖示例 ==========
        ArmorMaterialStats ironArmorOverride = new ArmorMaterialStats();
        ironArmorOverride.coreDurability = "15";
        ironArmorOverride.coreDefense = "15";
        ironArmorOverride.platesModifier = "0.85";
        ironArmorOverride.platesDurability = "5";
        ironArmorOverride.platesToughness = "0";
        ironArmorOverride.trimExtraDurability = "3.5";
        cfg.armorMaterialOverrides.put("iron", ironArmorOverride);

        // ========== 工具材料特质示例 ==========
        Map<String, List<String>> woodTraits = new HashMap<>();
        woodTraits.put("head", Arrays.asList("ecological"));
        woodTraits.put("handle", Arrays.asList("ecological"));
        woodTraits.put("extra", Arrays.asList("ecological"));
        cfg.materialTraits.put("wood", woodTraits);

        Map<String, List<String>> ironTraits = new HashMap<>();
        ironTraits.put("head", Arrays.asList("magnetic", "reinforced"));
        ironTraits.put("handle", Arrays.asList("magnetic"));
        cfg.materialTraits.put("iron", ironTraits);

        // ========== 盔甲材料特质示例 ==========
        Map<String, List<String>> ironArmorTraits = new HashMap<>();
        ironArmorTraits.put("core", Arrays.asList("magnetic"));
        ironArmorTraits.put("plates", Arrays.asList("magnetic"));
        ironArmorTraits.put("trim", Arrays.asList("magnetic"));
        cfg.armorMaterialTraits.put("iron", ironArmorTraits);

        // ========== 自定义材料名称示例 ==========
        cfg.customMaterialNames.put("wood", "橡木");
        cfg.customMaterialNames.put("iron", "铁");

        // ========== 特质本地化示例 ==========
        TraitLocalization hasteLocal = new TraitLocalization();
        hasteLocal.name = "超级急促";
        hasteLocal.description = "增加挖掘速度和攻击速度";
        cfg.customTraitLocalizations.put("shiba_haste_trait", hasteLocal);

        TraitLocalization sharpLocal = new TraitLocalization();
        sharpLocal.name = "超级锋利";
        sharpLocal.description = "增加攻击伤害";
        cfg.customTraitLocalizations.put("shiba_sharp_trait", sharpLocal);

        return cfg;
    }
}