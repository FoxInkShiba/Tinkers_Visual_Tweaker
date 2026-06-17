package com.foxink.shiba.editor;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.book.TraitSelectionGui;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ToolMaterialStats;
import com.foxink.shiba.gui.MaterialCreatorGui;
import com.foxink.shiba.gui.MaterialSelectionGui;
import com.foxink.shiba.materials.CustomMaterial;
import com.foxink.shiba.tweaks.MaterialReloader;
import com.foxink.shiba.util.NumberUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.gui.book.GuiBook;
import slimeknights.mantle.client.gui.book.element.*;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.*;
import slimeknights.tconstruct.library.traits.ITrait;
import net.minecraftforge.common.config.Configuration;
import java.io.File;
import java.util.*;
import com.foxink.shiba.config.MaterialDefinition;

public class ToolMaterialEditorPage extends BaseEditorPage {

    // 工具部件标志
    private boolean hasHead, hasHandle, hasExtra, hasBow, hasShaft, hasBowstring, hasFletching;

    // 部件数值
    private String headDur, headSpeed, headAttack, headLevel;
    private String handleMod, handleDur;
    private String extraDur;
    private String bowDrawSpeed, bowRange, bowBonusDamage;
    private String shaftModifier, shaftBonusAmmo;
    private String bowstringModifier;
    private String fletchingAccuracy, fletchingModifier;

    public ToolMaterialEditorPage() {
        super();
    }

    @Override
    protected void loadMaterial(String materialId) {
        this.currentMaterialId = materialId;
        this.currentMaterial = TinkerRegistry.getMaterial(materialId);
        if (currentMaterial == Material.UNKNOWN) return;

        hasHead = currentMaterial.hasStats(MaterialTypes.HEAD);
        hasHandle = currentMaterial.hasStats(MaterialTypes.HANDLE);
        hasExtra = currentMaterial.hasStats(MaterialTypes.EXTRA);
        hasBow = currentMaterial.hasStats(MaterialTypes.BOW);
        hasShaft = currentMaterial.hasStats(MaterialTypes.SHAFT);
        hasBowstring = currentMaterial.hasStats(MaterialTypes.BOWSTRING);
        hasFletching = currentMaterial.hasStats(MaterialTypes.FLETCHING);

        ToolMaterialStats stats = getStatsFromConfig(materialId);

        // 配置优先：管理员添加的部件重启后 hasStats() 返回 false，但配置里有值
        if (!hasHead && !stats.headDurability.equals("d")) hasHead = true;
        if (!hasHandle && !stats.handleModifier.equals("d")) hasHandle = true;
        if (!hasExtra && !stats.extraDurability.equals("d")) hasExtra = true;
        if (!hasBow && !stats.bowDrawSpeed.equals("d")) hasBow = true;
        if (!hasShaft && !stats.shaftModifier.equals("d")) hasShaft = true;
        if (!hasBowstring && !stats.bowstringModifier.equals("d")) hasBowstring = true;
        if (!hasFletching && !stats.fletchingAccuracy.equals("d")) hasFletching = true;

        if (hasHead) {
            HeadMaterialStats head = currentMaterial.getStats(MaterialTypes.HEAD);
            headDur = stats.headDurability.equals("d") ? String.valueOf(head.durability) : stats.headDurability;
            headSpeed = stats.headMiningSpeed.equals("d") ? String.valueOf(head.miningspeed) : stats.headMiningSpeed;
            headAttack = stats.headAttack.equals("d") ? String.valueOf(head.attack) : stats.headAttack;
            headLevel = stats.headHarvestLevel.equals("d") ? String.valueOf(head.harvestLevel) : stats.headHarvestLevel;
        } else {
            headDur = headSpeed = headAttack = headLevel = "d";
        }

        if (hasHandle) {
            HandleMaterialStats handle = currentMaterial.getStats(MaterialTypes.HANDLE);
            handleMod = stats.handleModifier.equals("d") ? String.valueOf(handle.modifier) : stats.handleModifier;
            handleDur = stats.handleDurability.equals("d") ? String.valueOf(handle.durability) : stats.handleDurability;
        } else {
            handleMod = handleDur = "d";
        }

        if (hasExtra) {
            ExtraMaterialStats extra = currentMaterial.getStats(MaterialTypes.EXTRA);
            extraDur = stats.extraDurability.equals("d") ? String.valueOf(extra.extraDurability) : stats.extraDurability;
        } else {
            extraDur = "d";
        }

        if (hasBow) {
            BowMaterialStats bow = currentMaterial.getStats(MaterialTypes.BOW);
            String rawDrawSpeed = stats.bowDrawSpeed.equals("d") ? String.valueOf(bow.drawspeed) : stats.bowDrawSpeed;
            if (!rawDrawSpeed.equals("d")) {
                try {
                    double storage = Double.parseDouble(rawDrawSpeed);
                    double seconds = 1.0 / storage;
                    bowDrawSpeed = String.valueOf(seconds);
                } catch (NumberFormatException e) {
                    bowDrawSpeed = rawDrawSpeed;
                }
            } else {
                bowDrawSpeed = rawDrawSpeed;
            }
            bowRange = stats.bowRange.equals("d") ? String.valueOf(bow.range) : stats.bowRange;
            bowBonusDamage = stats.bowBonusDamage.equals("d") ? String.valueOf(bow.bonusDamage) : stats.bowBonusDamage;
        }

        if (hasShaft) {
            ArrowShaftMaterialStats shaft = currentMaterial.getStats(MaterialTypes.SHAFT);
            shaftModifier = stats.shaftModifier.equals("d") ? String.valueOf(shaft.modifier) : stats.shaftModifier;
            shaftBonusAmmo = stats.shaftBonusAmmo.equals("d") ? String.valueOf(shaft.bonusAmmo) : stats.shaftBonusAmmo;
        } else {
            shaftModifier = shaftBonusAmmo = "d";
        }

        if (hasBowstring) {
            BowStringMaterialStats bowstring = currentMaterial.getStats(MaterialTypes.BOWSTRING);
            bowstringModifier = stats.bowstringModifier.equals("d") ? String.valueOf(bowstring.modifier) : stats.bowstringModifier;
        } else {
            bowstringModifier = "d";
        }

        if (hasFletching) {
            FletchingMaterialStats fletching = currentMaterial.getStats(MaterialTypes.FLETCHING);
            fletchingAccuracy = stats.fletchingAccuracy.equals("d") ? String.valueOf(fletching.accuracy) : stats.fletchingAccuracy;
            fletchingModifier = stats.fletchingModifier.equals("d") ? String.valueOf(fletching.modifier) : stats.fletchingModifier;
        } else {
            fletchingAccuracy = fletchingModifier = "d";
        }

        loadTraitsForMaterial();
    }

