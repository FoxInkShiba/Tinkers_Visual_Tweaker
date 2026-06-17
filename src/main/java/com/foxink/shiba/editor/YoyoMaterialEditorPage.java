package com.foxink.shiba.editor;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.book.TraitSelectionGui;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.YoyoMaterialStats;
import com.foxink.shiba.gui.MaterialSelectionGui;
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

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.*;

public class YoyoMaterialEditorPage extends BaseEditorPage {

    private boolean hasBody, hasAxle, hasCord;

    private String bodyWeight = "d", bodyAttack = "d", bodyDurability = "d";
    private String axleFriction = "d", axleModifier = "d";
    private String cordFriction = "d", cordLength = "d";

    public YoyoMaterialEditorPage() {
        super();
    }

    @Override
    protected void loadMaterial(String materialId) {
        if (!Loader.isModLoaded("yoyos")) return;

        this.currentMaterialId = materialId;
        this.currentMaterial = TinkerRegistry.getMaterial(materialId);
        if (currentMaterial == Material.UNKNOWN) return;

        hasBody = currentMaterial.hasStats("body");
        hasAxle = currentMaterial.hasStats("axle");
        hasCord = currentMaterial.hasStats("cord");

        YoyoMaterialStats stats = getStatsFromConfig(materialId);

        // 配置优先：管理员添加的部件在重启后 hasStats() 返回 false，但配置里有值
        if (!hasBody && !stats.bodyWeight.equals("d")) hasBody = true;
        if (!hasAxle && !stats.axleFriction.equals("d")) hasAxle = true;
        if (!hasCord && !stats.cordFriction.equals("d")) hasCord = true;

        if (hasBody) {
            bodyWeight = stats.bodyWeight.equals("d") ? readStat("body", "weight", "1") : stats.bodyWeight;
            bodyAttack = stats.bodyAttack.equals("d") ? readStat("body", "attack", "0") : stats.bodyAttack;
            bodyDurability = stats.bodyDurability.equals("d") ? readStat("body", "durability", "100") : stats.bodyDurability;
        } else {
            bodyWeight = bodyAttack = bodyDurability = "d";
        }

        if (hasAxle) {
            axleFriction = stats.axleFriction.equals("d") ? readStat("axle", "friction", "0.5") : stats.axleFriction;
            axleModifier = stats.axleModifier.equals("d") ? readStat("axle", "modifier", "1") : stats.axleModifier;
        } else {
            axleFriction = axleModifier = "d";
        }

        if (hasCord) {
            cordFriction = stats.cordFriction.equals("d") ? readStat("cord", "friction", "0.5") : stats.cordFriction;
            cordLength = stats.cordLength.equals("d") ? readStat("cord", "length", "8") : stats.cordLength;
        } else {
            cordFriction = cordLength = "d";
        }

        loadTraitsForMaterial();
    }

    private String readStat(String statType, String field, String def) {
        try {
            IMaterialStats stats = currentMaterial.getStats(statType);
            if (stats == null) return def;
            Field f = stats.getClass().getDeclaredField(field);
            f.setAccessible(true);
            Object val = f.get(stats);
            return val instanceof Float ? String.valueOf((float) val) : String.valueOf(val);
        } catch (Exception e) {
            return def;
        }
    }

    private YoyoMaterialStats getStatsFromConfig(String materialId) {
        Map<String, YoyoMaterialStats> map = ConfigManager.get().yoyoMaterialOverrides;
        return map != null && map.containsKey(materialId) ? map.get(materialId) : new YoyoMaterialStats();
    }

    private void saveStatsToConfig() {
        YoyoMaterialStats stats = new YoyoMaterialStats();
        if (hasBody) {
            stats.bodyWeight = bodyWeight;
            stats.bodyAttack = bodyAttack;
            stats.bodyDurability = bodyDurability;
        }
        if (hasAxle) {
            stats.axleFriction = axleFriction;
            stats.axleModifier = axleModifier;
        }
        if (hasCord) {
            stats.cordFriction = cordFriction;
            stats.cordLength = cordLength;
        }
        ConfigManager.get().yoyoMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();
    }

