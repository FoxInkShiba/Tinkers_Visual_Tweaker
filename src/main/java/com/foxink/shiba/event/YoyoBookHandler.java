package com.foxink.shiba.event;

import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.editor.YoyoMaterialEditorPage;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.PageData;
import slimeknights.mantle.client.book.data.SectionData;
import slimeknights.mantle.client.gui.book.GuiBook;
import com.foxink.shiba.event.YoyoBookHandler;

@Mod.EventBusSubscriber(modid = "shiba", value = Side.CLIENT)
public class YoyoBookHandler {

    private static final int YOYO_EDITOR_BUTTON_ID = 20001;

    private static boolean isYoyoBook(BookData book) {
        try {
            Class<?> cls = Class.forName("com.jozufozu.yoyos.tinkers.TinkersClientProxy");
            Object inst = cls.getField("INSTANCE").get(null);
            return book == inst;
        } catch (Exception e) {
            return false;
        }
    }

    @SubscribeEvent
    public static void onGuiInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!(event.getGui() instanceof GuiBook)) return;
        GuiBook guiBook = (GuiBook) event.getGui();
        if (!isYoyoBook(guiBook.book)) return;

        // ===== 添加开关检查 =====
        if (!ConfigManager.get().enableFullEditMode) {
            // 如果开关关闭，移除已存在的按钮
            event.getButtonList().removeIf(btn -> btn.id == YOYO_EDITOR_BUTTON_ID);
            return;
        }


        GuiButton editButton = new GuiButton(YOYO_EDITOR_BUTTON_ID,
                guiBook.width / 2 + 100, guiBook.height / 2 - 110,
                40, 20,
                I18n.format("shiba.yoyo.editor_button"));
        event.getButtonList().add(editButton);
    }

    @SubscribeEvent
    public static void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.getGui() instanceof GuiBook)) return;
        if (event.getButton().id != YOYO_EDITOR_BUTTON_ID) return;


        GuiBook guiBook = (GuiBook) event.getGui();
        BookData book = guiBook.book;

        SectionData editorSection = book.findSection("shiba_yoyo_editor");
        if (editorSection == null) {
            editorSection = new SectionData(true);
            editorSection.name = "shiba_yoyo_editor";
            book.sections.add(0, editorSection);
        }

        PageData existingMain = null;
        for (PageData p : editorSection.pages) {
            if (p.name.equals("main")) {
                existingMain = p;
                break;
            }
        }

        if (existingMain != null && existingMain.content instanceof YoyoMaterialEditorPage) {
            ((YoyoMaterialEditorPage) existingMain.content).setGuiBook(guiBook);
            int pageNum = book.findPageNumber("shiba_yoyo_editor.main");
            if (pageNum > 0) guiBook.openPage(pageNum);
            event.setCanceled(true);
            return;
        }

        for (int i = editorSection.pages.size() - 1; i >= 0; i--) {
            editorSection.pages.remove(i);
        }

        PageData mainPage = new PageData(true);
        mainPage.name = "main";
        mainPage.content = new YoyoMaterialEditorPage();
        editorSection.pages.add(mainPage);

        int pageNum = book.findPageNumber("shiba_yoyo_editor.main");
        if (pageNum > 0) {
            guiBook.openPage(pageNum);
        }
        event.setCanceled(true);
    }
}