    private ToolMaterialStats getStatsFromConfig(String materialId) {
        return ConfigManager.get().toolMaterialOverrides.getOrDefault(materialId, new ToolMaterialStats());
    }

    private void saveStatsToConfig() {
        ToolMaterialStats stats = new ToolMaterialStats();
        if (hasHead) {
            stats.headDurability = headDur;
            stats.headMiningSpeed = headSpeed;
            stats.headAttack = headAttack;
            stats.headHarvestLevel = headLevel;
        }
        if (hasHandle) {
            stats.handleModifier = handleMod;
            stats.handleDurability = handleDur;
        }
        if (hasExtra) {
            stats.extraDurability = extraDur;
        }
        if (hasBow) {
            // 存储时需要将秒数转换回存储值
            if (!bowDrawSpeed.equals("d")) {
                try {
                    double seconds = Double.parseDouble(bowDrawSpeed);
                    if (seconds > 0) {
                        double storage = 1.0 / seconds;
                        stats.bowDrawSpeed = String.valueOf(storage);
                    } else {
                        stats.bowDrawSpeed = bowDrawSpeed;
                    }
                } catch (NumberFormatException e) {
                    stats.bowDrawSpeed = bowDrawSpeed;
                }
            } else {
                stats.bowDrawSpeed = bowDrawSpeed;
            }
            stats.bowRange = bowRange;
            stats.bowBonusDamage = bowBonusDamage;
        }
        if (hasShaft) {
            stats.shaftModifier = shaftModifier;
            stats.shaftBonusAmmo = shaftBonusAmmo;
        }
        if (hasBowstring) {
            stats.bowstringModifier = bowstringModifier;
        }
        if (hasFletching) {
            stats.fletchingAccuracy = fletchingAccuracy;
            stats.fletchingModifier = fletchingModifier;
        }
        ConfigManager.get().toolMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();
    }

