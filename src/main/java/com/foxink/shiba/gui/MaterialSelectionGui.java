package com.foxink.shiba.gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

import slimeknights.tconstruct.library.materials.Material;

public class MaterialSelectionGui extends GuiScreen {

    private final GuiScreen parent;
    private final List<Material> materials;
    private final java.util.function.Consumer<Material> onSelect;
    private final Runnable onRegisterNew;
    private List<Material> filteredMaterials;
    private GuiTextField searchField;
    private String searchText = "";
    private int page = 0;
    private static final int MATERIALS_PER_PAGE = 12;
    private static final int BUTTONS_PER_ROW = 3;

    private int startX, startY, btnW, btnH;

    public MaterialSelectionGui(GuiScreen parent, List<Material> materials,
                                java.util.function.Consumer<Material> onSelect,
                                Runnable onRegisterNew) {
        this.parent = parent;
        this.materials = materials;
        this.onSelect = onSelect;
        this.onRegisterNew = onRegisterNew;
        this.filteredMaterials = new ArrayList<>(materials);
    }

    private void updateFilter() {
        filteredMaterials.clear();
        if (searchText.isEmpty()) {
            filteredMaterials.addAll(materials);
        } else {
            String lower = searchText.toLowerCase();
            for (Material m : materials) {
                if (m.getLocalizedName().toLowerCase().contains(lower)) {
                    filteredMaterials.add(m);
                }
            }
        }
    }

    @Override
    public void initGui() {
        searchField = new GuiTextField(0, fontRenderer, width / 2 - 100, height / 2 - 100, 200, 16);
        searchField.setFocused(true);

        btnW = 75;
        btnH = 18;
        startX = width / 2 - 120;
        startY = height / 2 - 70;

        updateButtons();
    }

    private void updateButtons() {
        buttonList.clear();

        int start = page * MATERIALS_PER_PAGE;
        int end = Math.min(start + MATERIALS_PER_PAGE, filteredMaterials.size());

        for (int i = start; i < end; i++) {
            Material m = filteredMaterials.get(i);
            int idx = i - start;
            int row = idx / BUTTONS_PER_ROW;
            int col = idx % BUTTONS_PER_ROW;
            int x = startX + col * (btnW + 5);
            int y = startY + row * (btnH + 3);
            buttonList.add(new GuiButton(i, x, y, btnW, btnH, m.getLocalizedName()));
        }

        int totalPages = (int) Math.ceil(filteredMaterials.size() / (double) MATERIALS_PER_PAGE);

        // 注册新材料按钮
        if (onRegisterNew != null) {
            int registerX = width / 2 - 30;
            int registerY = startY + 4 * (btnH + 3) + 10;
            buttonList.add(new GuiButton(10003, registerX, registerY, 60, 20,
                    I18n.format("shiba.button.register")));
        }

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
        } else if (button.id == 10003 && onRegisterNew != null) {
            onRegisterNew.run();
        } else if (button.id >= 0 && button.id < filteredMaterials.size()) {
            onSelect.accept(filteredMaterials.get(button.id));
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

        fontRenderer.drawString(I18n.format("shiba.material.select"), width / 2 - 100, height / 2 - 130, 0xFFFFFF);
        fontRenderer.drawString(I18n.format("shiba.material.search"), width / 2 - 100, height / 2 - 115, 0xAAAAAA);
        searchField.drawTextBox();
        fontRenderer.drawString(I18n.format("shiba.material.count", filteredMaterials.size()), width / 2 - 100, height / 2 + 60, 0x666666);

        int totalPages = (int) Math.ceil(filteredMaterials.size() / (double) MATERIALS_PER_PAGE);
        if (totalPages > 1) {
            String pageInfo = I18n.format("shiba.material.page", page + 1, totalPages);
            fontRenderer.drawString(pageInfo, width / 2 - 20, height / 2 + 85, 0xAAAAAA);
        }

        super.drawScreen(mx, my, pt);
    }
}