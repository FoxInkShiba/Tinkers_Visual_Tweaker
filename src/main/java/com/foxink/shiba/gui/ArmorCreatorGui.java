package com.foxink.shiba.gui;

import java.io.IOException;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

public class ArmorCreatorGui extends GuiScreen {

    private final GuiScreen parent;
    private final ArmorCreationCallback callback;

    private GuiTextField idField;
    private GuiTextField nameField;
    private GuiTextField colorField;
    private GuiTextField coreDurabilityField;
    private GuiTextField coreDefenseField;
    private GuiTextField platesModifierField;
    private GuiTextField platesDurabilityField;
    private GuiTextField platesToughnessField;
    private GuiTextField trimExtraDurabilityField;

    private String errorMessage = null;
    private int errorTimer = 0;

    public interface ArmorCreationCallback {
        void onArmorMaterialCreated(String id, String name, String color,
                                    float coreDurability, float coreDefense,
                                    float platesModifier, float platesDurability, float platesToughness,
                                    float trimExtraDurability);
    }

    public ArmorCreatorGui(GuiScreen parent, ArmorCreationCallback callback) {
        this.parent = parent;
        this.callback = callback;
    }

    @Override
    public void initGui() {
        int centerX = width / 2;
        int centerY = height / 2;

        idField = new GuiTextField(0, fontRenderer, centerX + 80, centerY - 80, 120, 18);
        idField.setFocused(true);
        idField.setMaxStringLength(64);

        nameField = new GuiTextField(1, fontRenderer, centerX + 80, centerY - 50, 120, 18);
        nameField.setMaxStringLength(64);

        colorField = new GuiTextField(2, fontRenderer, centerX + 80, centerY - 20, 120, 18);
        colorField.setMaxStringLength(8);
        colorField.setText("0xFFFFFF");

        coreDurabilityField = new GuiTextField(3, fontRenderer, centerX + 80, centerY + 10, 120, 18);
        coreDurabilityField.setText("10");
        coreDefenseField = new GuiTextField(4, fontRenderer, centerX + 80, centerY + 40, 120, 18);
        coreDefenseField.setText("5");
        platesModifierField = new GuiTextField(5, fontRenderer, centerX + 80, centerY + 70, 120, 18);
        platesModifierField.setText("1.0");
        platesDurabilityField = new GuiTextField(6, fontRenderer, centerX + 80, centerY + 100, 120, 18);
        platesDurabilityField.setText("5");
        platesToughnessField = new GuiTextField(7, fontRenderer, centerX + 80, centerY + 130, 120, 18);
        platesToughnessField.setText("0");
        trimExtraDurabilityField = new GuiTextField(8, fontRenderer, centerX + 80, centerY + 160, 120, 18);
        trimExtraDurabilityField.setText("2");

        buttonList.add(new GuiButton(0, centerX - 80, centerY + 190, 70, 20, I18n.format("shiba.button.register")));
        buttonList.add(new GuiButton(1, centerX + 10, centerY + 190, 70, 20, I18n.format("shiba.button.cancel")));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            tryRegister();
        } else if (button.id == 1) {
            mc.displayGuiScreen(parent);
        }
    }

    private void tryRegister() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String color = colorField.getText().trim();

        if (id.isEmpty()) {
            showError("材料 ID 不能为空");
            return;
        }
        if (name.isEmpty()) {
            showError("材料名称不能为空");
            return;
        }
        if (color.isEmpty()) {
            showError("材料颜色不能为空");
            return;
        }

        float coreDur, coreDef, platesMod, platesDur, platesTough, trimExtra;
        try {
            coreDur = Float.parseFloat(coreDurabilityField.getText().trim());
            coreDef = Float.parseFloat(coreDefenseField.getText().trim());
            platesMod = Float.parseFloat(platesModifierField.getText().trim());
            platesDur = Float.parseFloat(platesDurabilityField.getText().trim());
            platesTough = Float.parseFloat(platesToughnessField.getText().trim());
            trimExtra = Float.parseFloat(trimExtraDurabilityField.getText().trim());
        } catch (NumberFormatException e) {
            showError("数值必须为有效的数字");
            return;
        }

        callback.onArmorMaterialCreated(id, name, color, coreDur, coreDef, platesMod, platesDur, platesTough, trimExtra);
        mc.displayGuiScreen(parent);
    }

    private void showError(String message) {
        errorMessage = message;
        errorTimer = 60;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == 1) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (keyCode == 28) {
            tryRegister();
            return;
        }

        idField.textboxKeyTyped(typedChar, keyCode);
        nameField.textboxKeyTyped(typedChar, keyCode);
        colorField.textboxKeyTyped(typedChar, keyCode);
        coreDurabilityField.textboxKeyTyped(typedChar, keyCode);
        coreDefenseField.textboxKeyTyped(typedChar, keyCode);
        platesModifierField.textboxKeyTyped(typedChar, keyCode);
        platesDurabilityField.textboxKeyTyped(typedChar, keyCode);
        platesToughnessField.textboxKeyTyped(typedChar, keyCode);
        trimExtraDurabilityField.textboxKeyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        idField.mouseClicked(mouseX, mouseY, mouseButton);
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        colorField.mouseClicked(mouseX, mouseY, mouseButton);
        coreDurabilityField.mouseClicked(mouseX, mouseY, mouseButton);
        coreDefenseField.mouseClicked(mouseX, mouseY, mouseButton);
        platesModifierField.mouseClicked(mouseX, mouseY, mouseButton);
        platesDurabilityField.mouseClicked(mouseX, mouseY, mouseButton);
        platesToughnessField.mouseClicked(mouseX, mouseY, mouseButton);
        trimExtraDurabilityField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        idField.updateCursorCounter();
        nameField.updateCursorCounter();
        colorField.updateCursorCounter();
        coreDurabilityField.updateCursorCounter();
        coreDefenseField.updateCursorCounter();
        platesModifierField.updateCursorCounter();
        platesDurabilityField.updateCursorCounter();
        platesToughnessField.updateCursorCounter();
        trimExtraDurabilityField.updateCursorCounter();

        if (errorTimer > 0) errorTimer--;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();

        int centerX = width / 2;
        int centerY = height / 2;

        fontRenderer.drawString(I18n.format("shiba.admin.new_armor_material"),
                centerX - fontRenderer.getStringWidth(I18n.format("shiba.admin.new_armor_material")) / 2,
                centerY - 110, 0xFFFFFF);

        fontRenderer.drawString("基础信息", centerX - 100, centerY - 95, 0xAAAAAA);
        fontRenderer.drawString("ID:", centerX - 100, centerY - 77, 0xAAAAAA);
        fontRenderer.drawString("名称:", centerX - 100, centerY - 47, 0xAAAAAA);
        fontRenderer.drawString("颜色:", centerX - 100, centerY - 17, 0xAAAAAA);

        fontRenderer.drawString("核心 (Core)", centerX - 100, centerY + 15, 0xAAAAAA);
        fontRenderer.drawString("耐久:", centerX - 100, centerY + 33, 0xAAAAAA);
        fontRenderer.drawString("护甲值:", centerX - 100, centerY + 63, 0xAAAAAA);

        fontRenderer.drawString("板甲 (Plates)", centerX - 100, centerY + 93, 0xAAAAAA);
        fontRenderer.drawString("系数:", centerX - 100, centerY + 111, 0xAAAAAA);
        fontRenderer.drawString("耐久:", centerX - 100, centerY + 141, 0xAAAAAA);
        fontRenderer.drawString("韧性:", centerX - 100, centerY + 171, 0xAAAAAA);

        fontRenderer.drawString("镶边 (Trim)", centerX - 100, centerY + 201, 0xAAAAAA);
        fontRenderer.drawString("额外耐久:", centerX - 100, centerY + 219, 0xAAAAAA);

        idField.drawTextBox();
        nameField.drawTextBox();
        colorField.drawTextBox();
        coreDurabilityField.drawTextBox();
        coreDefenseField.drawTextBox();
        platesModifierField.drawTextBox();
        platesDurabilityField.drawTextBox();
        platesToughnessField.drawTextBox();
        trimExtraDurabilityField.drawTextBox();

        if (errorMessage != null && errorTimer > 0) {
            fontRenderer.drawString(errorMessage,
                    centerX - fontRenderer.getStringWidth(errorMessage) / 2,
                    centerY + 260, 0xFF5555);
        }

        fontRenderer.drawString("提示: 按 Enter 快速注册", centerX - 80, centerY + 275, 0x666666);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}