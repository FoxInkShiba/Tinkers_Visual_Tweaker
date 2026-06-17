package com.foxink.shiba.modifier;

import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.TraitLocalization;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierAspect;
import slimeknights.tconstruct.library.modifiers.TinkerGuiException;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.ToolBuilder;

import java.lang.reflect.Field;

public class TraitAsModifier extends Modifier {
    private final ITrait trait;
    private final int maxLevel;
    private final int color;

    public TraitAsModifier(String identifier, ITrait trait, int maxLevel, int requiredModifiers) {
        super(identifier);
        this.trait = trait;
        this.maxLevel = maxLevel;
        this.color = getTraitColor(trait);
        addAspects(new ModifierAspect.MultiAspect(this, color, maxLevel, 1, requiredModifiers));
    }

    private static int getTraitColor(ITrait trait) {
        if (trait instanceof slimeknights.tconstruct.library.traits.AbstractTrait) {
            try {
                Field field = slimeknights.tconstruct.library.traits.AbstractTrait.class.getDeclaredField("color");
                field.setAccessible(true);
                return field.getInt(trait);
            } catch (Exception e) {
                return 0xffffff;
            }
        }
        return 0xffffff;
    }

    @Override
    public void applyEffect(NBTTagCompound rootCompound, NBTTagCompound modifierTag) {
        ToolBuilder.addTrait(rootCompound, trait, color);
    }

    @Override
    public String getLocalizedName() {
        // 动态从配置读取自定义名称
        TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
        if (loc != null && loc.name != null && !loc.name.isEmpty()) {
            return loc.name;
        }
        return trait.getLocalizedName();
    }

    @Override
    public String getLocalizedDesc() {
        TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
        if (loc != null && loc.description != null && !loc.description.isEmpty()) {
            return loc.description;
        }
        return trait.getLocalizedDesc();
    }

    @Override
    public boolean hasTexturePerMaterial() {
        return false;
    }

    @Override
    public boolean canApplyCustom(ItemStack stack) throws TinkerGuiException {
        if (super.canApplyCustom(stack)) return true;
        if (Loader.isModLoaded("conarm")) {
            try {
                Class<?> tinkersArmorClass = Class.forName("c4.conarm.lib.tinkering.TinkersArmor");
                if (tinkersArmorClass.isInstance(stack.getItem())) return true;
            } catch (ClassNotFoundException ignored) {}
        }
        return false;
    }
}