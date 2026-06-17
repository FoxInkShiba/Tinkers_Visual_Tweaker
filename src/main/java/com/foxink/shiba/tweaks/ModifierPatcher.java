package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;

public class ModifierPatcher {

    public static void applyAll() {
        Shiba.logger.info("========== Applying all modifier patches ==========");

        ModifierLimitPatcher.applyLimits();
        ModifierRecipeInjector.applyRecipes();

        Shiba.logger.info("========== All modifier patches applied ==========");
    }
}