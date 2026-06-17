package com.foxink.shiba.book;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.util.TraitLanguageManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.common.Loader;

import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.traits.ITrait;

public class TraitSelectionGui extends GuiScreen {

    private final GuiScreen parent;
    private final Material material;
    private final String part;
    private final java.util.function.Consumer<String> onSelect;
    private List<String> allTraits;
    private List<String> filteredTraits;
    private GuiTextField searchField;
    private String searchText = "";
    private int page = 0;
    private static final int TRAITS_PER_PAGE = 12;
    private static final int BUTTONS_PER_ROW = 3;

    private int startX, startY, btnW, btnH;

    public TraitSelectionGui(Material material, String part, java.util.function.Consumer<String> onSelect) {
        this.parent = Minecraft.getMinecraft().currentScreen;
        this.material = material;
        this.part = part;
        this.onSelect = onSelect;
        loadTraits();
    }

    private void loadTraits() {
        Set<String> traitSet = new HashSet<>();
        traitSet.add("shiba_empty");

        // 方案1：反射获取 TinkerRegistry.traits
        try {
            Field traitsField = TinkerRegistry.class.getDeclaredField("traits");
            traitsField.setAccessible(true);
            @SuppressWarnings("unchecked")
            java.util.Map<String, ITrait> traitsMap = (java.util.Map<String, ITrait>) traitsField.get(null);
            traitSet.addAll(traitsMap.keySet());
        } catch (Exception e) {
            Shiba.logger.warn("Failed to load traits via reflection", e);
        }

        // 方案2：遍历所有修饰符中的 ITrait
        for (IModifier modifier : TinkerRegistry.getAllModifiers()) {
            if (modifier instanceof ITrait) {
                traitSet.add(modifier.getIdentifier());
            }
        }

        // 方案3：遍历所有材料的特质
        for (Material mat : TinkerRegistry.getAllMaterials()) {
            for (ITrait trait : mat.getAllTraits()) {
                traitSet.add(trait.getIdentifier());
            }
        }

        allTraits = new ArrayList<>(traitSet);
        allTraits.sort(String::compareToIgnoreCase);
        Shiba.logger.info("Loaded {} traits (all)", allTraits.size());
        updateFilter();
    }

    private void updateFilter() {
        filteredTraits = new ArrayList<>();
        if (searchText.isEmpty()) {
            filteredTraits.addAll(allTraits);
        } else {
            String lower = searchText.toLowerCase();
            for (String tid : allTraits) {
                String name = getTraitDisplayName(tid);
                if (name.toLowerCase().contains(lower)) {
                    filteredTraits.add(tid);
                }
            }
        }
    }

    private String getTraitDisplayName(String tid) {
        if (tid.equals("shiba_empty")) {
            return I18n.format("shiba.trait.empty");
        }
        String baseName = tid;
        ITrait trait = TinkerRegistry.getTrait(tid);
        if (trait != null) {
            String name = trait.getLocalizedName();
            if (name != null && !name.isEmpty() && !name.equals(tid)) {
                baseName = name;
            }
        } else {
            IModifier modifier = TinkerRegistry.getModifier(tid);
            if (modifier != null) {
                String name = modifier.getLocalizedName();
                if (name != null && !name.isEmpty() && !name.equals(tid)) {
                    baseName = name;
                }
            }
        }

        // 判断是盔甲词条还是工具词条
        boolean isArmor = false;
        if (trait != null) {
            if (tid.endsWith("_armor")) {
                isArmor = true;
            } else if (Loader.isModLoaded("conarm")) {
                try {
                    Class<?> iArmorTraitClass = Class.forName("c4.conarm.lib.traits.IArmorTrait");
                    if (iArmorTraitClass.isAssignableFrom(trait.getClass())) {
                        isArmor = true;
                    }
                } catch (ClassNotFoundException ignored) {}
            }
        } else {
            // 如果 trait 为 null（例如只是修饰符），根据 ID 后缀猜测
            isArmor = tid.endsWith("_armor");
        }

        if (isArmor) {
            return "[A] " + baseName;
        } else {
            return "[T] " + baseName;
        }
    }

    private String getTraitDescription(String tid) {
        if (tid.equals("shiba_empty")) return "";
        ITrait trait = TinkerRegistry.getTrait(tid);
        if (trait != null) {
            String desc = trait.getLocalizedDesc();
            if (desc != null && !desc.isEmpty()) return desc;
        }
        String langKey = "trait." + tid + ".desc";
        String translated = I18n.format(langKey);
        if (!translated.equals(langKey)) return translated;
        return "";
    }

