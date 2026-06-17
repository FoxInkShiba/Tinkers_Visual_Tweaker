package com.foxink.shiba;

import com.foxink.shiba.command.ReloadCommand;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.event.ToolUpdateHandler;
import com.foxink.shiba.event.YoyoBookHandler;
import com.foxink.shiba.override.OverrideRegistry;
import com.foxink.shiba.traits.EmptyTrait;
import com.foxink.shiba.tweaks.*;
import com.foxink.shiba.util.MaterialLanguageManager;
import com.foxink.shiba.util.TraitLanguageManager;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Logger;
import slimeknights.tconstruct.library.TinkerRegistry;

import java.io.File;

@Mod(modid = Shiba.MODID, name = Shiba.NAME, version = Shiba.VERSION,
        dependencies = "required-after:tconstruct;required-after:mantle")
public class Shiba {

    public static final String MODID = "shiba";
    public static final String NAME = "Tinkers_Visual_Tweaker";
    public static final String VERSION = "1.0";

    public static Logger logger;
    private static File configDir;

    public static File getConfigDir() { return configDir; }

    public Shiba() {
        //MinecraftForge.EVENT_BUS.register(this);
    }

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        logger = event.getModLog();
        configDir = event.getModConfigurationDirectory();

        ConfigManager.load();
        MaterialLanguageManager.load();
        MaterialLoader.loadCustomMaterials(event);
        TinkerRegistry.addTrait(EmptyTrait.INSTANCE);
        TraitLanguageManager.load();

        if (Loader.isModLoaded("conarm")) {
            try {
                Class<?> armoryBookClass = Class.forName("c4.conarm.lib.book.ArmoryBook");
                java.lang.reflect.Method initMethod = armoryBookClass.getDeclaredMethod("init");
                initMethod.invoke(null);
                logger.info("ArmoryBook initialized via reflection");
            } catch (Exception e) {
                logger.error("Failed to initialize ArmoryBook", e);
            }
        }

        if (Loader.isModLoaded("yoyos")) {
            MinecraftForge.EVENT_BUS.register(new YoyoBookHandler());
            logger.info("Registered YoyoBookHandler");
        }

        MinecraftForge.EVENT_BUS.register(new ToolUpdateHandler());
        logger.info("Tinkers' Editor preInit done.");
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        ModifierPatcher.applyAll();
        MaterialLoader.integratePendingMaterials();
        YoyoOverrideManager.applyAll();
        ModifierTraitConverter.registerFromConfig();
        OverrideRegistry.init();
        OverrideRegistry.applyAllOverrides();
    }

    @EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        TraitToModifierConverter.registerFromConfig();
        OverrideRegistry.init();
        OverrideRegistry.applyAllOverrides();
        YoyoOverrideManager.applyAll();
        if (Loader.isModLoaded("conarm")) {
            ConfigManager.load();
            OverrideRegistry.applyAllTraits();
        }
    }

    @EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        event.registerServerCommand(new ReloadCommand());
    }

    @SubscribeEvent
    @SideOnly(Side.CLIENT)
    public void registerModels(ModelRegistryEvent event) {
        MaterialLoader.registerFluidModels();
    }
}