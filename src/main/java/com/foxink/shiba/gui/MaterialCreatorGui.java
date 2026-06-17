package com.foxink.shiba.gui;

import java.io.IOException;

import com.foxink.shiba.util.NumberUtils;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

public class MaterialCreatorGui extends GuiScreen {

    private final GuiScreen parent;
    private final MaterialCreationCallback callback;

    private GuiTextField idField;
    private GuiTextField nameField;
    private GuiTextField colorField;
    private GuiTextField itemField;
    private GuiTextField valueField;
    private GuiTextField tempField;

    private int craftType = 0;
    private int meltType = 1;

    private String errorMessage = null;
    private int errorTimer = 0;

    public interface MaterialCreationCallback {
        void onMaterialCreated(String id, String name, String color,
                               String itemId, int value, int temperature,
                               boolean craftable, boolean castable, boolean meltable);
    }

    public MaterialCreatorGui(GuiScreen parent, MaterialCreationCallback callback) {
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

        itemField = new GuiTextField(3, fontRenderer, centerX + 80, centerY + 10, 120, 18);
        itemField.setMaxStringLength(128);
        itemField.setText("");

        valueField = new GuiTextField(4, fontRenderer, centerX + 80, centerY + 40, 120, 18);
        valueField.setMaxStringLength(8);
        valueField.setText("144");

        tempField = new GuiTextField(5, fontRenderer, centerX + 80, centerY + 95, 120, 18);
        tempField.setMaxStringLength(8);
        tempField.setText("1000");

        buttonList.add(new GuiButton(0, centerX - 80, centerY + 130, 70, 20, I18n.format("shiba.admin.register")));
        buttonList.add(new GuiButton(1, centerX + 10, centerY + 130, 70, 20, I18n.format("shiba.button.cancel")));
        buttonList.add(new GuiButton(10, centerX + 80, centerY + 65, 70, 18, getCraftTypeText()));
        buttonList.add(new GuiButton(11, centerX + 80, centerY + 115, 70, 18, getMeltTypeText()));
    }

    private String getCraftTypeText() {
        switch (craftType) {
            case 0: return "§a加工: 都可";
            case 1: return "§e加工: 仅工作台";
            case 2: return "§b加工: 仅浇铸";
            default: return "加工: 都可";
        }
    }

    private String getMeltTypeText() {
        return meltType == 0 ? "§c熔炼: 否" : "§a熔炼: 是";
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            tryRegister();
        } else if (button.id == 1) {
            mc.displayGuiScreen(parent);
        } else if (button.id == 10) {
            craftType = (craftType + 1) % 3;
            button.displayString = getCraftTypeText();
        } else if (button.id == 11) {
            meltType = meltType == 0 ? 1 : 0;
            button.displayString = getMeltTypeText();
        }
    }

    private void tryRegister() {
        String id = idField.getText().trim();
        String name = nameField.getText().trim();
        String color = colorField.getText().trim();
        String itemId = itemField.getText().trim();
        String valueStr = valueField.getText().trim();
        String tempStr = tempField.getText().trim();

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
        if (itemId.isEmpty()) {
            showError("物品ID不能为空（格式: modid:itemid）");
            return;
        }
        if (!itemId.contains(":")) {
            showError("物品ID格式错误，应为 modid:itemid");
            return;
        }

        int value = 144;
        try {
            value = NumberUtils.parseIntCeil(valueStr, 144);
            if (value <= 0) value = 144;
        } catch (NumberFormatException e) {
            showError("价值必须是数字");
            return;
        }

        int temperature = 1000;
        try {
            temperature = NumberUtils.parseIntCeil(tempStr, 1000);
            if (temperature < 300) temperature = 300;
        } catch (NumberFormatException e) {
            showError("温度必须是数字");
            return;
        }

        boolean craftable = (craftType == 0 || craftType == 1);
        boolean castable = (craftType == 0 || craftType == 2) && meltType == 1;
        boolean meltable = (meltType == 1);

        callback.onMaterialCreated(id, name, color, itemId, value, temperature, craftable, castable, meltable);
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
        itemField.textboxKeyTyped(typedChar, keyCode);
        valueField.textboxKeyTyped(typedChar, keyCode);
        tempField.textboxKeyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        idField.mouseClicked(mouseX, mouseY, mouseButton);
        nameField.mouseClicked(mouseX, mouseY, mouseButton);
        colorField.mouseClicked(mouseX, mouseY, mouseButton);
        itemField.mouseClicked(mouseX, mouseY, mouseButton);
        valueField.mouseClicked(mouseX, mouseY, mouseButton);
        tempField.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    public void updateScreen() {
        idField.updateCursorCounter();
        nameField.updateCursorCounter();
        colorField.updateCursorCounter();
        itemField.updateCursorCounter();
        valueField.updateCursorCounter();
        tempField.updateCursorCounter();

        if (errorTimer > 0) {
            errorTimer--;
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();

        int centerX = width / 2;
        int centerY = height / 2;

        fontRenderer.drawString(I18n.format("shiba.admin.new_material"),
                centerX - fontRenderer.getStringWidth(I18n.format("shiba.admin.new_material")) / 2,
                centerY - 110, 0xFFFFFF);

        fontRenderer.drawString("§l基础信息", centerX - 100, centerY - 95, 0xAAAAAA);
        fontRenderer.drawString("ID:", centerX - 100, centerY - 77, 0xAAAAAA);
        fontRenderer.drawString("名称:", centerX - 100, centerY - 47, 0xAAAAAA);
        fontRenderer.drawString("颜色:", centerX - 100, centerY - 17, 0xAAAAAA);

        fontRenderer.drawString("§l物品关联", centerX - 100, centerY + 15, 0xAAAAAA);
        fontRenderer.drawString("物品ID:", centerX - 100, centerY + 33, 0xAAAAAA);
        fontRenderer.drawString("(格式: modid:itemid)", centerX - 100, centerY + 43, 0x666666);
        fontRenderer.drawString("价值(144=1锭):", centerX - 100, centerY + 63, 0xAAAAAA);

        fontRenderer.drawString("§l加工配置", centerX - 100, centerY + 88, 0xAAAAAA);
        fontRenderer.drawString("熔炼温度:", centerX - 100, centerY + 118, 0xAAAAAA);

        idField.drawTextBox();
        nameField.drawTextBox();
        colorField.drawTextBox();
        itemField.drawTextBox();
        valueField.drawTextBox();
        tempField.drawTextBox();

        if (errorMessage != null && errorTimer > 0) {
            fontRenderer.drawString(errorMessage,
                    centerX - fontRenderer.getStringWidth(errorMessage) / 2,
                    centerY + 160, 0xFF5555);
        }

        fontRenderer.drawString("§7提示: 按 Enter 快速注册", centerX - 80, centerY + 175, 0x666666);

        super.drawScreen(mouseX, mouseY, partialTicks);
    }
}