    @Override
    protected void saveCurrentStats() {
        ToolMaterialStats stats = ConfigManager.get().toolMaterialOverrides.getOrDefault(currentMaterialId, new ToolMaterialStats());
        boolean hasAnyNonD = false;

        // ===== Head 部件 =====
        if (hasHead) {
            boolean hasHeadValues = !headDur.equals("d") || !headSpeed.equals("d") ||
                    !headAttack.equals("d") || !headLevel.equals("d");
            if (hasHeadValues) {
                stats.headDurability = headDur;
                stats.headMiningSpeed = headSpeed;
                stats.headAttack = headAttack;
                stats.headHarvestLevel = headLevel;
                hasAnyNonD = true;
            } else {
                stats.headDurability = "d";
                stats.headMiningSpeed = "d";
                stats.headAttack = "d";
                stats.headHarvestLevel = "d";
            }
        }

        // ===== Handle 部件 =====
        if (hasHandle) {
            boolean hasHandleValues = !handleMod.equals("d") || !handleDur.equals("d");
            if (hasHandleValues) {
                stats.handleModifier = handleMod;
                stats.handleDurability = handleDur;
                hasAnyNonD = true;
            } else {
                stats.handleModifier = "d";
                stats.handleDurability = "d";
            }
        }

        // ===== Extra 部件 =====
        if (hasExtra) {
            if (!extraDur.equals("d")) {
                stats.extraDurability = extraDur;
                hasAnyNonD = true;
            } else {
                stats.extraDurability = "d";
            }
        }

        // ===== Bow 部件 =====
        if (hasBow) {
            boolean hasBowValues = !bowDrawSpeed.equals("d") || !bowRange.equals("d") || !bowBonusDamage.equals("d");
            if (hasBowValues) {
                stats.bowDrawSpeed = bowDrawSpeed;
                stats.bowRange = bowRange;
                stats.bowBonusDamage = bowBonusDamage;
                hasAnyNonD = true;
            } else {
                stats.bowDrawSpeed = "d";
                stats.bowRange = "d";
                stats.bowBonusDamage = "d";
            }
        }

        // ===== Shaft 部件 =====
        if (hasShaft) {
            boolean hasShaftValues = !shaftModifier.equals("d") || !shaftBonusAmmo.equals("d");
            if (hasShaftValues) {
                stats.shaftModifier = shaftModifier;
                stats.shaftBonusAmmo = shaftBonusAmmo;
                hasAnyNonD = true;
            } else {
                stats.shaftModifier = "d";
                stats.shaftBonusAmmo = "d";
            }
        }

        // ===== Bowstring 部件 =====
        if (hasBowstring) {
            if (!bowstringModifier.equals("d")) {
                stats.bowstringModifier = bowstringModifier;
                hasAnyNonD = true;
            } else {
                stats.bowstringModifier = "d";
            }
        }

        // ===== Fletching 部件 =====
        if (hasFletching) {
            boolean hasFletchingValues = !fletchingAccuracy.equals("d") || !fletchingModifier.equals("d");
            if (hasFletchingValues) {
                stats.fletchingAccuracy = fletchingAccuracy;
                stats.fletchingModifier = fletchingModifier;
                hasAnyNonD = true;
            } else {
                stats.fletchingAccuracy = "d";
                stats.fletchingModifier = "d";
            }
        }

        // ===== 写入或移除配置 =====
        if (hasAnyNonD) {
            ConfigManager.get().toolMaterialOverrides.put(currentMaterialId, stats);
        } else {
            ConfigManager.get().toolMaterialOverrides.remove(currentMaterialId);
        }
        ConfigManager.save();
    }

    // ===== 辅助方法：检查 ToolMaterialStats 是否所有字段都是 "d" =====
    private boolean isAllD(ToolMaterialStats stats) {
        return stats.headDurability.equals("d") && stats.headMiningSpeed.equals("d") &&
                stats.headAttack.equals("d") && stats.headHarvestLevel.equals("d") &&
                stats.handleModifier.equals("d") && stats.handleDurability.equals("d") &&
                stats.extraDurability.equals("d") &&
                stats.bowDrawSpeed.equals("d") && stats.bowRange.equals("d") && stats.bowBonusDamage.equals("d") &&
                stats.shaftModifier.equals("d") && stats.shaftBonusAmmo.equals("d") &&
                stats.bowstringModifier.equals("d") &&
                stats.fletchingAccuracy.equals("d") && stats.fletchingModifier.equals("d");
    }

