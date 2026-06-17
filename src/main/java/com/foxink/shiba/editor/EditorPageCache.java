package com.foxink.shiba.editor;

import slimeknights.mantle.client.gui.book.GuiBook;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class EditorPageCache {
    private static final Map<GuiBook, WeakReference<BaseEditorPage>> cache = new HashMap<>();

    public static BaseEditorPage getOrCreate(GuiBook book, Supplier<BaseEditorPage> factory) {
        WeakReference<BaseEditorPage> ref = cache.get(book);
        BaseEditorPage page = ref != null ? ref.get() : null;
        if (page == null) {
            page = factory.get();
            page.setGuiBook(book);
            cache.put(book, new WeakReference<>(page));
        } else {
            page.setGuiBook(book);
        }
        return page;
    }

    public static ToolMaterialEditorPage getToolEditor(GuiBook book) {
        return (ToolMaterialEditorPage) getOrCreate(book, ToolMaterialEditorPage::new);
    }

    public static ArmorMaterialEditorPage getArmorEditor(GuiBook book) {
        return (ArmorMaterialEditorPage) getOrCreate(book, ArmorMaterialEditorPage::new);
    }

    public static void invalidate(GuiBook book) {
        cache.remove(book);
    }

    public static void clearAll() {
        cache.clear();
    }
}