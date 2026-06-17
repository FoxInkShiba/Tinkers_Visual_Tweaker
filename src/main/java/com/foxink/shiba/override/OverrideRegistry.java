package com.foxink.shiba.override;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import net.minecraftforge.fml.common.Loader;

public class OverrideRegistry {
    private static MaterialOverrideManager toolManager;
    private static ArmorOverrideManager armorManager;
    public static void applyAllTraits() {
        if (toolManager != null) toolManager.applyTraits();
        if (armorManager != null && Loader.isModLoaded("conarm")) armorManager.applyTraits();
    }

    public static void init() {
        Shiba.logger.info("Initializing OverrideRegistry...");
        ShibaConfig config = ConfigManager.get();
        toolManager = new MaterialOverrideManager(config);
        armorManager = new ArmorOverrideManager(config);
        Shiba.logger.info("OverrideRegistry initialized");
    }

    public static void applyAllOverrides() {
        Shiba.logger.info("Applying all material overrides...");
        if (toolManager != null) {
            toolManager.applyOverrides();
            toolManager.applyTraits();
        }
        if (armorManager != null && Loader.isModLoaded("conarm")) {
            armorManager.applyOverrides();
            armorManager.applyTraits();
        }
        Shiba.logger.info("All material overrides applied");
    }

    public static void reload() {
        Shiba.logger.info("Reloading overrides...");
        ConfigManager.load();
        init();
        applyAllOverrides();
        Shiba.logger.info("Overrides reloaded");
    }
}