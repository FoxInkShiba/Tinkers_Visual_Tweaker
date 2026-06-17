package com.foxink.shiba.editor;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.book.TraitSelectionGui;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ModifierToTraitEntry;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.config.TraitToModifierEntry;
import com.foxink.shiba.gui.ModifierSelectionGui;
import com.foxink.shiba.modifier.TraitAsModifier;
import com.foxink.shiba.tweaks.RecipeParser;
import com.foxink.shiba.util.NumberUtils;
import com.foxink.shiba.util.TraitLanguageManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.Loader;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.content.PageContent;
import slimeknights.mantle.client.book.data.element.TextData;
import slimeknights.mantle.client.gui.book.GuiBook;
import slimeknights.mantle.client.gui.book.element.*;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.traits.ITrait;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public abstract class BaseEditorPage extends PageContent {

    protected static final int PAGE_WIDTH = GuiBook.PAGE_WIDTH;
    protected static final int PAGE_HEIGHT = GuiBook.PAGE_HEIGHT;

    protected GuiBook guiBook;
    protected int editorPage = -1;

    protected List<Material> materials;
    protected int materialIndex = 0;
    protected int selectedTab = 0;
    protected Material currentMaterial;
    protected String currentMaterialId;

    protected Map<String, List<String>> traitsByPart;
    protected Map<String, Boolean> sectionExpanded = new HashMap<>();
    protected boolean isArmor = false;

    // 修饰符编辑相关
    protected int selectedModifierIndex = 0;
    protected List<IModifier> allModifiers = new ArrayList<>();

    // 特质转修饰符临时变量
    protected String tempTraitToModifierTraitId = "";
    protected String tempTraitToModifierModifierId = "";
    protected String tempTraitToModifierName = "";
    protected String tempTraitToModifierDesc = "";
    protected String tempTraitToModifierMaxLevel = "1";
    protected String tempTraitToModifierRequiredModifiers = "1";
    protected String tempTraitToModifierRecipes = "";

    // 修饰符转特质临时变量
    protected String tempModifierToTraitModifierId = "";
    protected String tempModifierToTraitTraitId = "";
    protected String tempModifierToTraitName = "";
    protected String tempModifierToTraitDesc = "";
    protected String tempModifierToTraitLevel = "1";
    protected String tempModifierToTraitColor = "FFFFFF";

    public BaseEditorPage() {
        sectionExpanded.put("stats", true);
        sectionExpanded.put("traits", true);
        refreshMaterialsList();
        initAllModifiers();
        if (!materials.isEmpty()) {
            loadMaterial(materials.get(0).getIdentifier());
        }
    }

    protected void refreshMaterialsList() {
        materials = new ArrayList<>();
        for (Material m : TinkerRegistry.getAllMaterials()) {
            String id = m.getIdentifier();
            if (m != Material.UNKNOWN && !id.startsWith("_internal") && !id.equals("unknown")) {
                materials.add(m);
            }
        }
    }

    protected void initAllModifiers() {
        allModifiers.clear();
        for (IModifier m : TinkerRegistry.getAllModifiers()) {
            if (!m.isHidden()) {
                allModifiers.add(m);
            }
        }
    }

    protected abstract void loadMaterial(String materialId);

    protected abstract List<String> getSupportedParts();

    protected abstract String getTabName(String part);

    protected abstract void saveCurrentStats();

    protected abstract void saveTraitsForPart(String part);

    protected abstract int buildPartEditor(ArrayList<BookElement> list, int y, String part);

    protected abstract int buildAdminEditor(ArrayList<BookElement> list, int y);

    protected abstract void openMaterialSelector();

    protected abstract void openMaterialCreator();

    protected abstract void openTraitSelector(String part);

    protected abstract void loadTraitsForMaterial();

    protected String getMaterialDisplayName(Material material) {
        if (material == null || material == Material.UNKNOWN) {
            return currentMaterialId;
        }
        ShibaConfig config = ConfigManager.get();
        String customName = config.customMaterialNames.get(material.getIdentifier());
        if (customName != null && !customName.isEmpty()) {
            return customName;
        }
        return material.getLocalizedName();
    }

    @Override
    public void addTitle(ArrayList<BookElement> list, String title) {
        TextData tdTitle = new TextData(title);
        tdTitle.underlined = true;
        list.add(new ElementText(0, 0, PAGE_WIDTH, 9, new TextData[]{tdTitle}));
    }

    protected void refreshPage() {
        if (guiBook != null) {
            if (editorPage == -1) {
                editorPage = guiBook.getPage_();
            }
            guiBook._setPage(editorPage);
        }
    }

    public void setGuiBook(GuiBook book) {
        this.guiBook = book;
    }

    protected void showMessage(String message) {
        if (Minecraft.getMinecraft().player != null) {
            Minecraft.getMinecraft().player.sendMessage(new TextComponentString(message));
        }
        Shiba.logger.info(message);
    }

    // ========== 修饰符编辑器 ==========
    protected void buildModifierEditor(ArrayList<BookElement> list, int y) {
        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.modifier_edit.title")));
        y += 16;

        String selectedName = "";
        IModifier selected = null;
        if (selectedModifierIndex >= 0 && selectedModifierIndex < allModifiers.size()) {
            selected = allModifiers.get(selectedModifierIndex);
            selectedName = selected.getLocalizedName();
        }

        list.add(new SimpleButton(15, y, 80, 14, I18n.format("shiba.select_modifier"), () -> {
            openModifierSelector();
        }));

        String displayText = selectedName.isEmpty() ? "(unselected)" : selectedName;
        list.add(new ElementText(100, y + 3, 80, 10, displayText));
        y += 22;

        if (selected == null) {
            list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.modifier_edit.no_modifier_selected")));
            return;
        }

        String id = selected.getIdentifier();
        ShibaConfig config = ConfigManager.get();
        int currentMax = config.modifierLimits.getOrDefault(id, 1);

        list.add(new ElementText(15, y + 3, 50, 10, I18n.format("shiba.stat.max_level") + ":"));
        ClickableValue maxValue = new ClickableValue(70, y, 60, 16, String.valueOf(currentMax), newVal -> {
            int newMax = NumberUtils.parseIntCeil(newVal, 1);
            config.modifierLimits.put(id, newMax);
            ConfigManager.save();
            refreshPage();
        });
        list.add(maxValue);
        y += 22;

        List<String> recipes = config.modifierRecipes.getOrDefault(id, new ArrayList<>());
        StringBuilder sb = new StringBuilder();
        for (String r : recipes) {
            if (sb.length() > 0) sb.append(";");
            sb.append(r);
        }
        String recipesStr = sb.toString();

        list.add(new ElementText(15, y + 3, 50, 10, I18n.format("shiba.recipes") + ":"));
        ClickableValue recipesValue = new ClickableValue(70, y, 100, 16, recipesStr, newVal -> {
            List<String> newRecipes = new ArrayList<>();
            if (!newVal.trim().isEmpty()) {
                String[] parts = newVal.split(";");
                for (String p : parts) {
                    p = p.trim();
                    if (!p.isEmpty()) newRecipes.add(p);
                }
            }
            config.modifierRecipes.put(id, newRecipes);
            ConfigManager.save();
            refreshPage();
        });
        list.add(recipesValue);
        y += 22;

        list.add(new ElementText(15, y + 3, 180, 10, I18n.format("shiba.modifier_edit.note")));
    }

    protected void openModifierSelector() {
        if (guiBook == null) return;
        List<IModifier> mods = new ArrayList<>();
        for (IModifier m : TinkerRegistry.getAllModifiers()) {
            if (!m.isHidden()) mods.add(m);
        }
        Minecraft.getMinecraft().displayGuiScreen(new com.foxink.shiba.gui.ModifierSelectionGui(
                (GuiScreen) guiBook,
                mods,
                modifier -> {
                    for (int i = 0; i < allModifiers.size(); i++) {
                        if (allModifiers.get(i).getIdentifier().equals(modifier.getIdentifier())) {
                            selectedModifierIndex = i;
                            break;
                        }
                    }
                    refreshPage();
                }
        ));
    }

    // ========== 特质转修饰符编辑器 ==========
    // ========== 词条转强化编辑器 ==========
    protected void buildTraitToModifierEditor(ArrayList<BookElement> list, int y) {
        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.trait_to_modifier.title")));
        y += 16;

        list.add(new SimpleButton(15, y, 80, 14, I18n.format("shiba.select_trait"), () -> openTraitSelectorForRegister(traitId -> {
            tempTraitToModifierTraitId = traitId;
            ITrait trait = TinkerRegistry.getTrait(traitId);
            if (trait != null) {
                tempTraitToModifierName = trait.getLocalizedName();
                tempTraitToModifierDesc = trait.getLocalizedDesc();
            }
            refreshPage();
        })));
        list.add(new ElementText(100, y + 3, 80, 10, tempTraitToModifierTraitId.isEmpty() ? "(unselected)" : tempTraitToModifierTraitId));
        y += 20;

        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.modifier_id") + ":"));
        list.add(new ClickableValue(80, y, 100, 16, tempTraitToModifierModifierId, val -> { tempTraitToModifierModifierId = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.display_name") + ":"));
        list.add(new ClickableValue(80, y, 100, 16, tempTraitToModifierName, val -> { tempTraitToModifierName = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.description") + ":"));
        list.add(new ClickableValue(80, y, 100, 16, tempTraitToModifierDesc, val -> { tempTraitToModifierDesc = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.max_level") + ":"));
        list.add(new ClickableValue(80, y, 60, 16, tempTraitToModifierMaxLevel, val -> { tempTraitToModifierMaxLevel = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.req_modifiers") + ":"));
        list.add(new ClickableValue(80, y, 60, 16, tempTraitToModifierRequiredModifiers, val -> { tempTraitToModifierRequiredModifiers = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 60, 10, I18n.format("shiba.recipes") + ":"));
        list.add(new ClickableValue(80, y, 100, 16, tempTraitToModifierRecipes, val -> { tempTraitToModifierRecipes = val; refreshPage(); }));
        y += 22;

        list.add(new SimpleButton(15, y, 80, 16, I18n.format("shiba.button.register"), () -> {
            if (tempTraitToModifierTraitId.isEmpty() || tempTraitToModifierModifierId.isEmpty()) {
                showMessage("Trait ID and Modifier ID cannot be empty");
                return;
            }

            if (TinkerRegistry.getModifier(tempTraitToModifierModifierId) != null) {
                showMessage("Modifier already registered: " + tempTraitToModifierModifierId);
                return;
            }

            ShibaConfig config = ConfigManager.get();
            for (TraitToModifierEntry def : config.traitToModifier) {
                if (def.modifierId.equals(tempTraitToModifierModifierId)) {
                    showMessage("Modifier ID already exists in config");
                    return;
                }
            }

            TraitToModifierEntry newDef = new TraitToModifierEntry();
            newDef.traitId = tempTraitToModifierTraitId;
            newDef.modifierId = tempTraitToModifierModifierId;
            newDef.maxLevel = NumberUtils.parseIntCeil(tempTraitToModifierMaxLevel, 1);
            newDef.requiredModifiers = NumberUtils.parseIntCeil(tempTraitToModifierRequiredModifiers, 1);
            if (!tempTraitToModifierRecipes.isEmpty()) {
                String[] parts = tempTraitToModifierRecipes.split(";");
                for (String p : parts) {
                    p = p.trim();
                    if (!p.isEmpty()) newDef.recipes.add(p);
                }
            }
            config.traitToModifier.add(newDef);
            ConfigManager.save();
            saveTraitLanguageEntry(tempTraitToModifierTraitId, tempTraitToModifierName, tempTraitToModifierDesc);

            ITrait trait = TinkerRegistry.getTrait(tempTraitToModifierTraitId);
            if (trait == null) {
                showMessage("Trait not found: " + tempTraitToModifierTraitId);
                return;
            }
            TraitAsModifier modifier = new TraitAsModifier(tempTraitToModifierModifierId, trait, newDef.maxLevel, newDef.requiredModifiers);
            for (String recipeStr : newDef.recipes) {
                RecipeMatch match = RecipeParser.parse(recipeStr);
                if (match != null) modifier.addRecipeMatch(match);
            }

            if (Loader.isModLoaded("conarm")) {
                try {
                    Class<?> armoryRegistryClass = Class.forName("c4.conarm.lib.ArmoryRegistry");
                    java.lang.reflect.Method registerMethod = armoryRegistryClass.getMethod("registerModifier", IModifier.class);
                    registerMethod.invoke(null, modifier);
                } catch (Exception e) {
                    Shiba.logger.warn("Failed to register modifier to ArmoryRegistry", e);
                }
            }

            showMessage("Registration successful, restart or /tinkersreload to apply");
            tempTraitToModifierTraitId = "";
            tempTraitToModifierModifierId = "";
            tempTraitToModifierName = "";
            tempTraitToModifierDesc = "";
            tempTraitToModifierMaxLevel = "1";
            tempTraitToModifierRequiredModifiers = "1";
            tempTraitToModifierRecipes = "";
            refreshPage();
        }));
        y += 30;

        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.existing_entries")));
        y += 12;
        ShibaConfig config = ConfigManager.get();
        for (TraitToModifierEntry def : config.traitToModifier) {
            String text = def.traitId + " -> " + def.modifierId + " (Lv" + def.maxLevel + ")";
            list.add(new ElementText(15, y, 120, 10, text));
            list.add(new SimpleButton(140, y, 40, 12, I18n.format("shiba.button.delete"), () -> {
                config.traitToModifier.remove(def);
                ConfigManager.save();
                showMessage("Deleted, restart to apply");
                refreshPage();
            }));
            y += 14;
        }
    }
    // ========== 修饰符转特质编辑器 ==========
    // ========== 强化转词条编辑器 ==========
    protected void buildModifierToTraitEditor(ArrayList<BookElement> list, int y) {
        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.modifier_to_trait.title")));
        y += 16;

        list.add(new SimpleButton(15, y, 80, 14, I18n.format("shiba.select_modifier"), () -> {
            List<IModifier> mods = new ArrayList<>();
            for (IModifier m : TinkerRegistry.getAllModifiers()) if (!m.isHidden()) mods.add(m);
            Minecraft.getMinecraft().displayGuiScreen(new ModifierSelectionGui((GuiScreen) guiBook, mods, modifier -> {
                tempModifierToTraitModifierId = modifier.getIdentifier();
                tempModifierToTraitName = modifier.getLocalizedName();
                tempModifierToTraitDesc = modifier.getLocalizedDesc();
                refreshPage();
            }));
        }));
        list.add(new ElementText(100, y + 3, 80, 10, tempModifierToTraitModifierId.isEmpty() ? "(unselected)" : tempModifierToTraitModifierId));
        y += 20;

        list.add(new ElementText(15, y + 3, 50, 10, I18n.format("shiba.modifier_to_trait.trait_id") + ":"));
        list.add(new ClickableValue(70, y, 100, 16, tempModifierToTraitTraitId, val -> { tempModifierToTraitTraitId = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 50, 10, I18n.format("shiba.stat.level") + ":"));
        list.add(new ClickableValue(70, y, 60, 16, tempModifierToTraitLevel, val -> { tempModifierToTraitLevel = val; refreshPage(); }));
        y += 22;
        list.add(new ElementText(15, y + 3, 50, 10, I18n.format("shiba.modifier_to_trait.color") + ":"));
        list.add(new ClickableValue(70, y, 60, 16, tempModifierToTraitColor, val -> { tempModifierToTraitColor = val; refreshPage(); }));
        y += 22;

        list.add(new SimpleButton(15, y, 80, 16, I18n.format("shiba.button.register"), () -> {
            if (tempModifierToTraitModifierId.isEmpty() || tempModifierToTraitTraitId.isEmpty()) {
                showMessage("Modifier ID and Trait ID cannot be empty");
                return;
            }
            ShibaConfig config = ConfigManager.get();
            List<ModifierToTraitEntry> targetList = isArmor ? config.armorModifierToTrait : config.modifierToTrait;

            ModifierToTraitEntry newEntry = new ModifierToTraitEntry();
            newEntry.modifierId = tempModifierToTraitModifierId;
            newEntry.traitId = tempModifierToTraitTraitId;
            newEntry.level = NumberUtils.parseIntCeil(tempModifierToTraitLevel, 1);
            try {
                newEntry.color = Integer.parseInt(tempModifierToTraitColor, 16);
            } catch (NumberFormatException e) {
                newEntry.color = 0xFFFFFF;
            }

            for (int i = 0; i < targetList.size(); i++) {
                if (targetList.get(i).modifierId.equals(newEntry.modifierId)) {
                    targetList.set(i, newEntry);
                    ConfigManager.save();
                    showMessage("Updated, restart to apply");
                    refreshPage();
                    return;
                }
            }
            targetList.add(newEntry);
            ConfigManager.save();
            showMessage("Registration successful, restart to apply");
            refreshPage();
        }));

        y += 30;
        list.add(new ElementText(15, y, 180, 10, I18n.format("shiba.existing_entries")));
        y += 12;
        ShibaConfig config = ConfigManager.get();
        List<ModifierToTraitEntry> displayList = isArmor ? config.armorModifierToTrait : config.modifierToTrait;
        for (ModifierToTraitEntry def : displayList) {
            String colorStr = Integer.toHexString(def.color);
            String text = def.modifierId + " -> " + def.traitId + " (Lv" + def.level + ", #" + colorStr + ")";
            list.add(new ElementText(15, y, 130, 10, text));
            list.add(new SimpleButton(150, y, 40, 12, I18n.format("shiba.button.delete"), () -> {
                displayList.remove(def);
                ConfigManager.save();
                showMessage("Deleted, restart to apply");
                refreshPage();
            }));
            y += 14;
        }
    }

    // ========== 辅助方法 ==========
    protected void openTraitSelectorForRegister(Consumer<String> onSelect) {
        Minecraft.getMinecraft().displayGuiScreen(new TraitSelectionGui(
                Material.UNKNOWN,
                "all",
                onSelect
        ));
    }

    protected void saveTraitLanguageEntry(String traitId, String name, String desc) {
        TraitLanguageManager.saveEntry(traitId, name, desc);
    }

    protected int buildStatRow(ArrayList<BookElement> list, int y, String label, String value, Consumer<String> setter) {
        list.add(new ElementText(15, y + 3, 95, 10, label + ":"));
        list.add(new ClickableValue(110, y, 80, 16, value, setter));
        return y + 22;
    }

    // ========== 内部 UI 组件类 ==========

    protected class SimpleButton extends ElementButton {
        private String text;
        private Runnable action;

        public SimpleButton(int x, int y, int w, int h, String text, Runnable action) {
            super(0, x, y, w, h, (id, btn) -> { action.run(); return true; });
            this.text = text;
            this.action = action;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFF666666 : 0xFF444444);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF333333);
            fr.drawString(text, x + (width - fr.getStringWidth(text)) / 2, y + 4, 0xFFFFFF);
        }
    }

    protected class TabButton extends ElementButton {
        private String text;
        private boolean active;

        public TabButton(int x, int y, int w, int h, String text, boolean active, Runnable action) {
            super(0, x, y, w, h, (id, btn) -> { action.run(); return true; });
            this.text = text;
            this.active = active;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            int color = active ? 0xFF4488FF : 0xFF666666;
            drawRect(x, y, x + width, y + height, color);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, active ? 0xFF3366CC : 0xFF444444);
            fr.drawString(text, x + (width - fr.getStringWidth(text)) / 2, y + 4, 0xFFFFFF);
        }
    }

    protected class FoldableSection extends ElementButton {
        private String textKey;
        private boolean expanded;

        public FoldableSection(int x, int y, String textKey, boolean expanded, Runnable toggle) {
            super(0, x, y, PAGE_WIDTH - 30, 14, (id, btn) -> { toggle.run(); return true; });
            this.textKey = textKey;
            this.expanded = expanded;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFF444466 : 0xFF333355);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF222244);
            String arrow = expanded ? "▼ " : "▶ ";
            String text = arrow + I18n.format(textKey);
            fr.drawString(text, x + 5, y + 3, 0xFFFFFF);
        }
    }

    protected class ClickableValue extends SizedBookElement {
        private String value;
        private Consumer<String> setter;

        public ClickableValue(int x, int y, int w, int h, String value, Consumer<String> setter) {
            super(x, y, w, h);
            this.value = value;
            this.setter = setter;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFF666666 : 0xFF444444);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF333333);
            String display = value.equals("d") ? "(default)" : (value.isEmpty() ? "(empty)" : value);
            fr.drawString(display, x + (width - fr.getStringWidth(display)) / 2, y + 4, 0xFFFFFF);
        }

        @Override
        public void mouseClicked(int mx, int my, int button) {
            // 确保使用相对于组件的坐标
            if (button == 0 && mx >= x && mx <= x + width && my >= y && my <= y + height) {
                Minecraft.getMinecraft().displayGuiScreen(new ValueInputGui(value, newVal -> {
                    this.value = newVal;
                    setter.accept(newVal);
                }, guiBook));
            }
        }
    }

    protected class ValueInputGui extends GuiScreen {
        private GuiTextField textField;
        private String initial;
        private Consumer<String> callback;
        private GuiScreen parent;

        public ValueInputGui(String initial, Consumer<String> callback, GuiScreen parent) {
            this.initial = initial;
            this.callback = callback;
            this.parent = parent;
        }

        @Override
        public void initGui() {
            textField = new GuiTextField(0, fontRenderer, width / 2 - 75, height / 2 - 10, 150, 20);
            textField.setText(initial.equals("d") ? "" : initial);
            textField.setFocused(true);
            textField.setMaxStringLength(100); // 取消长度限制
        }

        @Override
        protected void keyTyped(char c, int code) throws IOException {
            if (code == 1) {
                mc.displayGuiScreen(parent);
            } else if (code == 28) {
                String input = textField.getText();
                callback.accept(input.isEmpty() ? "d" : input);
                mc.displayGuiScreen(parent);
            } else {
                textField.textboxKeyTyped(c, code);
            }
        }

        // ===== 新增：让输入框响应鼠标点击 =====
        @Override
        protected void mouseClicked(int mx, int my, int mb) throws IOException {
            textField.mouseClicked(mx, my, mb);
            super.mouseClicked(mx, my, mb);
        }

        @Override
        public void updateScreen() {
            textField.updateCursorCounter();
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawDefaultBackground();
            fontRenderer.drawString(I18n.format("shiba.input.enter_value"), width / 2 - 75, height / 2 - 30, 0xAAAAAA);
            textField.drawTextBox();
            super.drawScreen(mx, my, pt);
        }
    }

    protected class TraitButton extends SizedBookElement {
        private String traitId;
        private Runnable onRemove;

        public TraitButton(int x, int y, String traitId, Runnable onRemove) {
            super(x, y, 80, 16);
            this.traitId = traitId;
            this.onRemove = onRemove;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFFAA4444 : 0xFF662222);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF883333);

            String displayName = getTraitDisplayName(traitId);
            fr.drawString(displayName, x + 4, y + 4, 0xFFFFFF);
            fr.drawString("X", x + width - 12, y + 4, 0xFF8888);
        }

        private String getTraitDisplayName(String tid) {
            if (tid == null || tid.isEmpty()) return "?";
            if (tid.equals("shiba_empty")) return I18n.format("shiba.trait.empty");

            // 方法1：通过 ITrait 获取
            ITrait trait = TinkerRegistry.getTrait(tid);
            if (trait != null) {
                String name = trait.getLocalizedName();
                if (name != null && !name.isEmpty() && !name.equals(tid)) {
                    return name;
                }
            }

            // 方法2：通过 IModifier 获取（匠魂中很多词条实际上是 Modifier）
            IModifier modifier = TinkerRegistry.getModifier(tid);
            if (modifier != null) {
                String name = modifier.getLocalizedName();
                if (name != null && !name.isEmpty() && !name.equals(tid)) {
                    return name;
                }
            }

            // 方法3：用户自定义（从 config/shiba/traits.lang）
            String customName = TraitLanguageManager.getLocalizedName(tid);
            if (customName != null && !customName.isEmpty() && !customName.equals(tid)) {
                return customName;
            }

            // 方法4：从语言文件读取
            String langKey = "trait." + tid + ".name";
            String translated = I18n.format(langKey);
            if (!translated.equals(langKey) && !translated.isEmpty()) {
                return translated;
            }

            // 方法5：从修饰符语言文件读取
            String modifierKey = "modifier." + tid + ".name";
            String modifierTrans = I18n.format(modifierKey);
            if (!modifierTrans.equals(modifierKey) && !modifierTrans.isEmpty()) {
                return modifierTrans;
            }

            return tid;
        }

        private String getTraitDescription(String tid) {
            // 1. 优先从原模组获取
            ITrait trait = TinkerRegistry.getTrait(tid);
            if (trait != null) {
                String desc = trait.getLocalizedDesc();
                if (desc != null && !desc.isEmpty()) {
                    return desc;
                }
            }

            // 2. 用户自定义
            String customDesc = TraitLanguageManager.getLocalizedDesc(tid);
            if (customDesc != null && !customDesc.isEmpty()) {
                return customDesc;
            }

            // 3. 原模组语言文件
            String langKey = "trait." + tid + ".desc";
            String translated = I18n.format(langKey);
            if (!translated.equals(langKey)) {
                return translated;
            }

            return "";
        }

        @Override
        public void mouseClicked(int mx, int my, int button) {
            if (mx >= x && mx <= x + width && my >= y && my <= y + height && button == 0) {
                onRemove.run();
            }
        }
    }
    protected class PartButton extends SizedBookElement {
        private String text;
        private Runnable action;

        public PartButton(int x, int y, int w, int h, String text, Runnable action) {
            super(x, y, w, h);
            this.text = text;
            this.action = action;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFF44AA44 : 0xFF226622);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, hover ? 0xFF66DD66 : 0xFF338833);
            fr.drawString(text, x + (width - fr.getStringWidth(text)) / 2, y + 4, 0xFFFFFF);
        }

        @Override
        public void mouseClicked(int mx, int my, int button) {
            if (mx >= x && mx <= x + width && my >= y && my <= y + height && button == 0) {
                action.run();
            }
        }
    }

    protected class AddButton extends SizedBookElement {
        private Runnable onAdd;

        public AddButton(int x, int y, Runnable onAdd) {
            super(x, y, 30, 16);
            this.onAdd = onAdd;
        }

        @Override
        public void draw(int mx, int my, float pt, FontRenderer fr) {
            boolean hover = mx >= x && mx <= x + width && my >= y && my <= y + height;
            drawRect(x, y, x + width, y + height, hover ? 0xFF44AA44 : 0xFF226622);
            drawRect(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF338833);
            fr.drawString("[+]", x + 8, y + 4, 0xFFFFFF);
        }


        @Override
        public void mouseClicked(int mx, int my, int button) {
            if (mx >= x && mx <= x + width && my >= y && my <= y + height && button == 0) {
                onAdd.run();
            }
        }
    }
}