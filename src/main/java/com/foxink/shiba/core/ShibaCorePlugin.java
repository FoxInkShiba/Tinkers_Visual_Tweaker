package com.foxink.shiba.core;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.Name("ShibaCore")
@IFMLLoadingPlugin.SortingIndex(1001)
public class ShibaCorePlugin implements IFMLLoadingPlugin {

    public ShibaCorePlugin() {
        System.out.println("[Shiba] CoreMod loaded");
    }

    @Override
    public String[] getASMTransformerClass() {
        return new String[]{
                "com.foxink.shiba.core.ShibaClassTransformer",
                "com.foxink.shiba.core.ShibaArmorClassTransformer",
                "com.foxink.shiba.core.ConArmSafetyTransformer",
                "com.foxink.shiba.core.TinkersArmorTraitInjector",
                "com.foxink.shiba.core.ArmorBuilderInjector",
                "com.foxink.shiba.core.MaterialTraitSafetyTransformer",
                "com.foxink.shiba.core.MaterialSectionTransformerFix",
        };
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        // no mixin needed
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}