    @Override
    public void initGui() {
        searchField = new GuiTextField(0, fontRenderer, width/2 - 100, height/2 - 100, 200, 16);
        searchField.setFocused(true);
        btnW = 75;
        btnH = 18;
        startX = width/2 - 120;
        startY = height/2 - 70;
        updateButtons();
    }

    private void updateButtons() {
        buttonList.clear();
        int start = page * TRAITS_PER_PAGE;
        int end = Math.min(start + TRAITS_PER_PAGE, filteredTraits.size());
        for (int i = start; i < end; i++) {
            String tid = filteredTraits.get(i);
            String name = getTraitDisplayName(tid);
            int idx = i - start;
            int row = idx / BUTTONS_PER_ROW;
            int col = idx % BUTTONS_PER_ROW;
            int x = startX + col * (btnW + 5);
            int y = startY + row * (btnH + 3);
            buttonList.add(new GuiButton(i, x, y, btnW, btnH, name));
        }
        int totalPages = (int) Math.ceil(filteredTraits.size() / (double) TRAITS_PER_PAGE);
        if (totalPages > 1) {
            GuiButton prevBtn = new GuiButton(10000, width/2 - 80, height/2 + 80, 60, 20, I18n.format("shiba.button.prev"));
            GuiButton nextBtn = new GuiButton(10001, width/2 + 20, height/2 + 80, 60, 20, I18n.format("shiba.button.next"));
            prevBtn.enabled = page > 0;
            nextBtn.enabled = page + 1 < totalPages;
            buttonList.add(prevBtn);
            buttonList.add(nextBtn);
        }
        buttonList.add(new GuiButton(10002, width/2 - 30, height/2 + 110, 60, 20, I18n.format("shiba.button.cancel")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 10000) {
            page--;
            updateButtons();
        } else if (button.id == 10001) {
            page++;
            updateButtons();
        } else if (button.id == 10002) {
            mc.displayGuiScreen(parent);
        } else if (button.id >= 0 && button.id < filteredTraits.size()) {
            onSelect.accept(filteredTraits.get(button.id));
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char c, int code) throws IOException {
        if (searchField.isFocused()) {
            searchField.textboxKeyTyped(c, code);
            String newText = searchField.getText();
            if (!newText.equals(searchText)) {
                searchText = newText;
                page = 0;
                updateFilter();
                updateButtons();
            }
        } else if (code == 1) {
            mc.displayGuiScreen(parent);
        } else {
            super.keyTyped(c, code);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int mb) throws IOException {
        searchField.mouseClicked(mx, my, mb);
        super.mouseClicked(mx, my, mb);
    }

    @Override
    public void updateScreen() {
        searchField.updateCursorCounter();
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawDefaultBackground();
        fontRenderer.drawString(I18n.format("shiba.trait.select", material.getLocalizedName(), part),
                width/2 - 150, height/2 - 120, 0xFFFFFF);
        fontRenderer.drawString(I18n.format("shiba.trait.search"), width/2 - 100, height/2 - 115, 0xAAAAAA);
        searchField.drawTextBox();
        fontRenderer.drawString(I18n.format("shiba.trait.count", filteredTraits.size()),
                width/2 - 100, height/2 + 60, 0x666666);
        int totalPages = (int) Math.ceil(filteredTraits.size() / (double) TRAITS_PER_PAGE);
        if (totalPages > 1) {
            String pageInfo = I18n.format("shiba.trait.page", page + 1, totalPages);
            fontRenderer.drawString(pageInfo, width/2 - 20, height/2 + 85, 0xAAAAAA);
        }
        super.drawScreen(mx, my, pt);
        for (GuiButton button : buttonList) {
            if (button.id >= 0 && button.id < filteredTraits.size() &&
                    mx >= button.x && mx <= button.x + button.width &&
                    my >= button.y && my <= button.y + button.height) {
                String tid = filteredTraits.get(button.id);
                if (!tid.equals("shiba_empty")) {
                    String desc = getTraitDescription(tid);
                    if (desc != null && !desc.isEmpty()) {
                        List<String> tooltip = new ArrayList<>();
                        tooltip.add(desc);
                        drawHoveringText(tooltip, mx, my);
                    }
                }
                break;
            }
        }
    }
}