    @Override
    protected void loadTraitsForMaterial() {
        traitsByPart = new HashMap<>();
        for (String part : getSupportedParts()) {
            traitsByPart.put(part, new ArrayList<>());
        }

        // 从配置文件加载已保存的特质（不过滤，全部显示）
        Map<String, List<String>> savedTraits = ConfigManager.get().materialTraits.getOrDefault(currentMaterialId, new HashMap<>());
        for (Map.Entry<String, List<String>> entry : savedTraits.entrySet()) {
            String part = entry.getKey();
            if (traitsByPart.containsKey(part)) {
                traitsByPart.get(part).addAll(entry.getValue());
            }
        }

        // 对于没有用户配置的部位，从材料加载该部位应有的默认词条
        if (currentMaterial != Material.UNKNOWN) {
            for (String part : traitsByPart.keySet()) {
                // 如果已经有用户配置，跳过
                if (savedTraits.containsKey(part) && !savedTraits.get(part).isEmpty()) {
                    continue;
                }

                // 获取该部件对应的统计类型
                String statType = getStatTypeForPart(part);
                if (statType != null) {
                    // 只加载该部件类型对应的词条（不是材料的所有词条）
                    for (ITrait trait : currentMaterial.getAllTraitsForStats(statType)) {
                        String tid = trait.getIdentifier();
                        if (!traitsByPart.get(part).contains(tid)) {
                            traitsByPart.get(part).add(tid);
                        }
                    }
                }
            }
        }

        // 去重
        for (List<String> list : traitsByPart.values()) {
            Set<String> set = new LinkedHashSet<>(list);
            list.clear();
            list.addAll(set);
        }
    }