    @Override
    protected void saveCurrentStats() {
        YoyoMaterialStats stats = ConfigManager.get().yoyoMaterialOverrides.getOrDefault(currentMaterialId, new YoyoMaterialStats());
        boolean hasAnyNonD = false;

        // ===== Body 部件 =====
        if (hasBody) {
            boolean hasBodyValues = !bodyWeight.equals("d") || !bodyAttack.equals("d") || !bodyDurability.equals("d");
            if (hasBodyValues) {
                stats.bodyWeight = bodyWeight;
                stats.bodyAttack = bodyAttack;
                stats.bodyDurability = bodyDurability;
                hasAnyNonD = true;
            } else {
                stats.bodyWeight = "d";
                stats.bodyAttack = "d";
                stats.bodyDurability = "d";
            }
        }

        // ===== Axle 部件 =====
        if (hasAxle) {
            boolean hasAxleValues = !axleFriction.equals("d") || !axleModifier.equals("d");
            if (hasAxleValues) {
                stats.axleFriction = axleFriction;
                stats.axleModifier = axleModifier;
                hasAnyNonD = true;
            } else {
                stats.axleFriction = "d";
                stats.axleModifier = "d";
            }
        }

        // ===== Cord 部件 =====
        if (hasCord) {
            boolean hasCordValues = !cordFriction.equals("d") || !cordLength.equals("d");
            if (hasCordValues) {
                stats.cordFriction = cordFriction;
                stats.cordLength = cordLength;
                hasAnyNonD = true;
            } else {
                stats.cordFriction = "d";
                stats.cordLength = "d";
            }
        }

        // ===== 写入或移除配置 =====
        if (hasAnyNonD) {
            ConfigManager.get().yoyoMaterialOverrides.put(currentMaterialId, stats);
        } else {
            ConfigManager.get().yoyoMaterialOverrides.remove(currentMaterialId);
        }
        ConfigManager.save();
    }

    // ===== 辅助方法 =====
    private boolean isAllD(YoyoMaterialStats stats) {
        return stats.bodyWeight.equals("d") && stats.bodyAttack.equals("d") && stats.bodyDurability.equals("d") &&
                stats.axleFriction.equals("d") && stats.axleModifier.equals("d") &&
                stats.cordFriction.equals("d") && stats.cordLength.equals("d");
    }

    @Override
    protected void loadTraitsForMaterial() {
        traitsByPart = new HashMap<>();
        for (String part : getSupportedParts()) {
            traitsByPart.put(part, new ArrayList<>());
        }

        Map<String, List<String>> savedTraits = ConfigManager.get().materialTraits.getOrDefault(currentMaterialId, new HashMap<>());
        for (Map.Entry<String, List<String>> entry : savedTraits.entrySet()) {
            String part = entry.getKey();
            if (traitsByPart.containsKey(part)) {
                traitsByPart.get(part).addAll(entry.getValue());
            }
        }

        if (currentMaterial != Material.UNKNOWN) {
            for (String part : traitsByPart.keySet()) {
                if (savedTraits.containsKey(part) && !savedTraits.get(part).isEmpty()) continue;
                if (currentMaterial.hasStats(part)) {
                    for (ITrait trait : currentMaterial.getAllTraitsForStats(part)) {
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

    @Override
    protected void saveTraitsForPart(String part) {
        Map<String, List<String>> allTraits = ConfigManager.get().materialTraits.computeIfAbsent(currentMaterialId, k -> new HashMap<>());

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
        if (hasBody) parts.add("body");
        if (hasAxle) parts.add("axle");
        if (hasCord) parts.add("cord");
        parts.add("admin");
        parts.add("modifier_edit");
        parts.add("trait_to_modifier");
        parts.add("modifier_to_trait");
        return parts;
    }

    @Override
    protected String getTabName(String part) {
        switch (part) {
            case "body": return I18n.format("shiba.yoyo.tab.body");
            case "axle": return I18n.format("shiba.yoyo.tab.axle");
            case "cord": return I18n.format("shiba.yoyo.tab.cord");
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
            case "body":
                if (hasBody) {
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.body.weight"), bodyWeight, val -> { bodyWeight = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.body.attack"), bodyAttack, val -> { bodyAttack = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.durability"), bodyDurability, val -> { bodyDurability = val; saveCurrentStats(); });
                }
                break;
            case "axle":
                if (hasAxle) {
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.axle.friction"), axleFriction, val -> { axleFriction = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.axle.modifier"), axleModifier, val -> { axleModifier = val; saveCurrentStats(); });
                }
                break;
            case "cord":
                if (hasCord) {
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.cord.friction"), cordFriction, val -> { cordFriction = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.yoyo.cord.length"), cordLength, val -> { cordLength = val; saveCurrentStats(); });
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
            removeAllYoyoParts();
            refreshPage();
        }));
        y += 20;

        String[] parts = {"body", "axle", "cord"};
        int px = 15;
        for (String p : parts) {
            final String partName = p;
            boolean alreadyHas = false;
            switch (partName) {
                case "body": alreadyHas = hasBody; break;
                case "axle": alreadyHas = hasAxle; break;
                case "cord": alreadyHas = hasCord; break;
            }

            if (!alreadyHas) {
                list.add(new PartButton(px, y, 45, 14, getTabName(partName), () -> {
                    try {
                        if (!currentMaterial.hasStats(partName)) {
                            addYoyoPartStats(currentMaterial, partName);
                        }
                    } catch (Exception e) {
                        Shiba.logger.error("Failed to add yoyo part stats", e);
                    }
                    switch (partName) {
                        case "body": hasBody = true; bodyWeight = "1"; bodyAttack = "0"; bodyDurability = "100"; break;
                        case "axle": hasAxle = true; axleFriction = "0.5"; axleModifier = "1"; break;
                        case "cord": hasCord = true; cordFriction = "0.5"; cordLength = "8"; break;
                    }
                    saveCurrentStats();
                    refreshPage();
                    showMessage("Added " + getTabName(partName) + " part");
                }));
                px += 50;
            } else {
                list.add(new PartButton(px, y, 30, 14, getTabName(partName), () -> {
                    removeYoyoPart(partName);
                    refreshPage();
                }));
                list.add(new SimpleButton(px + 32, y, 14, 14, "X", () -> {
                    removeYoyoPart(partName);
                    refreshPage();
                }));
                px += 50;
            }

            if (px > GuiBook.PAGE_WIDTH - 30) {
                px = 15;
                y += 18;
            }
        }

        boolean allHave = hasBody && hasAxle && hasCord;
        if (allHave) {
            y += 20;
            list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.admin.all_parts_added")));
            y += 20;
        }

        return y + 10;
    }

