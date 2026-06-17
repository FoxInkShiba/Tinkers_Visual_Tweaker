package com.foxink.shiba.gui;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.editor.ArmorMaterialEditorPage;
import com.foxink.shiba.editor.EditorPageCache;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import slimeknights.mantle.client.gui.book.GuiBook;
import slimeknights.mantle.client.book.data.BookData;
import slimeknights.mantle.client.book.data.PageData;
import slimeknights.mantle.client.book.data.SectionData;

@Mod.EventBusSubscriber
@SideOnly(Side.CLIENT)
public class ArmorBookButtonInjector {

    private static final int ARMOR_EDITOR_BUTTON_ID = 1999;

    @SubscribeEvent
    public static void onGuiInit(GuiScreenEvent.InitGuiEvent.Post event) {
        if (!Loader.isModLoaded("conarm")) return;
        if (event.getGui() instanceof GuiBook) {
            GuiBook guiBook = (GuiBook) event.getGui();
            if (isArmoryBook(guiBook.book)) {
                // 开关关闭则不添加按钮
                if (!ConfigManager.get().enableFullEditMode) {
                    event.getButtonList().removeIf(btn -> btn.id == ARMOR_EDITOR_BUTTON_ID);
                    return;
                }

                for (GuiButton btn : event.getButtonList()) {
                    if (btn.id == ARMOR_EDITOR_BUTTON_ID) return;
                }
                GuiButton editButton = new GuiButton(ARMOR_EDITOR_BUTTON_ID,
                        guiBook.width / 2 + 100,
                        guiBook.height / 2 - 110,
                        40, 20,
                        I18n.format("shiba.button.edit.armor"));
                event.getButtonList().add(editButton);
            }
        }
    }

    @SubscribeEvent
    public static void onActionPerformed(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (event.getGui() instanceof GuiBook && event.getButton().id == ARMOR_EDITOR_BUTTON_ID) {
            GuiBook guiBook = (GuiBook) event.getGui();
            injectArmorEditorPage(guiBook);
            int pageNum = guiBook.book.findPageNumber("armor_editor.main");
            if (pageNum > 0) {
                guiBook.openPage(pageNum);
            }
            event.setCanceled(true);
        }
    }

    private static boolean isArmoryBook(BookData book) {
        if (book == null) return false;
        try {
            Class<?> armoryBookClass = Class.forName("c4.conarm.lib.book.ArmoryBook");
            Object instance = armoryBookClass.getField("INSTANCE").get(null);
            return book == instance;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isOnArmorEditorPage(GuiBook guiBook) {
        int currentPage = guiBook.getPage_();
        PageData leftPage = guiBook.book.findPage(currentPage * 2 + 1);
        PageData rightPage = guiBook.book.findPage(currentPage * 2 + 2);

        if (leftPage != null && leftPage.content instanceof ArmorMaterialEditorPage) return true;
        if (rightPage != null && rightPage.content instanceof ArmorMaterialEditorPage) return true;
        return false;
    }

    private static void injectArmorEditorPage(GuiBook guiBook) {
        BookData book = guiBook.book;
        SectionData editorSection = book.findSection("armor_editor");
        if (editorSection == null) {
            editorSection = new SectionData(true);
            editorSection.name = "armor_editor";
            book.sections.add(0, editorSection);
        }

        PageData existingMain = null;
        for (PageData p : editorSection.pages) {
            if (p.name.equals("main")) {
                existingMain = p;
                break;
            }
        }

        if (existingMain != null && existingMain.content instanceof ArmorMaterialEditorPage) {
            ((ArmorMaterialEditorPage) existingMain.content).setGuiBook(guiBook);
            Shiba.logger.info("Reusing existing ArmorMaterialEditorPage");
            return;
        }

        editorSection.pages.removeIf(p -> p.name.equals("main"));

        PageData editPage = new PageData(true);
        editPage.name = "main";
        ArmorMaterialEditorPage content = EditorPageCache.getArmorEditor(guiBook);
        editPage.content = content;
        editorSection.pages.add(0, editPage);
        Shiba.logger.info("ArmorMaterialEditorPage injected into ArmoryBook");
    }
}