package com.foxink.shiba.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;
import slimeknights.tconstruct.library.modifiers.IModifier;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ModifierSelectionGui extends GuiScreen {
    private final GuiScreen parent;
    private final List<IModifier> modifiers;
    private final java.util.function.Consumer<IModifier> onSelect;
    private List<IModifier> filteredModifiers;
    private GuiTextField searchField;
    private String searchText = "";
    private int page = 0;
    private static final int ITEMS_PER_PAGE = 12;
    private static final int BUTTONS_PER_ROW = 3;

    public ModifierSelectionGui(GuiScreen parent, List<IModifier> modifiers, java.util.function.Consumer<IModifier> onSelect) {
        this.parent = parent;
        this.modifiers = modifiers;
        this.onSelect = onSelect;
        this.filteredModifiers = new ArrayList<>(modifiers);
    }

    private void updateFilter() {
        filteredModifiers.clear();
        if (searchText.isEmpty()) {
            filteredModifiers.addAll(modifiers);
        } else {
            String lower = searchText.toLowerCase();
            for (IModifier m : modifiers) {
                if (m.getLocalizedName().toLowerCase().contains(lower)) {
                    filteredModifiers.add(m);
                }
            }
        }
    }

    @Override
    public void initGui() {
        searchField = new GuiTextField(0, fontRenderer, width / 2 - 100, height / 2 - 100, 200, 16);
        searchField.setFocused(true);

        updateFilter();
        updateButtons();
    }

    private void updateButtons() {
        buttonList.clear();
        int startX = width / 2 - 120;
        int startY = height / 2 - 70;
        int btnW = 75;
        int btnH = 18;

        int start = page * ITEMS_PER_PAGE;
        int end = Math.min(start + ITEMS_PER_PAGE, filteredModifiers.size());
        for (int i = start; i < end; i++) {
            IModifier m = filteredModifiers.get(i);
            int idx = i - start;
            int row = idx / BUTTONS_PER_ROW;
            int col = idx % BUTTONS_PER_ROW;
            int x = startX + col * (btnW + 5);
            int y = startY + row * (btnH + 3);
            buttonList.add(new GuiButton(i, x, y, btnW, btnH, m.getLocalizedName()));
        }

        int totalPages = (int) Math.ceil(filteredModifiers.size() / (double) ITEMS_PER_PAGE);
        if (totalPages > 1) {
            GuiButton prevBtn = new GuiButton(10000, width / 2 - 80, height / 2 + 80, 60, 20, I18n.format("shiba.button.prev"));
            GuiButton nextBtn = new GuiButton(10001, width / 2 + 20, height / 2 + 80, 60, 20, I18n.format("shiba.button.next"));
            prevBtn.enabled = page > 0;
            nextBtn.enabled = page + 1 < totalPages;
            buttonList.add(prevBtn);
            buttonList.add(nextBtn);
        }
        buttonList.add(new GuiButton(10002, width / 2 - 30, height / 2 + 110, 60, 20, I18n.format("shiba.button.cancel")));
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
        } else if (button.id >= 0 && button.id < filteredModifiers.size()) {
            onSelect.accept(filteredModifiers.get(button.id));
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (searchField.isFocused()) {
            searchField.textboxKeyTyped(typedChar, keyCode);
            String newText = searchField.getText();
            if (!newText.equals(searchText)) {
                searchText = newText;
                page = 0;
                updateFilter();
                updateButtons();
            }
        } else if (keyCode == 1) {
            mc.displayGuiScreen(parent);
        } else {
            super.keyTyped(typedChar, keyCode);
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
        fontRenderer.drawString(I18n.format("shiba.modifier.select"), width / 2 - 100, height / 2 - 130, 0xFFFFFF);
        fontRenderer.drawString(I18n.format("shiba.modifier.search"), width / 2 - 100, height / 2 - 115, 0xAAAAAA);
        searchField.drawTextBox();
        fontRenderer.drawString(I18n.format("shiba.modifier.count", filteredModifiers.size()), width / 2 - 100, height / 2 + 60, 0x666666);

        super.drawScreen(mx, my, pt);

        for (GuiButton button : buttonList) {
            if (button.id >= 0 && button.id < filteredModifiers.size() &&
                    mx >= button.x && mx <= button.x + button.width &&
                    my >= button.y && my <= button.y + button.height) {
                IModifier modifier = filteredModifiers.get(button.id);
                String desc = modifier.getLocalizedDesc();
                if (desc != null && !desc.isEmpty()) {
                    List<String> tooltip = new ArrayList<>();
                    tooltip.add(desc);
                    drawHoveringText(tooltip, mx, my);
                }
                break;
            }
        }
    }
}