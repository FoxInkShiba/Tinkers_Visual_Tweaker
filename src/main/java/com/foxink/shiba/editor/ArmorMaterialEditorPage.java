package com.foxink.shiba.editor;

import c4.conarm.lib.materials.ArmorMaterialType;
import com.foxink.shiba.Shiba;
import com.foxink.shiba.book.TraitSelectionGui;
import com.foxink.shiba.config.ArmorMaterialStats;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.gui.ArmorCreatorGui;
import com.foxink.shiba.gui.ArmorSelectionGui;
import com.foxink.shiba.util.NumberUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.common.Loader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.gui.book.GuiBook;
import slimeknights.mantle.client.gui.book.element.*;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.materials.IMaterialStats;
import slimeknights.tconstruct.library.traits.ITrait;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

public class ArmorMaterialEditorPage extends BaseEditorPage {

    // 盔甲部件标志
    private boolean hasCore, hasPlates, hasTrim;

    // 部件数值
    private String coreDur, coreDef;
    private String platesMod, platesDur, platesTough;
    private String trimExtra;

    // ConArm 类型名称（通过反射获取）
    private String coreType;
    private String platesType;
    private String trimType;

    public ArmorMaterialEditorPage() {
        super();
        this.isArmor = true;
        initArmorTypes();
    }

