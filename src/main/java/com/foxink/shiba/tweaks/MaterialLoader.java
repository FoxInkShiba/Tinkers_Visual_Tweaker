package com.foxink.shiba.tweaks;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.MaterialIntegration;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.tools.IToolPart;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.MaterialDefinition;
import com.foxink.shiba.config.MaterialFluidConfig;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.materials.CustomMaterial;
import com.foxink.shiba.util.NumberUtils;

public class MaterialLoader {

    private static final Pattern MATERIAL_ADDITION_PATTERN = Pattern.compile("(\\w+):(\\d+):(\\d+):([\\w.]+:[\\w.]+):(\\d+)");
    private static Map<String, String> materialNamesCache = null;
    private static List<Material> pendingIntegrations = new ArrayList<>();
    private static Map<String, Fluid> registeredFluids = new HashMap<>();

    public static Map<String, Fluid> getRegisteredFluids() { return registeredFluids; }

    private static Map<String, String> loadMaterialNames() {
        if (materialNamesCache != null) return materialNamesCache;
        materialNamesCache = new HashMap<>();
        File nameFile = new File("config/shiba/materials.lang");
        if (!nameFile.exists()) return materialNamesCache;
        try (BufferedReader reader = new BufferedReader(new FileReader(nameFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("=")) {
                    String key = line.substring(0, line.indexOf('='));
                    String value = line.substring(line.indexOf('=') + 1);
                    if (key.startsWith("material.") && key.endsWith(".name")) {
                        String materialId = key.substring(9, key.length() - 5);
                        materialNamesCache.put(materialId, value);
                    }
                }
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to load material names: " + e.getMessage());
        }
        return materialNamesCache;
    }

    private static String getMaterialName(String materialId) {
        return loadMaterialNames().get(materialId);
    }

    public static void loadCustomMaterials(FMLPreInitializationEvent event) {
        File configFile = new File("config/tweakersconstruct.cfg");
        if (!configFile.exists()) {
            Shiba.logger.info("tweakersconstruct.cfg not found, skipping material loading");
            return;
        }

        List<MaterialAddition> materialAdditions = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(configFile))) {
            String line;
            boolean inMaterialAdditions = false;
            while ((line = reader.readLine()) != null) {
                if (line.contains("S:\"Material Additions\"")) {
                    inMaterialAdditions = true;
                    continue;
                }
                if (inMaterialAdditions && line.trim().startsWith(">")) {
                    inMaterialAdditions = false;
                }
                if (inMaterialAdditions && line.contains(":")) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty() && !trimmed.equals("<")) {
                        Matcher m = MATERIAL_ADDITION_PATTERN.matcher(trimmed);
                        if (m.matches()) {
                            materialAdditions.add(new MaterialAddition(
                                    m.group(1),
                                    NumberUtils.parseIntCeil(m.group(2), 1),
                                    NumberUtils.parseIntCeil(m.group(3), 1),
                                    m.group(4),
                                    NumberUtils.parseIntCeil(m.group(5), 0)
                            ));
                        }
                    }
                }
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to read tweakersconstruct.cfg: " + e.getMessage());
            return;
        }

        ShibaConfig shibaConfig = ConfigManager.get();
        Map<String, MaterialDefinition> definitions = shibaConfig != null ? shibaConfig.materialDefinitions : null;

        for (MaterialAddition addition : materialAdditions) {
            String materialId = addition.materialId;
            if (TinkerRegistry.getMaterial(materialId) != Material.UNKNOWN) {
                Shiba.logger.info("Material " + materialId + " already exists, skipping");
                continue;
            }

            int color = 0xFFFFFF;
            CustomMaterial material = new CustomMaterial(materialId, color);

            MaterialDefinition def = definitions != null ? definitions.get(materialId) : null;
            if (def == null) {
                def = new MaterialDefinition();
                material.setCraftable(true);
            } else {
                if (def.craftable) material.setCraftable(true);
                if (def.castable) {
                    material.setCastable(true);
                    MaterialFluidConfig fluidCfg = new MaterialFluidConfig();
                    fluidCfg.temperature = def.temperature;
                    fluidCfg.luminosity = def.luminosity;
                    fluidCfg.density = def.density;
                    fluidCfg.viscosity = def.viscosity;
                    fluidCfg.color = def.fluidColor;
                    createFluid(material, fluidCfg);
                }
            }

            String customName = getMaterialName(materialId);
            if (customName != null && !customName.isEmpty()) {
                material.setCustomName(customName);
                Shiba.logger.info("Restored name for " + materialId + ": " + customName);
            }

            TinkerRegistry.addMaterial(material);
            pendingIntegrations.add(material);

            ItemStack representative = getItemStackFromId(addition.itemId, addition.metadata);
            if (!representative.isEmpty()) {
                material.addItem(representative, addition.amountNeeded, addition.amountMatched);
                material.setRepresentativeItem(representative);
                Shiba.logger.info("Added item association for " + materialId + ": " + addition.itemId);
            } else {
                Shiba.logger.warn("Could not find item for " + materialId + ": " + addition.itemId);
            }

            Shiba.logger.info("Loaded custom material: " + materialId);
        }

        Shiba.logger.info("Loaded " + materialAdditions.size() + " custom materials");
    }

    private static void createFluid(Material material, MaterialFluidConfig cfg) {
        String id = material.getIdentifier();
        int fluidColor = Integer.parseInt(cfg.color, 16);

        Fluid fluid = new Fluid(id,
                new ResourceLocation("tconstruct:blocks/fluids/molten_metal"),
                new ResourceLocation("tconstruct:blocks/fluids/molten_metal_flow")) {
            @Override
            public int getColor() { return fluidColor; }
        };
        fluid.setTemperature(cfg.temperature);
        fluid.setLuminosity(cfg.luminosity);
        fluid.setDensity(cfg.density);
        fluid.setViscosity(cfg.viscosity);
        FluidRegistry.registerFluid(fluid);

        BlockFluidClassic fluidBlock = new BlockFluidClassic(fluid, net.minecraft.block.material.Material.LAVA);
        fluidBlock.setRegistryName("shiba", id);
        fluidBlock.setTranslationKey("shiba." + id);
        GameRegistry.findRegistry(Block.class).register(fluidBlock);
        fluid.setBlock(fluidBlock);

        FluidRegistry.addBucketForFluid(fluid);

        material.setFluid(fluid);
        registeredFluids.put(id, fluid);
        Shiba.logger.info("Created fluid '{}' for material '{}'", fluid.getName(), id);
    }

    public static void integratePendingMaterials() {
        if (pendingIntegrations.isEmpty()) return;
        Shiba.logger.info("Integrating {} custom materials with smeltery...", pendingIntegrations.size());
        for (Material material : pendingIntegrations) {
            try {
                String id = material.getIdentifier();
                Fluid fluid = registeredFluids.get(id);

                if (fluid != null) {
                    MaterialIntegration integration = new MaterialIntegration(material, fluid, id);
                    integration.setRepresentativeItem(id);
                    integration.integrate();

                    ItemStack repItem = material.getRepresentativeItem();
                    if (!repItem.isEmpty()) {
                        TinkerRegistry.registerMelting(repItem, fluid, Material.VALUE_Ingot);
                    }

                    // 手动注册部件浇筑配方
                    try {
                        for (IToolPart part : TinkerRegistry.getToolParts()) {
                            ItemStack partStack = part.getItemstackWithMaterial(material);
                            if (!partStack.isEmpty()) {
                                TinkerRegistry.registerTableCasting(partStack, ItemStack.EMPTY, fluid, part.getCost());
                            }
                        }
                    } catch (Exception e) {
                        Shiba.logger.warn("Failed to register casting recipes for {}", id, e);
                    }

                    Shiba.logger.info("Integrated material '{}' with smeltery (fluid={})", id, fluid.getName());
                } else {
                    Shiba.logger.info("Material '{}' is craftable only (no fluid)", id);
                }
            } catch (Exception e) {
                Shiba.logger.warn("Failed to integrate material '{}'", material.getIdentifier(), e);
            }
        }
        pendingIntegrations.clear();
    }

    @SideOnly(Side.CLIENT)
    public static void registerFluidModels() {
        for (Map.Entry<String, Fluid> entry : registeredFluids.entrySet()) {
            Fluid fluid = entry.getValue();
            Block fluidBlock = fluid.getBlock();
            if (fluidBlock != null) {
                ModelLoader.setCustomStateMapper(fluidBlock, new StateMapperBase() {
                    @Override
                    protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                        return new ModelResourceLocation("minecraft", "fluid");
                    }
                });
            }
        }
    }

    private static ItemStack getItemStackFromId(String itemId, int metadata) {
        String[] parts = itemId.split(":");
        if (parts.length != 2) return ItemStack.EMPTY;
        ResourceLocation loc = new ResourceLocation(parts[0], parts[1]);
        Item item = Item.REGISTRY.getObject(loc);
        if (item == null) {
            Block block = Block.REGISTRY.getObject(loc);
            if (block != null) item = Item.getItemFromBlock(block);
        }
        if (item == null) {
            Shiba.logger.warn("Could not find item/block: " + itemId);
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, 1, metadata);
    }

    private static class MaterialAddition {
        String materialId;
        int amountNeeded;
        int amountMatched;
        String itemId;
        int metadata;
        MaterialAddition(String materialId, int amountNeeded, int amountMatched, String itemId, int metadata) {
            this.materialId = materialId;
            this.amountNeeded = amountNeeded;
            this.amountMatched = amountMatched;
            this.itemId = itemId;
            this.metadata = metadata;
        }
    }
}