package com.foxink.shiba.event;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ModifierToTraitEntry;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import slimeknights.tconstruct.library.events.TinkerCraftingEvent;
import slimeknights.tconstruct.library.modifiers.TinkerGuiException;
import slimeknights.tconstruct.library.tools.ToolCore;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.ToolBuilder;

import java.util.HashSet;
import java.util.Set;

public class ToolUpdateHandler {

    @SubscribeEvent
    public void onToolModified(TinkerCraftingEvent.ToolModifyEvent event) {
        ItemStack tool = event.getItemStack();
        if (!(tool.getItem() instanceof ToolCore)) return;

        // 收集需要的词条（工具）
        Set<String> requiredTraits = new HashSet<>();
        for (ModifierToTraitEntry def : ConfigManager.get().modifierToTrait) {
            if (def.traitId != null && !def.traitId.isEmpty()) {
                requiredTraits.add(def.traitId);
            }
        }
        // 也收集盔甲词条（防止盔甲词条被误清理）
        for (ModifierToTraitEntry def : ConfigManager.get().armorModifierToTrait) {
            if (def.traitId != null && !def.traitId.isEmpty()) {
                requiredTraits.add(def.traitId);
            }
        }

        NBTTagList traitsTag = TagUtil.getTraitsTagList(tool);
        Set<String> existingTraits = new HashSet<>();
        for (int i = 0; i < traitsTag.tagCount(); i++) {
            existingTraits.add(traitsTag.getStringTagAt(i));
        }

        boolean changed = false;

        // 移除不再需要的词条
        for (int i = 0; i < traitsTag.tagCount(); i++) {
            String tid = traitsTag.getStringTagAt(i);
            if (tid.startsWith("shiba_") && !requiredTraits.contains(tid)) {
                traitsTag.removeTag(i);
                i--;
                changed = true;
            }
        }

        // 添加缺失的词条
        for (String tid : requiredTraits) {
            if (!existingTraits.contains(tid)) {
                traitsTag.appendTag(new NBTTagString(tid));
                changed = true;
                Shiba.logger.debug("Added trait {} to tool", tid);
            }
        }

        if (changed) {
            TagUtil.setTraitsTagList(tool, traitsTag);
            try {
                ToolBuilder.rebuildTool(TagUtil.getTagSafe(tool), (ToolCore) tool.getItem());
                tool.setTagCompound(TagUtil.getTagSafe(tool));
                Shiba.logger.info("Synced traits for tool");
            } catch (TinkerGuiException e) {
                Shiba.logger.error("Failed to rebuild tool after trait sync", e);
            }
        }
    }
}