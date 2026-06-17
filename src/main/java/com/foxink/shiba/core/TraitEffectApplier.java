package com.foxink.shiba.core;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ModifierToTraitEntry;
import com.foxink.shiba.config.ShibaConfig;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.fml.common.Loader;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.materials.Material;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.traits.ITrait;
import slimeknights.tconstruct.library.utils.TagUtil;
import slimeknights.tconstruct.library.utils.TinkerUtil;

import java.util.*;

public class TraitEffectApplier {

    private static final String SHIBA_TRAITS = "ShibaTraits";
    private static ItemStack savedCopyToCheck = null;

    public static void process(NBTTagCompound root, List<Material> materials) {
        if (root == null || materials == null) return;
        cleanupShibaTraits(root);

        ShibaConfig config = ConfigManager.get();
        if (config == null) return;

        // 合并工具+盔甲的 modifierToTrait
        Map<String, ModifierToTraitEntry> traitToEntry = new HashMap<>();
        if (config.modifierToTrait != null) {
            for (ModifierToTraitEntry entry : config.modifierToTrait) {
                if (entry.traitId != null && !entry.traitId.isEmpty())
                    traitToEntry.put(entry.traitId, entry);
            }
        }
        if (config.armorModifierToTrait != null) {
            for (ModifierToTraitEntry entry : config.armorModifierToTrait) {
                if (entry.traitId != null && !entry.traitId.isEmpty())
                    traitToEntry.put(entry.traitId, entry);
            }
        }
        if (traitToEntry.isEmpty()) return;

        Map<String, Integer> totalLevels = new HashMap<>();
        for (Material material : materials) {
            if (material == Material.UNKNOWN) continue;
            for (ITrait trait : material.getAllTraits()) {
                ModifierToTraitEntry e = traitToEntry.get(trait.getIdentifier());
                if (e != null)
                    totalLevels.merge(e.modifierId, e.level, Integer::sum);
            }
        }
        if (totalLevels.isEmpty()) return;

        NBTTagList baseModifiers = TagUtil.getBaseModifiersTagList(root);
        NBTTagList modifiersTag = TagUtil.getModifiersTagList(root);
        NBTTagList traitsList = TagUtil.getTraitsTagList(root);
        NBTTagList shibaMods = new NBTTagList();

        Set<String> existingTraits = new HashSet<>();
        for (int i = 0; i < traitsList.tagCount(); i++)
            existingTraits.add(traitsList.getStringTagAt(i));

        for (Map.Entry<String, Integer> entry : totalLevels.entrySet()) {
            String modifierId = entry.getKey();
            int totalLevel = entry.getValue();
            IModifier modifier = findModifier(modifierId);
            if (modifier == null || !(modifier instanceof Modifier)) continue;
            String actualId = modifier.getIdentifier();

            baseModifiers.appendTag(new NBTTagString(actualId));

            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("identifier", actualId);
            tag.setInteger("level", totalLevel);
            tag.setInteger("current", totalLevel);
            tag.setInteger("color", 16777215);
            tag.setBoolean("modifierUsed", true);
            tag.setBoolean("fromTrait", true);
            int idx = TinkerUtil.getIndexInList(modifiersTag, actualId);
            if (idx >= 0) modifiersTag.set(idx, tag);
            else modifiersTag.appendTag(tag);

            if (!existingTraits.contains(actualId)) {
                traitsList.appendTag(new NBTTagString(actualId));
                existingTraits.add(actualId);
            }
            for (String tid : traitToEntry.keySet()) {
                if (traitToEntry.get(tid).modifierId.equals(modifierId) && !existingTraits.contains(tid)) {
                    traitsList.appendTag(new NBTTagString(tid));
                    existingTraits.add(tid);
                }
            }

            NBTTagCompound effectTag = new NBTTagCompound();
            effectTag.setString("identifier", actualId);
            effectTag.setInteger("level", totalLevel);
            effectTag.setInteger("current", totalLevel);
            try { ((Modifier) modifier).applyEffect(root, effectTag); } catch (Exception e) {}

            NBTTagCompound st = new NBTTagCompound();
            st.setString("id", actualId);
            st.setInteger("level", totalLevel);
            shibaMods.appendTag(st);

            Shiba.logger.info("TraitEffectApplier: added '{}' (lvl={}) from material traits",
                    actualId, totalLevel);
        }

        root.setTag(SHIBA_TRAITS, shibaMods);
        TagUtil.setBaseModifiersTagList(root, baseModifiers);
        TagUtil.setModifiersTagList(root, modifiersTag);
        TagUtil.setTraitsTagList(root, traitsList);
    }

