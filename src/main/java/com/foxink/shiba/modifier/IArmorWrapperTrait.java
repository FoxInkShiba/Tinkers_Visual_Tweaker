package com.foxink.shiba.modifier;

/**
 * 标记接口，用于标识由 ModifierWrapperTrait 创建的包装词条。
 * 盔甲侧通过此接口快速识别并获取被包装的原始修饰符 ID。
 */
public interface IArmorWrapperTrait {
    String getWrappedModifierId();
}