    private void initArmorTypes() {
        if (!Loader.isModLoaded("conarm")) return;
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

    @Override
    protected void refreshMaterialsList() {
        materials = new ArrayList<>();
        for (Material m : TinkerRegistry.getAllMaterials()) {
            String id = m.getIdentifier();
            if (m != Material.UNKNOWN && !id.startsWith("_internal") && !id.equals("unknown")) {
                materials.add(m);
            }
        }
    }

    @Override
    protected void loadMaterial(String materialId) {
        if (!isConArmLoaded()) return;

        this.currentMaterialId = materialId;
        this.currentMaterial = TinkerRegistry.getMaterial(materialId);
        if (currentMaterial == Material.UNKNOWN) return;

        hasCore = currentMaterial.hasStats(coreType);
        hasPlates = currentMaterial.hasStats(platesType);
        hasTrim = currentMaterial.hasStats(trimType);

        ArmorMaterialStats stats = getStatsFromConfig(materialId);

        // 配置优先：管理员添加的部件重启后 hasStats() 返回 false，但配置里有值
        if (!hasCore && !stats.coreDurability.equals("d")) hasCore = true;
        if (!hasPlates && !stats.platesModifier.equals("d")) hasPlates = true;
        if (!hasTrim && !stats.trimExtraDurability.equals("d")) hasTrim = true;

        if (hasCore) {
            try {
                Object coreStats = getStatsObject(currentMaterial, coreType);
                if (coreStats != null) {
                    coreDur = stats.coreDurability.equals("d") ? String.valueOf(getFieldValue(coreStats, "durability")) : stats.coreDurability;
                    coreDef = stats.coreDefense.equals("d") ? String.valueOf(getFieldValue(coreStats, "defense")) : stats.coreDefense;
                } else {
                    coreDur = coreDef = "d";
                }
            } catch (Exception e) {
                coreDur = coreDef = "d";
            }
        } else {
            coreDur = coreDef = "d";
        }

        if (hasPlates) {
            try {
                Object platesStats = getStatsObject(currentMaterial, platesType);
                if (platesStats != null) {
                    platesMod = stats.platesModifier.equals("d") ? String.valueOf(getFieldValue(platesStats, "modifier")) : stats.platesModifier;
                    platesDur = stats.platesDurability.equals("d") ? String.valueOf(getFieldValue(platesStats, "durability")) : stats.platesDurability;
                    platesTough = stats.platesToughness.equals("d") ? String.valueOf(getFieldValue(platesStats, "toughness")) : stats.platesToughness;
                } else {
                    platesMod = platesDur = platesTough = "d";
                }
            } catch (Exception e) {
                platesMod = platesDur = platesTough = "d";
            }
        } else {
            platesMod = platesDur = platesTough = "d";
        }

        if (hasTrim) {
            try {
                Object trimStats = getStatsObject(currentMaterial, trimType);
                if (trimStats != null) {
                    trimExtra = stats.trimExtraDurability.equals("d") ? String.valueOf(getFieldValue(trimStats, "extraDurability")) : stats.trimExtraDurability;
                } else {
                    trimExtra = "d";
                }
            } catch (Exception e) {
                trimExtra = "d";
            }
        } else {
            trimExtra = "d";
        }

        loadTraitsForMaterial();
    }

    private Object getStatsObject(Material material, String statType) {
        try {
            Method getStatsMethod = Material.class.getMethod("getStats", String.class);
            return getStatsMethod.invoke(material, statType);
        } catch (Exception e) {
            return null;
        }
    }

    private float getFieldValue(Object stats, String fieldName) {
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

    private ArmorMaterialStats getStatsFromConfig(String materialId) {
        return ConfigManager.get().armorMaterialOverrides.getOrDefault(materialId, new ArmorMaterialStats());
    }

    @Override
    protected void saveCurrentStats() {
        ArmorMaterialStats stats = ConfigManager.get().armorMaterialOverrides.getOrDefault(currentMaterialId, new ArmorMaterialStats());
        boolean hasAnyNonD = false;

        // ===== Core 部件 =====
        if (hasCore) {
            boolean hasCoreValues = !coreDur.equals("d") || !coreDef.equals("d");
            if (hasCoreValues) {
                stats.coreDurability = coreDur;
                stats.coreDefense = coreDef;
                hasAnyNonD = true;
            } else {
                stats.coreDurability = "d";
                stats.coreDefense = "d";
            }
        }

        // ===== Plates 部件 =====
        if (hasPlates) {
            boolean hasPlatesValues = !platesMod.equals("d") || !platesDur.equals("d") || !platesTough.equals("d");
            if (hasPlatesValues) {
                stats.platesModifier = platesMod;
                stats.platesDurability = platesDur;
                stats.platesToughness = platesTough;
                hasAnyNonD = true;
            } else {
                stats.platesModifier = "d";
                stats.platesDurability = "d";
                stats.platesToughness = "d";
            }
        }

        // ===== Trim 部件 =====
        if (hasTrim) {
            if (!trimExtra.equals("d")) {
                stats.trimExtraDurability = trimExtra;
                hasAnyNonD = true;
            } else {
                stats.trimExtraDurability = "d";
            }
        }

        // ===== 写入或移除配置 =====
        if (hasAnyNonD) {
            ConfigManager.get().armorMaterialOverrides.put(currentMaterialId, stats);
        } else {
            ConfigManager.get().armorMaterialOverrides.remove(currentMaterialId);
        }
        ConfigManager.save();
    }

    // ===== 辅助方法 =====
    private boolean isAllD(ArmorMaterialStats stats) {
        return stats.coreDurability.equals("d") && stats.coreDefense.equals("d") &&
                stats.platesModifier.equals("d") && stats.platesDurability.equals("d") && stats.platesToughness.equals("d") &&
                stats.trimExtraDurability.equals("d");
    }

    @Override
    protected void loadTraitsForMaterial() {
        if (!isConArmLoaded()) return;

        traitsByPart = new HashMap<>();
        for (String part : getSupportedParts()) {
            traitsByPart.put(part, new ArrayList<>());
        }

        // 从配置文件加载已保存的特质（不过滤，全部显示）
        Map<String, List<String>> savedTraits = ConfigManager.get().armorMaterialTraits.getOrDefault(currentMaterialId, new HashMap<>());
        for (Map.Entry<String, List<String>> entry : savedTraits.entrySet()) {
            String part = entry.getKey();
            if (traitsByPart.containsKey(part)) {
                traitsByPart.get(part).addAll(entry.getValue());
            }
        }

        // 对于没有用户配置的部位，从材料加载该部位应有的默认词条
        if (currentMaterial != Material.UNKNOWN) {
            for (String part : traitsByPart.keySet()) {
                if (savedTraits.containsKey(part) && !savedTraits.get(part).isEmpty()) {
                    continue;
                }

                // 获取该盔甲部件对应的统计类型
                String statType = getArmorStatTypeForPart(part);
                if (statType != null) {
                    for (ITrait trait : currentMaterial.getAllTraitsForStats(statType)) {
                        String tid = trait.getIdentifier();
                        if (!traitsByPart.get(part).contains(tid)) {
                            traitsByPart.get(part).add(tid);
                        }
                    }
                }
            }
        }

        for (List<String> list : traitsByPart.values()) {
            Set<String> set = new LinkedHashSet<>(list);
            list.clear();
            list.addAll(set);
        }
    }

    private String getArmorStatTypeForPart(String part) {
        switch (part) {
            case "core": return ArmorMaterialType.CORE;
            case "plates": return ArmorMaterialType.PLATES;
            case "trim": return ArmorMaterialType.TRIM;
            default: return null;
        }
    }

    @Override
    protected void saveTraitsForPart(String part) {
        if (!isConArmLoaded()) return;

        Map<String, List<String>> allTraits = ConfigManager.get().armorMaterialTraits.computeIfAbsent(currentMaterialId, k -> new HashMap<>());

        if (traitsByPart.containsKey(part)) {
            List<String> partTraits = traitsByPart.get(part);
            partTraits.removeIf(tid -> tid == null || tid.equals("shiba_empty"));
            if (partTraits.isEmpty()) {
                allTraits.remove(part);
            } else {
                allTraits.put(part, new ArrayList<>(partTraits));
            }
        }
        ConfigManager.save();
    }

    @Override
    protected List<String> getSupportedParts() {
        List<String> parts = new ArrayList<>();
        if (hasCore) parts.add("core");
        if (hasPlates) parts.add("plates");
        if (hasTrim) parts.add("trim");
        parts.add("admin");
        parts.add("modifier_edit");
        parts.add("trait_to_modifier");
        parts.add("modifier_to_trait");
        return parts;
    }

    @Override
    protected String getTabName(String part) {
        switch (part) {
            case "core": return I18n.format("shiba.armor.tab.core");
            case "plates": return I18n.format("shiba.armor.tab.plates");
            case "trim": return I18n.format("shiba.armor.tab.trim");
            case "admin": return I18n.format("shiba.tab.admin");
            case "modifier_edit": return I18n.format("shiba.tab.modifier_edit");
            case "trait_to_modifier": return I18n.format("shiba.tab.trait_to_modifier");
            case "modifier_to_trait": return I18n.format("shiba.tab.modifier_to_trait");
            default: return part;
        }
    }

    @Override
    protected int buildPartEditor(ArrayList<BookElement> list, int y, String part) {
        if (part.equals("admin")) {
            return buildAdminEditor(list, y);
        }

        switch (part) {
            case "core":
                if (hasCore) {
                    y = buildStatRow(list, y, I18n.format("shiba.armor.core.durability"), coreDur, val -> { coreDur = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.armor.core.defense"), coreDef, val -> { coreDef = val; saveCurrentStats(); });
                }
                break;
            case "plates":
                if (hasPlates) {
                    y = buildStatRow(list, y, I18n.format("shiba.armor.plates.modifier"), platesMod, val -> { platesMod = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.armor.plates.durability"), platesDur, val -> { platesDur = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.armor.plates.toughness"), platesTough, val -> { platesTough = val; saveCurrentStats(); });
                }
                break;
            case "trim":
                if (hasTrim) {
                    y = buildStatRow(list, y, I18n.format("shiba.armor.trim.extra_durability"), trimExtra, val -> { trimExtra = val; saveCurrentStats(); });
                }
                break;
        }
        return y;
    }

    @Override
    protected int buildAdminEditor(ArrayList<BookElement> list, int y) {
        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.admin.add_part_to", getMaterialDisplayName(currentMaterial))));
        y += 16;

        list.add(new SimpleButton(15, y, 80, 14, I18n.format("shiba.admin.remove_all_parts"), () -> {
            removeAllArmorPartsFromMaterial();
            refreshPage();
        }));
        y += 20;

        String[] parts = {"core", "plates", "trim"};
        int px = 15;
        for (String p : parts) {
            final String partName = p;
            boolean alreadyHas = false;
            switch (partName) {
                case "core": alreadyHas = hasCore; break;
                case "plates": alreadyHas = hasPlates; break;
                case "trim": alreadyHas = hasTrim; break;
            }

            if (!alreadyHas) {
                list.add(new PartButton(px, y, 45, 14, getTabName(partName), () -> {
                    addArmorPartToMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                px += 50;
            } else {
                list.add(new PartButton(px, y, 30, 14, getTabName(partName), () -> {
                    removeArmorPartFromMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                list.add(new SimpleButton(px + 32, y, 14, 14, "X", () -> {
                    removeArmorPartFromMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                px += 50;
            }

            if (px > GuiBook.PAGE_WIDTH - 30) {
                px = 15;
                y += 18;
            }
        }

        boolean allHave = hasCore && hasPlates && hasTrim;
        if (allHave) {
            y += 20;
            list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.admin.all_parts_added")));
            y += 20;
        }

        return y + 10;
    }

    @Override
    protected void openMaterialSelector() {
        if (!isConArmLoaded()) return;
        Minecraft.getMinecraft().displayGuiScreen(new ArmorSelectionGui(
                (GuiScreen) guiBook,
                materials,
                material -> {
                    materialIndex = materials.indexOf(material);
                    loadMaterial(material.getIdentifier());
                    refreshPage();
                },
                this::openMaterialCreator
        ));
    }

    @Override
    protected void openMaterialCreator() {
        if (!isConArmLoaded()) return;
        Minecraft.getMinecraft().displayGuiScreen(new ArmorCreatorGui(
                (GuiScreen) guiBook,
                (id, name, color, coreD, coreA, platesM, platesD, platesT, trimD) -> {
                    registerNewArmorMaterial(id, name, color, coreD, coreA, platesM, platesD, platesT, trimD);
                    refreshPage();
                }
        ));
    }

    @Override
    protected void openTraitSelector(String part) {
        Minecraft.getMinecraft().displayGuiScreen(new TraitSelectionGui(
                currentMaterial,
                part,
                traitId -> {
                    List<String> partTraits = traitsByPart.get(part);
                    if (partTraits != null) {
                        if (partTraits.contains(traitId)) {
                            partTraits.remove(traitId);
                        } else {
                            partTraits.add(traitId);
                        }
                        saveTraitsForPart(part);
                        refreshPage();
                    }
                }
        ));
    }

    // ========== 盔甲部件操作 ==========

    private void addArmorPartToMaterial(Material material, String part) {
        if (material == Material.UNKNOWN || !isConArmLoaded()) return;
        Shiba.logger.info("Adding armor part {} to material {}", part, material.getIdentifier());

        try {
            Class<?> coreClass = Class.forName("c4.conarm.lib.materials.CoreMaterialStats");
            Class<?> platesClass = Class.forName("c4.conarm.lib.materials.PlatesMaterialStats");
            Class<?> trimClass = Class.forName("c4.conarm.lib.materials.TrimMaterialStats");

            switch (part) {
                case "core":
                    if (!material.hasStats(coreType)) {
                        Object coreStats = coreClass.getConstructor(float.class, float.class).newInstance(10f, 5f);
                        material.addStats((IMaterialStats) coreStats);
                        hasCore = true;
                        coreDur = "10";
                        coreDef = "5";
                    }
                    break;
                case "plates":
                    if (!material.hasStats(platesType)) {
                        Object platesStats = platesClass.getConstructor(float.class, float.class, float.class).newInstance(1.0f, 5f, 0f);
                        material.addStats((IMaterialStats) platesStats);
                        hasPlates = true;
                        platesMod = "1.0";
                        platesDur = "5";
                        platesTough = "0";
                    }
                    break;
                case "trim":
                    if (!material.hasStats(trimType)) {
                        Object trimStats = trimClass.getConstructor(float.class).newInstance(2f);
                        material.addStats((IMaterialStats) trimStats);
                        hasTrim = true;
                        trimExtra = "2";
                    }
                    break;
                default:
                    return;
            }
            saveCurrentStats();
            refreshPage();
            showMessage("Successfully added " + getTabName(part) + " part to " + getMaterialDisplayName(material));
        } catch (Exception e) {
            Shiba.logger.error("Failed to add armor part", e);
            showMessage("Failed to add part: " + e.getMessage());
        }
    }

    private void removeArmorPartFromMaterial(Material material, String part) {
        if (material == Material.UNKNOWN || !isConArmLoaded()) return;

        // ===== 获取当前配置，如果不存在则从 Material 读取所有值创建完整配置 =====
        ArmorMaterialStats stats = ConfigManager.get().armorMaterialOverrides.get(currentMaterialId);
        if (stats == null) {
            stats = new ArmorMaterialStats();
            if (material.hasStats(coreType)) {
                Object coreStats = getStatsObject(material, coreType);
                if (coreStats != null) {
                    stats.coreDurability = String.valueOf(getFieldValue(coreStats, "durability"));
                    stats.coreDefense = String.valueOf(getFieldValue(coreStats, "defense"));
                }
            }
            if (material.hasStats(platesType)) {
                Object platesStats = getStatsObject(material, platesType);
                if (platesStats != null) {
                    stats.platesModifier = String.valueOf(getFieldValue(platesStats, "modifier"));
                    stats.platesDurability = String.valueOf(getFieldValue(platesStats, "durability"));
                    stats.platesToughness = String.valueOf(getFieldValue(platesStats, "toughness"));
                }
            }
            if (material.hasStats(trimType)) {
                Object trimStats = getStatsObject(material, trimType);
                if (trimStats != null) {
                    stats.trimExtraDurability = String.valueOf(getFieldValue(trimStats, "extraDurability"));
                }
            }
        }

        // ===== 只修改被删除的部件为 "d" =====
        switch (part) {
            case "core":
                stats.coreDurability = "d";
                stats.coreDefense = "d";
                hasCore = false;
                coreDur = coreDef = "d";
                break;
            case "plates":
                stats.platesModifier = "d";
                stats.platesDurability = "d";
                stats.platesToughness = "d";
                hasPlates = false;
                platesMod = platesDur = platesTough = "d";
                break;
            case "trim":
                stats.trimExtraDurability = "d";
                hasTrim = false;
                trimExtra = "d";
                break;
            default:
                return;
        }

        ConfigManager.get().armorMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();

        Map<String, List<String>> traitsMap = ConfigManager.get().armorMaterialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.remove(part);
            ConfigManager.save();
        }

        showMessage("Removed " + getTabName(part) + " part, restart to apply changes");
        refreshPage();
    }


    // ========== 新建盔甲材料 ==========

    private void registerNewArmorMaterial(String id, String name, String color,
                                          float coreD, float coreA, float platesM, float platesD, float platesT, float trimD) {
        if (!isConArmLoaded()) {
            showMessage("Construct's Armory is not loaded");
            return;
        }

        if (id == null || id.isEmpty()) {
            showMessage("Material ID cannot be empty");
            return;
        }

        if (TinkerRegistry.getMaterial(id) != Material.UNKNOWN) {
            showMessage("Material " + id + " already exists");
            return;
        }

        int colorInt = 0xFFFFFF;
        if (color != null && !color.isEmpty()) {
            try {
                if (color.startsWith("0x") || color.startsWith("0X")) {
                    colorInt = Integer.decode(color);
                } else {
                    colorInt = Integer.parseInt(color, 16);
                }
            } catch (NumberFormatException e) {
                showMessage("Invalid color format, using white");
            }
        }

        try {
            // 创建自定义材料
            Class<?> customMaterialClass = Class.forName("com.foxink.shiba.materials.CustomMaterial");
            Object newMaterial = customMaterialClass.getConstructor(String.class, int.class).newInstance(id, colorInt);

            Method setCustomName = customMaterialClass.getMethod("setCustomName", String.class);
            setCustomName.invoke(newMaterial, name);

            Method setCraftable = Material.class.getMethod("setCraftable", boolean.class);
            Method setCastable = Material.class.getMethod("setCastable", boolean.class);
            setCraftable.invoke(newMaterial, true);
            setCastable.invoke(newMaterial, true);

            Method addMaterial = TinkerRegistry.class.getMethod("addMaterial", Material.class);
            addMaterial.invoke(null, newMaterial);

            // 添加盔甲部件
            Class<?> coreClass = Class.forName("c4.conarm.lib.materials.CoreMaterialStats");
            Class<?> platesClass = Class.forName("c4.conarm.lib.materials.PlatesMaterialStats");
            Class<?> trimClass = Class.forName("c4.conarm.lib.materials.TrimMaterialStats");

            Method addStats = Material.class.getMethod("addStats", IMaterialStats.class);
            addStats.invoke(newMaterial, coreClass.getConstructor(float.class, float.class).newInstance(coreD, coreA));
            addStats.invoke(newMaterial, platesClass.getConstructor(float.class, float.class, float.class).newInstance(platesM, platesD, platesT));
            addStats.invoke(newMaterial, trimClass.getConstructor(float.class).newInstance(trimD));

            // 保存自定义名称
            ConfigManager.get().customMaterialNames.put(id, name);
            ConfigManager.save();

            refreshMaterialsList();
            materialIndex = materials.size() - 1;
            loadMaterial(id);

            showMessage("Armor material " + name + " registered successfully");
            showMessage("Restart game to complete registration");

        } catch (Exception e) {
            Shiba.logger.error("Failed to register armor material", e);
            showMessage("Armor material registration failed: " + e.getMessage());
        }
    }

    @Override
    public void build(BookData book, ArrayList<BookElement> list, boolean rightSide) {
        if (!isConArmLoaded()) {
            list.add(new ElementText(15, 50, 180, 10, I18n.format("shiba.armor.error.not_loaded")));
            return;
        }

        String displayName = getMaterialDisplayName(currentMaterial);
        addTitle(list, I18n.format("shiba.armor.title.editor") + " - " + displayName);

        int y = 25;

        int prevIdx = materialIndex - 1;
        if (prevIdx < 0) prevIdx = materials.size() - 1;
        final int prevIndex = prevIdx;
        list.add(new SimpleButton(10, y, 20, 14, "<", () -> {
            materialIndex = prevIndex;
            loadMaterial(materials.get(materialIndex).getIdentifier());
            refreshPage();
        }));

        list.add(new ElementText(35, y + 2, 120, 10, displayName));
        list.add(new SimpleButton(160, y, 20, 14, "▽", this::openMaterialSelector));

        int nextIdx = materialIndex + 1;
        if (nextIdx >= materials.size()) nextIdx = 0;
        final int nextIndex = nextIdx;
        list.add(new SimpleButton(185, y, 20, 14, ">", () -> {
            materialIndex = nextIndex;
            loadMaterial(materials.get(materialIndex).getIdentifier());
            refreshPage();
        }));

        y += 20;

        List<String> supportedParts = getSupportedParts();
        if (supportedParts.isEmpty()) {
            list.add(new ElementText(15, y + 20, 150, 10, I18n.format("shiba.error.no_parts")));
            return;
        }

        if (selectedTab >= supportedParts.size()) {
            selectedTab = 0;
        }

        int tx = 10;
        for (int i = 0; i < supportedParts.size(); i++) {
            final String part = supportedParts.get(i);
            final int tabIndex = i;
            String tabName = getTabName(part);
            list.add(new TabButton(tx, y, 35, 16, tabName, selectedTab == tabIndex, () -> {
                selectedTab = tabIndex;
                refreshPage();
            }));
            tx += 37;
        }

        y += 25;

        String currentPart = supportedParts.get(selectedTab);

        if (currentPart.equals("modifier_edit")) {
            buildModifierEditor(list, y);
            return;
        }
        if (currentPart.equals("trait_to_modifier")) {
            buildTraitToModifierEditor(list, y);
            return;
        }
        if (currentPart.equals("modifier_to_trait")) {
            buildModifierToTraitEditor(list, y);
            return;
        }

        list.add(new FoldableSection(15, y, "shiba.section.stats", sectionExpanded.get("stats"), () -> {
            sectionExpanded.put("stats", !sectionExpanded.get("stats"));
            refreshPage();
        }));
        y += 14;

        if (sectionExpanded.get("stats")) {
            y = buildPartEditor(list, y, currentPart);
        } else {
            y += 5;
        }

        y += 10;

        if (!currentPart.equals("admin")) {
            list.add(new FoldableSection(15, y, "shiba.section.traits", sectionExpanded.get("traits"), () -> {
                sectionExpanded.put("traits", !sectionExpanded.get("traits"));
                refreshPage();
            }));
            y += 14;

            if (sectionExpanded.get("traits")) {
                list.add(new ElementText(15, y, 100, 10, I18n.format("shiba.traits.title") + " (" + getTabName(currentPart) + ")"));
                y += 12;

                int startX = 15;
                int startY = y;
                int buttonWidth = 80;
                int buttonHeight = 16;
                int verticalStep = buttonHeight;
                int maxPerColumn = 8;

                List<String> partTraits = traitsByPart.get(currentPart);
                if (partTraits != null && !partTraits.isEmpty()) {
                    int total = partTraits.size();
                    for (int i = 0; i < total; i++) {
                        String tid = partTraits.get(i);
                        int col = i / maxPerColumn;
                        int row = i % maxPerColumn;
                        int x = startX + col * (buttonWidth + 5);
                        int yPos = startY + row * verticalStep;

                        final String ftid = tid;
                        final String fpart = currentPart;
                        String displayName2 = (tid.equals("shiba_empty")) ? I18n.format("shiba.trait.empty") :
                                (TinkerRegistry.getTrait(tid) != null ? TinkerRegistry.getTrait(tid).getLocalizedName() : tid);
                        list.add(new TraitButton(x, yPos, tid, () -> {
                            List<String> fpartTraits = traitsByPart.get(fpart);
                            if (fpartTraits != null) {
                                fpartTraits.remove(ftid);
                                saveTraitsForPart(fpart);
                                refreshPage();
                            }
                        }));
                    }

                    int lastIndex = total - 1;
                    int lastCol = lastIndex / maxPerColumn;
                    int lastRow = lastIndex % maxPerColumn;
                    int nextRow = lastRow + 1;
                    int nextCol = lastCol;
                    if (nextRow >= maxPerColumn) {
                        nextRow = 0;
                        nextCol++;
                    }
                    int addX = startX + nextCol * (buttonWidth + 5);
                    int addY = startY + nextRow * verticalStep;
                    list.add(new AddButton(addX, addY, () -> openTraitSelector(currentPart)));

                    int totalHeight = ((total - 1) / maxPerColumn + 1) * verticalStep;
                    y = startY + totalHeight + 10;
                } else {
                    list.add(new AddButton(startX, startY, () -> openTraitSelector(currentPart)));
                    y = startY + buttonHeight + 10;
                }
            } else {
                y += 10;
            }
        }
    }
    private void removeAllArmorPartsFromMaterial() {
        if (currentMaterial == Material.UNKNOWN || !isConArmLoaded()) return;

        ArmorMaterialStats stats = ConfigManager.get().armorMaterialOverrides.get(currentMaterialId);
        if (stats == null) {
            stats = new ArmorMaterialStats();
            if (currentMaterial.hasStats(coreType)) {
                Object coreStats = getStatsObject(currentMaterial, coreType);
                if (coreStats != null) {
                    stats.coreDurability = String.valueOf(getFieldValue(coreStats, "durability"));
                    stats.coreDefense = String.valueOf(getFieldValue(coreStats, "defense"));
                }
            }
            if (currentMaterial.hasStats(platesType)) {
                Object platesStats = getStatsObject(currentMaterial, platesType);
                if (platesStats != null) {
                    stats.platesModifier = String.valueOf(getFieldValue(platesStats, "modifier"));
                    stats.platesDurability = String.valueOf(getFieldValue(platesStats, "durability"));
                    stats.platesToughness = String.valueOf(getFieldValue(platesStats, "toughness"));
                }
            }
            if (currentMaterial.hasStats(trimType)) {
                Object trimStats = getStatsObject(currentMaterial, trimType);
                if (trimStats != null) {
                    stats.trimExtraDurability = String.valueOf(getFieldValue(trimStats, "extraDurability"));
                }
            }
        }

        stats.coreDurability = "d";
        stats.coreDefense = "d";
        stats.platesModifier = "d";
        stats.platesDurability = "d";
        stats.platesToughness = "d";
        stats.trimExtraDurability = "d";

        hasCore = hasPlates = hasTrim = false;
        coreDur = coreDef = "d";
        platesMod = platesDur = platesTough = "d";
        trimExtra = "d";

        ConfigManager.get().armorMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();

        Map<String, List<String>> traitsMap = ConfigManager.get().armorMaterialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.clear();
            ConfigManager.save();
        }

        showMessage("All armor parts removed, restart to apply changes");
        refreshPage();
    }
}