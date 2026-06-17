package com.foxink.shiba.modifier;

import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.TraitLocalization;
import net.minecraft.nbt.NBTTagCompound;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class ArmorModifierWrapperTrait extends AbstractTrait implements IArmorWrapperTrait {
    private final String modifierId;
    private final int level;

    public ArmorModifierWrapperTrait(String identifier, int color, String modifierId, int level) {
        super(identifier, color);
        this.modifierId = modifierId;
        this.level = level;
    }

    public String getWrappedModifierId() { return modifierId; }
    public int getLevel() { return level; }

    private String stripArmorSuffix(String id) {
        String result = id;
        while (result.endsWith("_armor")) {
            result = result.substring(0, result.length() - 6);
        }
        return result;
    }

    @Override
    public void applyEffect(NBTTagCompound rootCompound, NBTTagCompound modifierTag) {
        String actualId = stripArmorSuffix(modifierId);
        modifierTag.setString("modifierId", actualId);
        modifierTag.setInteger("level", level);
        modifierTag.setInteger("current", level);
    }

    @Override
    public String getLocalizedName() {
        TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
        if (loc != null && loc.name != null && !loc.name.isEmpty()) return loc.name;
        return getIdentifier();
    }

    @Override
    public String getLocalizedDesc() {
        TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
        if (loc != null && loc.description != null && !loc.description.isEmpty()) return loc.description;
        return "";
    }
}