package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import slimeknights.mantle.util.RecipeMatch;

import javax.annotation.Nullable;

public final class RecipeParser {
    private RecipeParser() {}

    @Nullable
    public static RecipeMatch parse(String str) {
        try {
            String[] parts = str.split("=");
            int value = 1;
            String itemPart = parts[0];
            if (parts.length > 1) {
                try {
                    value = Integer.parseInt(parts[1]);
                    if (value <= 0) value = 1;
                } catch (NumberFormatException e) {
                    Shiba.logger.warn("Invalid recipe value in: " + str + ", using 1");
                    value = 1;
                }
            }

            String[] countSplit = itemPart.split("\\*");
            String itemId = countSplit[0];
            int count = 1;
            if (countSplit.length > 1) {
                try {
                    count = Integer.parseInt(countSplit[1]);
                    if (count <= 0) count = 1;
                } catch (NumberFormatException e) {
                    Shiba.logger.warn("Invalid recipe count in: " + str + ", using 1");
                    count = 1;
                }
            }

            // OreDict 支持
            if (itemId.startsWith("oredict:")) {
                String ore = itemId.substring(8);
                return new RecipeMatch.Oredict(ore, count, value);
            }

            // 普通物品
            if (itemId.startsWith("item:")) {
                itemId = itemId.substring(5);
            }
            Item item = Item.REGISTRY.getObject(new ResourceLocation(itemId));
            if (item == null) {
                Shiba.logger.warn("Unknown item in recipe: " + itemId);
                return null;
            }
            return new RecipeMatch.Item(new ItemStack(item, count), count, value);
        } catch (Exception e) {
            Shiba.logger.error("Failed to parse recipe string: " + str, e);
            return null;
        }
    }
}