    private void removeYoyoPart(String partName) {
        // ===== 获取当前配置，如果不存在则从 Material 读取所有值创建完整配置 =====
        YoyoMaterialStats s = ConfigManager.get().yoyoMaterialOverrides.get(currentMaterialId);
        if (s == null) {
            s = new YoyoMaterialStats();
            if (currentMaterial.hasStats("body")) {
                s.bodyWeight = readStat("body", "weight", "1");
                s.bodyAttack = readStat("body", "attack", "0");
                s.bodyDurability = readStat("body", "durability", "100");
            }
            if (currentMaterial.hasStats("axle")) {
                s.axleFriction = readStat("axle", "friction", "0.5");
                s.axleModifier = readStat("axle", "modifier", "1");
            }
            if (currentMaterial.hasStats("cord")) {
                s.cordFriction = readStat("cord", "friction", "0.5");
                s.cordLength = readStat("cord", "length", "8");
            }
        }

        switch (partName) {
            case "body":
                s.bodyWeight = "d";
                s.bodyAttack = "d";
                s.bodyDurability = "d";
                hasBody = false;
                bodyWeight = bodyAttack = bodyDurability = "d";
                break;
            case "axle":
                s.axleFriction = "d";
                s.axleModifier = "d";
                hasAxle = false;
                axleFriction = axleModifier = "d";
                break;
            case "cord":
                s.cordFriction = "d";
                s.cordLength = "d";
                hasCord = false;
                cordFriction = cordLength = "d";
                break;
            default:
                return;
        }

        ConfigManager.get().yoyoMaterialOverrides.put(currentMaterialId, s);
        ConfigManager.save();

        Map<String, List<String>> traitsMap = ConfigManager.get().materialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.remove(partName);
            ConfigManager.save();
        }

