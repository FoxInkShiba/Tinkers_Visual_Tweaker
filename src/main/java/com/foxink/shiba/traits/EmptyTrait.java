package com.foxink.shiba.traits;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.client.resources.I18n;
import slimeknights.tconstruct.library.traits.AbstractTrait;

public class EmptyTrait extends AbstractTrait {

    public static final EmptyTrait INSTANCE = new EmptyTrait();

    public EmptyTrait() {
        super("shiba_empty", 0x888888);
    }

    // 只保留确实存在的方法
    @Override
    public void onUpdate(ItemStack tool, World world, Entity entity, int itemSlot, boolean isSelected) {}

    @Override
    public void onArmorTick(ItemStack tool, World world, EntityPlayer player) {}

    @Override
    public String getLocalizedName() {
        return I18n.format("shiba.trait.empty");
    }

    @Override
    public String getLocalizedDesc() {
        return I18n.format("shiba.trait.empty.desc");
    }
}