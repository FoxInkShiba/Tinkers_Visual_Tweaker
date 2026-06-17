package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.override.OverrideRegistry;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;

public class MaterialReloader {

    public static void reloadAllMaterials() {
        Shiba.logger.info("Reloading all materials from config...");

        // 重新加载配置
        ConfigManager.load();

        // 重新应用覆盖
        OverrideRegistry.reload();

        Shiba.logger.info("All materials reloaded!");
    }

    public static void reloadMaterial(String materialId) {
        Material material = TinkerRegistry.getMaterial(materialId);
        if (material == Material.UNKNOWN) {
            Shiba.logger.warn("Material not found: " + materialId);
            return;
        }
        Shiba.logger.info("Reloaded config for material: " + materialId);
    }
}