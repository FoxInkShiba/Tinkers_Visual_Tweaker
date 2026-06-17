package com.foxink.shiba.materials;

import com.foxink.shiba.util.MaterialLanguageManager;
import slimeknights.tconstruct.library.materials.Material;

public class CustomMaterial extends Material {
    private String customName;

    public CustomMaterial(String identifier, int color) {
        super(identifier, color);
    }

    public void setCustomName(String name) {
        this.customName = name;
        // 同时写入语言文件
        if (name != null && !name.isEmpty()) {
            MaterialLanguageManager.saveEntry(identifier, name);
        }
    }

    @Override
    public String getLocalizedName() {
        // 优先从语言文件读取
        String langName = MaterialLanguageManager.getLocalizedName(identifier);
        if (!langName.equals(identifier)) return langName;
        // 其次使用自定义名称
        if (customName != null && !customName.isEmpty()) return customName;
        // 最后 fallback
        return super.getLocalizedName();
    }
}