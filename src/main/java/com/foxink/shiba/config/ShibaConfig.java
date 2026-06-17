package com.foxink.shiba.config;

import java.util.*;

public class ShibaConfig {
    public GlobalNerf globalNerf = new GlobalNerf();
    public Map<String, ToolMaterialStats> toolMaterialOverrides = new HashMap<>();
    public Map<String, ArmorMaterialStats> armorMaterialOverrides = new HashMap<>();
    public Map<String, Integer> modifierLimits = new HashMap<>();
    public Map<String, List<String>> modifierRecipes = new HashMap<>();

    // 工具和盔甲共用
    public List<TraitToModifierEntry> traitToModifier = new ArrayList<>();

    // 工具
    public List<ModifierToTraitEntry> modifierToTrait = new ArrayList<>();

    // 盔甲专用
    public List<ModifierToTraitEntry> armorModifierToTrait = new ArrayList<>();

    // 材料流体配置（可选，不配就只走部件加工台）
    public Map<String, MaterialFluidConfig> materialFluids = new HashMap<>();

    // 材料完整定义（由注册 GUI 写入，优先于 materialFluids）
    public Map<String, MaterialDefinition> materialDefinitions = new HashMap<>();

    public Map<String, String> customMaterialNames = new HashMap<>();
    public Map<String, TraitLocalization> customTraitLocalizations = new HashMap<>();
    public Map<String, Map<String, List<String>>> materialTraits = new HashMap<>();
    public Map<String, Map<String, List<String>>> armorMaterialTraits = new HashMap<>();
    public Map<String, YoyoMaterialStats> yoyoMaterialOverrides = new HashMap<>();  // 悠悠球
    public boolean enableFullEditMode = true;
}