    private static void cleanupShibaTraits(NBTTagCompound root) {
        if (!root.hasKey(SHIBA_TRAITS)) return;
        NBTTagList shiba = root.getTagList(SHIBA_TRAITS, 10);
        if (shiba.tagCount() == 0) return;

        NBTTagList baseModifiers = TagUtil.getBaseModifiersTagList(root);
        NBTTagList modifiersTag = TagUtil.getModifiersTagList(root);
        NBTTagList traitsList = TagUtil.getTraitsTagList(root);
        NBTTagList newBase = new NBTTagList();

        Set<String> shibaIds = new HashSet<>();
        for (int i = 0; i < shiba.tagCount(); i++)
            shibaIds.add(shiba.getCompoundTagAt(i).getString("id"));

        for (int i = 0; i < baseModifiers.tagCount(); i++) {
            String id = baseModifiers.getStringTagAt(i);
            if (!shibaIds.contains(id))
                newBase.appendTag(baseModifiers.get(i));
        }

        NBTTagList newMods = new NBTTagList();
        for (int i = 0; i < modifiersTag.tagCount(); i++) {
            NBTTagCompound mt = modifiersTag.getCompoundTagAt(i);
            if (!shibaIds.contains(mt.getString("identifier")))
                newMods.appendTag(mt);
        }

        // 合并两个列表判断包装词条
        Set<String> wrapperTraitIds = new HashSet<>();
        ShibaConfig cfg = ConfigManager.get();
        if (cfg != null) {
            if (cfg.modifierToTrait != null)
                for (ModifierToTraitEntry e : cfg.modifierToTrait)
                    if (e.traitId != null) wrapperTraitIds.add(e.traitId);
            if (cfg.armorModifierToTrait != null)
                for (ModifierToTraitEntry e : cfg.armorModifierToTrait)
                    if (e.traitId != null) wrapperTraitIds.add(e.traitId);
        }

        NBTTagList newTraits = new NBTTagList();
        for (int i = 0; i < traitsList.tagCount(); i++) {
            String tid = traitsList.getStringTagAt(i);
            if (!wrapperTraitIds.contains(tid) && !shibaIds.contains(tid))
                newTraits.appendTag(traitsList.get(i));
        }

        TagUtil.setBaseModifiersTagList(root, newBase);
        TagUtil.setModifiersTagList(root, newMods);
        TagUtil.setTraitsTagList(root, newTraits);
        root.removeTag(SHIBA_TRAITS);
    }

    public static void saveCopyToCheck(ItemStack stack) { savedCopyToCheck = stack; }

    public static void filterTraitModifiers(ItemStack armorStack, NBTTagList modifiers) {
        if (savedCopyToCheck != null) {
            NBTTagCompound r = savedCopyToCheck.getTagCompound();
            if (r != null) {
                if (r.hasKey(SHIBA_TRAITS)) r.removeTag(SHIBA_TRAITS);
                NBTTagList modTag = TagUtil.getModifiersTagList(r);
                NBTTagList bm = TagUtil.getBaseModifiersTagList(r);
                Set<String> traitIds = new HashSet<>();
                for (int i = 0; i < modTag.tagCount(); i++) {
                    NBTTagCompound t = modTag.getCompoundTagAt(i);
                    if (t.getBoolean("fromTrait")) traitIds.add(t.getString("identifier"));
                }
                NBTTagList newBm = new NBTTagList();
                for (int i = 0; i < bm.tagCount(); i++)
                    if (!traitIds.contains(bm.getStringTagAt(i)))
                        newBm.appendTag(bm.get(i));
                TagUtil.setBaseModifiersTagList(r, newBm);
                savedCopyToCheck.setTagCompound(r);
            }
            savedCopyToCheck = null;
        }
        if (armorStack == null || modifiers == null) return;
        NBTTagCompound root = armorStack.getTagCompound();
        if (root == null) return;
        NBTTagList modTag = TagUtil.getModifiersTagList(root);
        for (int i = modifiers.tagCount() - 1; i >= 0; i--) {
            String id = modifiers.getStringTagAt(i);
            int idx = TinkerUtil.getIndexInList(modTag, id);
            if (idx >= 0 && modTag.getCompoundTagAt(idx).getBoolean("fromTrait"))
                modifiers.removeTag(i);
        }
    }

    private static IModifier findModifier(String modifierId) {
        IModifier mod = TinkerRegistry.getModifier(modifierId);
        if (mod != null) return mod;
        if (Loader.isModLoaded("conarm")) {
            try {
                Class<?> reg = Class.forName("c4.conarm.lib.ArmoryRegistry");
                java.lang.reflect.Method m = reg.getMethod("getArmorModifier", String.class);
                mod = (IModifier) m.invoke(null, modifierId);
                if (mod == null && !modifierId.endsWith("_armor"))
                    mod = (IModifier) m.invoke(null, modifierId + "_armor");
            } catch (Exception e) {}
        }
        return mod;
    }
}