    // 辅助方法：部件名 -> 统计类型
    private String getStatTypeForPart(String part) {
        switch (part) {
            case "head": return MaterialTypes.HEAD;
            case "handle": return MaterialTypes.HANDLE;
            case "extra": return MaterialTypes.EXTRA;
            case "bow": return MaterialTypes.BOW;
            case "shaft": return MaterialTypes.SHAFT;
            case "bowstring": return MaterialTypes.BOWSTRING;
            case "fletching": return MaterialTypes.FLETCHING;
            default: return null;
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
        if (hasHead) parts.add("head");
        if (hasHandle) parts.add("handle");
        if (hasExtra) parts.add("extra");
        if (hasBow) parts.add("bow");
        if (hasShaft) parts.add("shaft");
        if (hasBowstring) parts.add("bowstring");
        if (hasFletching) parts.add("fletching");
        parts.add("admin");
        parts.add("modifier_edit");
        parts.add("trait_to_modifier");
        parts.add("modifier_to_trait");
        return parts;
    }

    @Override
    protected String getTabName(String part) {
        switch (part) {
            case "head": return I18n.format("shiba.tab.head");
            case "handle": return I18n.format("shiba.tab.handle");
            case "extra": return I18n.format("shiba.tab.extra");
            case "bow": return I18n.format("shiba.tab.bow");
            case "shaft": return I18n.format("shiba.tab.shaft");
            case "bowstring": return I18n.format("shiba.tab.bowstring");
            case "fletching": return I18n.format("shiba.tab.fletching");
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
            case "head":
                if (hasHead) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.durability"), headDur, val -> { headDur = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.mining_speed"), headSpeed, val -> { headSpeed = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.attack"), headAttack, val -> { headAttack = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.harvest_level"), headLevel, val -> { headLevel = val; saveCurrentStats(); });
                }
                break;
            case "handle":
                if (hasHandle) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.modifier"), handleMod, val -> { handleMod = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.durability"), handleDur, val -> { handleDur = val; saveCurrentStats(); });
                }
                break;
            case "extra":
                if (hasExtra) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.extra_durability"), extraDur, val -> { extraDur = val; saveCurrentStats(); });
                }
                break;
            case "bow":
                if (hasBow) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.draw_speed"), bowDrawSpeed, val -> {
                        if (val.equals("d")) {
                            bowDrawSpeed = "d";
                        } else {
                            try {
                                double seconds = Double.parseDouble(val);
                                if (seconds <= 0) throw new NumberFormatException();
                                double storage = 1.0 / seconds;
                                bowDrawSpeed = String.valueOf(storage);
                            } catch (NumberFormatException e) {
                                // 保持原值
                            }
                        }
                        saveCurrentStats();
                    });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.range"), bowRange, val -> { bowRange = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.bonus_damage"), bowBonusDamage, val -> { bowBonusDamage = val; saveCurrentStats(); });
                }
                break;
            case "shaft":
                if (hasShaft) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.modifier"), shaftModifier, val -> { shaftModifier = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.bonus_ammo"), shaftBonusAmmo, val -> { shaftBonusAmmo = val; saveCurrentStats(); });
                }
                break;
            case "bowstring":
                if (hasBowstring) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.modifier"), bowstringModifier, val -> { bowstringModifier = val; saveCurrentStats(); });
                }
                break;
            case "fletching":
                if (hasFletching) {
                    y = buildStatRow(list, y, I18n.format("shiba.stat.accuracy"), fletchingAccuracy, val -> { fletchingAccuracy = val; saveCurrentStats(); });
                    y = buildStatRow(list, y, I18n.format("shiba.stat.modifier"), fletchingModifier, val -> { fletchingModifier = val; saveCurrentStats(); });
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
            removeAllPartsFromMaterial();
            refreshPage();
        }));
        y += 20;

        String[] parts = {"head", "handle", "extra", "bow", "shaft", "bowstring", "fletching"};
        int px = 15;
        for (String p : parts) {
            final String partName = p;
            boolean alreadyHas = false;
            switch (partName) {
                case "head": alreadyHas = hasHead; break;
                case "handle": alreadyHas = hasHandle; break;
                case "extra": alreadyHas = hasExtra; break;
                case "bow": alreadyHas = hasBow; break;
                case "shaft": alreadyHas = hasShaft; break;
                case "bowstring": alreadyHas = hasBowstring; break;
                case "fletching": alreadyHas = hasFletching; break;
            }

            if (!alreadyHas) {
                list.add(new PartButton(px, y, 45, 14, getTabName(partName), () -> {
                    addPartToMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                px += 50;
            } else {
                list.add(new PartButton(px, y, 30, 14, getTabName(partName), () -> {
                    removePartFromMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                list.add(new SimpleButton(px + 32, y, 14, 14, "X", () -> {
                    removePartFromMaterial(currentMaterial, partName);
                    refreshPage();
                }));
                px += 50;
            }

            if (px > GuiBook.PAGE_WIDTH - 30) {
                px = 15;
                y += 18;
            }
        }

        boolean allHave = hasHead && hasHandle && hasExtra && hasBow && hasShaft && hasBowstring && hasFletching;
        if (allHave) {
            y += 20;
            list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.admin.all_parts_added")));
            y += 20;
        }

        return y + 10;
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
                this::openMaterialCreator
        ));
    }

    @Override
    protected void openMaterialCreator() {
        Minecraft.getMinecraft().displayGuiScreen(new MaterialCreatorGui(
                (GuiScreen) guiBook,
                (id, name, color, itemId, value, temperature, craftable, castable, meltable) -> {
                    registerNewMaterial(id, name, color, itemId, value, temperature, craftable, castable, meltable);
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

    // ========== 材料部件操作 ==========

    private void addPartToMaterial(Material material, String part) {
        if (material == Material.UNKNOWN) return;
        Shiba.logger.info("Adding part {} to material {}", part, material.getIdentifier());

        try {
            switch (part) {
                case "head":
                    if (!material.hasStats(MaterialTypes.HEAD)) {
                        material.addStats(new HeadMaterialStats(500, 6.0f, 2.0f, 2));
                        hasHead = true;
                        headDur = "500";
                        headSpeed = "6.0";
                        headAttack = "2.0";
                        headLevel = "2";
                    }
                    break;
                case "handle":
                    if (!material.hasStats(MaterialTypes.HANDLE)) {
                        material.addStats(new HandleMaterialStats(1.0f, 200));
                        hasHandle = true;
                        handleMod = "1.0";
                        handleDur = "200";
                    }
                    break;
                case "extra":
                    if (!material.hasStats(MaterialTypes.EXTRA)) {
                        material.addStats(new ExtraMaterialStats(200));
                        hasExtra = true;
                        extraDur = "200";
                    }
                    break;
                case "bow":
                    if (!material.hasStats(MaterialTypes.BOW)) {
                        material.addStats(new BowMaterialStats(1.0f, 1.0f, 0.0f));
                        hasBow = true;
                        bowDrawSpeed = "1.0";
                        bowRange = "1.0";
                        bowBonusDamage = "0.0";
                    }
                    break;
                case "shaft":
                    if (!material.hasStats(MaterialTypes.SHAFT)) {
                        material.addStats(new ArrowShaftMaterialStats(1.0f, 0));
                        hasShaft = true;
                        shaftModifier = "1.0";
                        shaftBonusAmmo = "0";
                    }
                    break;
                case "bowstring":
                    if (!material.hasStats(MaterialTypes.BOWSTRING)) {
                        material.addStats(new BowStringMaterialStats(1.0f));
                        hasBowstring = true;
                        bowstringModifier = "1.0";
                    }
                    break;
                case "fletching":
                    if (!material.hasStats(MaterialTypes.FLETCHING)) {
                        material.addStats(new FletchingMaterialStats(1.0f, 1.0f));
                        hasFletching = true;
                        fletchingAccuracy = "1.0";
                        fletchingModifier = "1.0";
                    }
                    break;
            }
            saveCurrentStats();
            refreshPage();
            showMessage("Successfully added " + getTabName(part) + " part to " + getMaterialDisplayName(material));
        } catch (Exception e) {
            Shiba.logger.error("Failed to add part", e);
            showMessage("Failed to add part: " + e.getMessage());
        }
    }

    private void removePartFromMaterial(Material material, String part) {
        if (material == Material.UNKNOWN) return;

        // ===== 获取当前配置，如果不存在则从 Material 读取所有值创建完整配置 =====
        ToolMaterialStats stats = ConfigManager.get().toolMaterialOverrides.get(currentMaterialId);
        if (stats == null) {
            stats = new ToolMaterialStats();
            // 从 Material 读取所有部件的当前值
            if (material.hasStats(MaterialTypes.HEAD)) {
                HeadMaterialStats head = material.getStats(MaterialTypes.HEAD);
                stats.headDurability = String.valueOf(head.durability);
                stats.headMiningSpeed = String.valueOf(head.miningspeed);
                stats.headAttack = String.valueOf(head.attack);
                stats.headHarvestLevel = String.valueOf(head.harvestLevel);
            }
            if (material.hasStats(MaterialTypes.HANDLE)) {
                HandleMaterialStats handle = material.getStats(MaterialTypes.HANDLE);
                stats.handleModifier = String.valueOf(handle.modifier);
                stats.handleDurability = String.valueOf(handle.durability);
            }
            if (material.hasStats(MaterialTypes.EXTRA)) {
                ExtraMaterialStats extra = material.getStats(MaterialTypes.EXTRA);
                stats.extraDurability = String.valueOf(extra.extraDurability);
            }
            if (material.hasStats(MaterialTypes.BOW)) {
                BowMaterialStats bow = material.getStats(MaterialTypes.BOW);
                stats.bowDrawSpeed = String.valueOf(bow.drawspeed);
                stats.bowRange = String.valueOf(bow.range);
                stats.bowBonusDamage = String.valueOf(bow.bonusDamage);
            }
            if (material.hasStats(MaterialTypes.SHAFT)) {
                ArrowShaftMaterialStats shaft = material.getStats(MaterialTypes.SHAFT);
                stats.shaftModifier = String.valueOf(shaft.modifier);
                stats.shaftBonusAmmo = String.valueOf(shaft.bonusAmmo);
            }
            if (material.hasStats(MaterialTypes.BOWSTRING)) {
                BowStringMaterialStats bowstring = material.getStats(MaterialTypes.BOWSTRING);
                stats.bowstringModifier = String.valueOf(bowstring.modifier);
            }
            if (material.hasStats(MaterialTypes.FLETCHING)) {
                FletchingMaterialStats fletching = material.getStats(MaterialTypes.FLETCHING);
                stats.fletchingAccuracy = String.valueOf(fletching.accuracy);
                stats.fletchingModifier = String.valueOf(fletching.modifier);
            }
        }

        // ===== 只修改被删除的部件为 "d" =====
        switch (part) {
            case "head":
                stats.headDurability = "d";
                stats.headMiningSpeed = "d";
                stats.headAttack = "d";
                stats.headHarvestLevel = "d";
                hasHead = false;
                headDur = headSpeed = headAttack = headLevel = "d";
                break;
            case "handle":
                stats.handleModifier = "d";
                stats.handleDurability = "d";
                hasHandle = false;
                handleMod = handleDur = "d";
                break;
            case "extra":
                stats.extraDurability = "d";
                hasExtra = false;
                extraDur = "d";
                break;
            case "bow":
                stats.bowDrawSpeed = "d";
                stats.bowRange = "d";
                stats.bowBonusDamage = "d";
                hasBow = false;
                bowDrawSpeed = bowRange = bowBonusDamage = "d";
                break;
            case "shaft":
                stats.shaftModifier = "d";
                stats.shaftBonusAmmo = "d";
                hasShaft = false;
                shaftModifier = shaftBonusAmmo = "d";
                break;
            case "bowstring":
                stats.bowstringModifier = "d";
                hasBowstring = false;
                bowstringModifier = "d";
                break;
            case "fletching":
                stats.fletchingAccuracy = "d";
                stats.fletchingModifier = "d";
                hasFletching = false;
                fletchingAccuracy = fletchingModifier = "d";
                break;
            default:
                return;
        }

        // ===== 保存配置 =====
        ConfigManager.get().toolMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();

        // 清理 traits
        Map<String, List<String>> traitsMap = ConfigManager.get().materialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.remove(part);
            ConfigManager.save();
        }

        showMessage("Removed " + getTabName(part) + " part, restart to apply changes");
        refreshPage();
    }

    // ========== 新建材料 ==========

    private void registerNewMaterial(String id, String name, String color, String itemId, int value, int temperature,
                                     boolean craftable, boolean castable, boolean meltable) {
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
            CustomMaterial newMaterial = new CustomMaterial(id, colorInt);
            newMaterial.setCustomName(name);
            newMaterial.setCraftable(craftable);
            newMaterial.setCastable(castable);
            TinkerRegistry.addMaterial(newMaterial);

            newMaterial.addStats(new HeadMaterialStats(500, 6.0f, 2.0f, 2));
            newMaterial.addStats(new HandleMaterialStats(1.0f, 200));
            newMaterial.addStats(new ExtraMaterialStats(200));

            // 保存自定义名称到配置
            ConfigManager.get().customMaterialNames.put(id, name);

            // 保存材料定义（可加工、可熔炼、温度等）
            MaterialDefinition def = new MaterialDefinition();
            def.craftable = craftable;
            def.castable = castable;
            def.temperature = temperature;
            ConfigManager.get().materialDefinitions.put(id, def);

            ConfigManager.save();

            // 写入 tweakersconstruct.cfg 的 Material Additions
            writeMaterialToTweakersConfig(id, itemId, value);

            // 写入默认统计
            saveDefaultStatTweaks(id);

            refreshMaterialsList();
            materialIndex = materials.size() - 1;
            loadMaterial(id);

            showMessage("Material " + name + " registered successfully");
            showMessage("Hot reloading...");

            // 延迟热重载
            new Thread(() -> {
                try {
                    Thread.sleep(200);
                } catch (InterruptedException e) {
                }
                Minecraft.getMinecraft().addScheduledTask(() -> {
                    ConfigManager.load();
                    MaterialReloader.reloadAllMaterials();
                    refreshMaterialsList();
                    for (int i = 0; i < materials.size(); i++) {
                        if (materials.get(i).getIdentifier().equals(id)) {
                            materialIndex = i;
                            break;
                        }
                    }
                    loadMaterial(id);
                    refreshPage();
                    showMessage("Material " + name + " is now active!");
                });
            }).start();

        } catch (Exception e) {
            Shiba.logger.error("Failed to register material", e);
            showMessage("Registration failed: " + e.getMessage());
        }
    }

    private void writeMaterialToTweakersConfig(String materialId, String itemId, int value) {
        if (itemId == null || itemId.isEmpty()) {
            Shiba.logger.warn("Item ID is empty, skipping Material Additions write");
            return;
        }

        File configFile = new File("config/tweakersconstruct.cfg");
        if (!configFile.exists()) {
            Shiba.logger.warn("tweakersconstruct.cfg not found");
            return;
        }

        Configuration config = new Configuration(configFile);
        config.load();

        String category = "miscelleaneous";
        String key = "Material Additions";
        String newEntry = materialId + ":1:" + value + ":" + itemId + ":0";

        String[] current = config.get(category, key, new String[0]).getStringList();
        for (String entry : current) {
            if (entry.equals(newEntry)) {
                config.save();
                return;
            }
        }

        String[] newList = Arrays.copyOf(current, current.length + 1);
        newList[current.length] = newEntry;
        config.get(category, key, new String[0]).set(newList);
        config.save();
        Shiba.logger.info("Written to Material Additions: " + newEntry);
    }

    private void saveDefaultStatTweaks(String materialId) {
        File configFile = new File("config/tweakersconstruct.cfg");
        if (!configFile.exists()) return;

        Configuration config = new Configuration(configFile);
        config.load();

        String category = "stat tweaks";
        String key = "Stat Tweaks";

        String[] current = config.get(category, key, new String[0]).getStringList();
        for (String entry : current) {
            if (entry.startsWith(materialId + ":")) {
                config.save();
                return;
            }
        }

        String newEntry = materialId + ":500:6.0:2.0:2:1.0:200:200:d:d:d:d:d:d:d:d";
        String[] newList = Arrays.copyOf(current, current.length + 1);
        newList[current.length] = newEntry;
        config.get(category, key, new String[0]).set(newList);
        config.save();
    }

    @Override
    public void build(BookData book, ArrayList<BookElement> list, boolean rightSide) {
        String displayName = getMaterialDisplayName(currentMaterial);
        addTitle(list, I18n.format("shiba.title.editor") + " - " + displayName);

        int y = 25;

        // 上一个按钮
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

        // 下一个按钮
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
    private void removeAllPartsFromMaterial() {
        if (currentMaterial == Material.UNKNOWN) return;

        // 如果配置不存在，从 Material 读取所有值创建完整配置
        ToolMaterialStats stats = ConfigManager.get().toolMaterialOverrides.get(currentMaterialId);
        if (stats == null) {
            stats = new ToolMaterialStats();
            if (currentMaterial.hasStats(MaterialTypes.HEAD)) {
                HeadMaterialStats head = currentMaterial.getStats(MaterialTypes.HEAD);
                stats.headDurability = String.valueOf(head.durability);
                stats.headMiningSpeed = String.valueOf(head.miningspeed);
                stats.headAttack = String.valueOf(head.attack);
                stats.headHarvestLevel = String.valueOf(head.harvestLevel);
            }
            if (currentMaterial.hasStats(MaterialTypes.HANDLE)) {
                HandleMaterialStats handle = currentMaterial.getStats(MaterialTypes.HANDLE);
                stats.handleModifier = String.valueOf(handle.modifier);
                stats.handleDurability = String.valueOf(handle.durability);
            }
            if (currentMaterial.hasStats(MaterialTypes.EXTRA)) {
                ExtraMaterialStats extra = currentMaterial.getStats(MaterialTypes.EXTRA);
                stats.extraDurability = String.valueOf(extra.extraDurability);
            }
            if (currentMaterial.hasStats(MaterialTypes.BOW)) {
                BowMaterialStats bow = currentMaterial.getStats(MaterialTypes.BOW);
                stats.bowDrawSpeed = String.valueOf(bow.drawspeed);
                stats.bowRange = String.valueOf(bow.range);
                stats.bowBonusDamage = String.valueOf(bow.bonusDamage);
            }
            if (currentMaterial.hasStats(MaterialTypes.SHAFT)) {
                ArrowShaftMaterialStats shaft = currentMaterial.getStats(MaterialTypes.SHAFT);
                stats.shaftModifier = String.valueOf(shaft.modifier);
                stats.shaftBonusAmmo = String.valueOf(shaft.bonusAmmo);
            }
            if (currentMaterial.hasStats(MaterialTypes.BOWSTRING)) {
                BowStringMaterialStats bowstring = currentMaterial.getStats(MaterialTypes.BOWSTRING);
                stats.bowstringModifier = String.valueOf(bowstring.modifier);
            }
            if (currentMaterial.hasStats(MaterialTypes.FLETCHING)) {
                FletchingMaterialStats fletching = currentMaterial.getStats(MaterialTypes.FLETCHING);
                stats.fletchingAccuracy = String.valueOf(fletching.accuracy);
                stats.fletchingModifier = String.valueOf(fletching.modifier);
            }
        }

        // 所有值设为 "d"
        stats.headDurability = "d";
        stats.headMiningSpeed = "d";
        stats.headAttack = "d";
        stats.headHarvestLevel = "d";
        stats.handleModifier = "d";
        stats.handleDurability = "d";
        stats.extraDurability = "d";
        stats.bowDrawSpeed = "d";
        stats.bowRange = "d";
        stats.bowBonusDamage = "d";
        stats.shaftModifier = "d";
        stats.shaftBonusAmmo = "d";
        stats.bowstringModifier = "d";
        stats.fletchingAccuracy = "d";
        stats.fletchingModifier = "d";

        hasHead = hasHandle = hasExtra = hasBow = hasShaft = hasBowstring = hasFletching = false;
        headDur = headSpeed = headAttack = headLevel = "d";
        handleMod = handleDur = "d";
        extraDur = "d";
        bowDrawSpeed = bowRange = bowBonusDamage = "d";
        shaftModifier = shaftBonusAmmo = "d";
        bowstringModifier = "d";
        fletchingAccuracy = fletchingModifier = "d";

        ConfigManager.get().toolMaterialOverrides.put(currentMaterialId, stats);
        ConfigManager.save();

        Map<String, List<String>> traitsMap = ConfigManager.get().materialTraits.get(currentMaterialId);
        if (traitsMap != null) {
            traitsMap.clear();
            ConfigManager.save();
        }

        showMessage("All parts removed, restart to apply changes");
        refreshPage();
    }
}