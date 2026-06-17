    package com.foxink.shiba.modifier;

    import com.foxink.shiba.config.ConfigManager;
    import com.foxink.shiba.config.TraitLocalization;
    import net.minecraft.nbt.NBTTagCompound;
    import net.minecraftforge.fml.common.Loader;
    import slimeknights.tconstruct.library.TinkerRegistry;
    import slimeknights.tconstruct.library.modifiers.IModifier;
    import slimeknights.tconstruct.library.modifiers.Modifier;
    import slimeknights.tconstruct.library.traits.AbstractTrait;

    /**
     * 用于将 Modifier 包装成 ITrait，供工具材料使用。
     * 同时实现 IArmorWrapperTrait 标记接口，便于盔甲侧识别并注入原 Modifier。
     */
    public class ModifierWrapperTrait extends AbstractTrait implements IArmorWrapperTrait {
        private final String modifierId;
        private final int level;

        public ModifierWrapperTrait(String identifier, int color, String modifierId, int level) {
            super(identifier, color);
            this.modifierId = modifierId;
            this.level = level;
        }

        public String getWrappedModifierId() {
            return modifierId;
        }
        public int getLevel() { return level; }

        /**
         * 递归去掉 _armor 后缀，直到得到基础 ID
         * 例如: "resistant_armor" -> "resistant"
         *      "reinforced_armor_armor" -> "reinforced"
         *      "reinforced" -> "reinforced"
         */
        private String stripArmorSuffix(String id) {
            String result = id;
            while (result.endsWith("_armor")) {
                result = result.substring(0, result.length() - 6);
            }
            return result;
        }

        /**
         * 查找修饰符，优先查找原 ID，失败则递归去掉后缀后查找
         */
        private IModifier findModifier(String id) {
            // 1. 先从 TinkerRegistry 查找
            IModifier modifier = TinkerRegistry.getModifier(id);
            if (modifier != null) return modifier;

            // 2. 如果 ConArm 已加载，从 ArmoryRegistry 查找
            if (Loader.isModLoaded("conarm")) {
                try {
                    Class<?> armoryRegistryClass = Class.forName("c4.conarm.lib.ArmoryRegistry");
                    java.lang.reflect.Method getArmorModifier = armoryRegistryClass.getMethod("getArmorModifier", String.class);

                    // 先尝试原 ID
                    modifier = (IModifier) getArmorModifier.invoke(null, id);
                    if (modifier != null) return modifier;

                    // 递归去掉 _armor 后缀后尝试
                    String stripped = stripArmorSuffix(id);
                    if (!stripped.equals(id)) {
                        modifier = (IModifier) getArmorModifier.invoke(null, stripped);
                        if (modifier != null) return modifier;
                    }
                } catch (Exception e) {
                    // 忽略
                }
            }
            return null;
        }

        @Override
        public void applyEffect(NBTTagCompound rootCompound, NBTTagCompound modifierTag) {
            IModifier modifier = findModifier(modifierId);
            if (modifier == null || !(modifier instanceof Modifier)) return;

            // 获取解析后的实际 ID（例如 "resistant" 而不是 "resistant_armor"）
            String actualModifierId = modifier.getIdentifier();

            NBTTagCompound tag = new NBTTagCompound();
            tag.setString("identifier", actualModifierId);  // 使用实际 ID
            tag.setInteger("level", level);
            tag.setInteger("current", level * 64);
            ((Modifier) modifier).applyEffect(rootCompound, tag);
        }

        @Override
        public String getLocalizedName() {
            TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
            if (loc != null && loc.name != null && !loc.name.isEmpty()) return loc.name;
            IModifier modifier = findModifier(modifierId);
            if (modifier != null) {
                String name = modifier.getLocalizedName();
                if (name != null && !name.isEmpty()) return name;
            }
            return getIdentifier();
        }

        @Override
        public String getLocalizedDesc() {
            TraitLocalization loc = ConfigManager.get().customTraitLocalizations.get(getIdentifier());
            if (loc != null && loc.description != null && !loc.description.isEmpty()) return loc.description;
            IModifier modifier = findModifier(modifierId);
            if (modifier != null) {
                String desc = modifier.getLocalizedDesc();
                if (desc != null && !desc.isEmpty()) return desc;
            }
            return "";
        }
    }