        showMessage("Removed " + getTabName(partName) + " part, restart to apply changes");
        refreshPage();
    }



    @Override
    protected void openMaterialSelector() {
        Minecraft.getMinecraft().displayGuiScreen(new MaterialSelectionGui(
                (GuiScreen) guiBook,
                materials,
                material -> {
                    materialIndex = materials.indexOf(material);
                    loadMaterial(material.getIdentifier());
                    refreshPage();
                },
                null
        ));
    }

    @Override
    protected void openMaterialCreator() {}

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

    @Override
    protected void refreshMaterialsList() {
        materials = new ArrayList<>();
        for (Material m : TinkerRegistry.getAllMaterials()) {
            if (m != Material.UNKNOWN && !m.getIdentifier().startsWith("_internal"))
                materials.add(m);
        }
    }

    @Override
    public void build(BookData book, ArrayList<BookElement> list, boolean rightSide) {
        if (!Loader.isModLoaded("yoyos")) {
            list.add(new ElementText(15, 50, 180, 10, "Yoyos mod not loaded"));
            return;
        }

        if (materials == null || materials.isEmpty()) {
            refreshMaterialsList();
        }
        if (materials.isEmpty()) {
            list.add(new ElementText(15, 50, 180, 10, "No materials"));
            return;
        }
        if (currentMaterial == null || currentMaterial == Material.UNKNOWN) {
            loadMaterial(materials.get(0).getIdentifier());
        }

        String displayName = getMaterialDisplayName(currentMaterial);
        addTitle(list, I18n.format("shiba.yoyo.editor_title") + " - " + displayName);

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
        list.add(new SimpleButton(160, y, 20, 14, "\u25BD", this::openMaterialSelector));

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
    private void addYoyoPartStats(Material material, String part) {
        if (material == Material.UNKNOWN || !Loader.isModLoaded("yoyos")) return;
        try {
            Class<?> bodyClass = Class.forName("com.jozufozu.yoyos.tinkers.BodyMaterialStats");
            Class<?> axleClass = Class.forName("com.jozufozu.yoyos.tinkers.AxleMaterialStats");
            Class<?> cordClass = Class.forName("com.jozufozu.yoyos.tinkers.CordMaterialStats");

            switch (part) {
                case "body":
                    if (!material.hasStats("body")) {
                        Constructor<?> ctor = bodyClass.getConstructor(float.class, float.class, int.class);
                        Object stats = ctor.newInstance(0f, 1f, 100);
                        material.addStats((IMaterialStats) stats);
                    }
                    break;
                case "axle":
                    if (!material.hasStats("axle")) {
                        Constructor<?> ctor = axleClass.getConstructor(float.class, float.class);
                        Object stats = ctor.newInstance(0.5f, 1f);
                        material.addStats((IMaterialStats) stats);
                    }
                    break;
                case "cord":
                    if (!material.hasStats("cord")) {
                        Constructor<?> ctor = cordClass.getConstructor(float.class, float.class);
                        Object stats = ctor.newInstance(0.5f, 8f);
                        material.addStats((IMaterialStats) stats);
                    }
                    break;
            }
        } catch (Exception e) {
            Shiba.logger.error("Failed to add yoyo part stats for " + part, e);
        }
    }
    private void removeAllYoyoParts() {
        if (currentMaterial == Material.UNKNOWN) return;

        YoyoMaterialStats stats = ConfigManager.get().yoyoMaterialOverrides.get(currentMaterialId);
        if (stats == null) {
            stats = new YoyoMaterialStats();
            if (currentMaterial.hasStats("body")) {
                stats.bodyWeight = readStat("body", "weight", "1");
                stats.bodyAttack = readStat("body", "attack", "0");
                stats.bodyDurability = readStat("body", "durability", "100");
            }
            if (currentMaterial.hasStats("axle")) {
                stats.axleFriction = readStat("axle", "friction", "0.5");
                stats.axleModifier = readStat("axle", "modifier", "1");
            }
            if (currentMaterial.hasStats("cord")) {
                stats.cordFriction = readStat("cord", "friction", "0.5");
                stats.cordLength = readStat("cord", "length", "8");
            }
        }

        stats.bodyWeight = "d";
        stats.bodyAttack = "d";
        stats.bodyDurability = "d";
        stats.axleFriction = "d";
        stats.axleModifier = "d";
        stats.cordFriction = "d";
        stats.cordLength = "d";

        hasBody = hasAxle = hasCord = false;
        bodyWeight = bodyAttack = bodyDurability = "d";
        axleFriction = axleModifier = "d";
        cordFriction = cordLength = "d";

        ConfigManager.get().yoyoMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();

        Map<String, List<String>> traitsMap = ConfigManager.get().materialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.clear();
            ConfigManager.save();
        }

        showMessage("All yoyo parts removed, restart to apply changes");
        refreshPage();
    }
}
