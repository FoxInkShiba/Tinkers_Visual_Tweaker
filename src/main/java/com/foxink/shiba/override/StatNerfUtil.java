package com.foxink.shiba.override;

import com.foxink.shiba.config.GlobalNerf;

public final class StatNerfUtil {
    private StatNerfUtil() {}

    public static int apply(int original, int percent, boolean hardcore) {
        if (percent == 100) return original;
        float scaled = original * percent / 100f;
        if (hardcore && original < 0) {
            if (percent < 100) scaled += original;
            else if (percent > 100) scaled -= original;
        }
        return Math.round(scaled);
    }

    public static float apply(float original, int percent, boolean hardcore) {
        if (percent == 100) return original;
        float scaled = original * percent / 100f;
        if (hardcore && original < 0) {
            if (percent < 100) scaled += original;
            else if (percent > 100) scaled -= original;
        }
        return scaled;
    }

    public static int nerfDurability(GlobalNerf cfg, int value) {
        return apply(value, cfg.durability, cfg.hardcore);
    }

    public static float nerfMiningSpeed(GlobalNerf cfg, float value) {
        return apply(value, cfg.miningSpeed, cfg.hardcore);
    }

    public static float nerfAttack(GlobalNerf cfg, float value) {
        return apply(value, cfg.attack, cfg.hardcore);
    }

    public static float nerfDrawSpeed(GlobalNerf cfg, float value) {
        return apply(value, cfg.drawSpeed, cfg.hardcore);
    }

    public static float nerfRange(GlobalNerf cfg, float value) {
        return apply(value, cfg.range, cfg.hardcore);
    }

    public static float nerfBonusDamage(GlobalNerf cfg, float value) {
        return apply(value, cfg.bonusDamage, cfg.hardcore);
    }

    public static float nerfArmorDurability(GlobalNerf cfg, float value) {
        return apply(value, cfg.armorDurability, cfg.hardcore);
    }

    public static float nerfArmorDefense(GlobalNerf cfg, float value) {
        return apply(value, cfg.armorDefense, cfg.hardcore);
    }

    public static float nerfArmorToughness(GlobalNerf cfg, float value) {
        return apply(value, cfg.armorToughness, cfg.hardcore);
    }

    public static float nerfArmorModifier(GlobalNerf cfg, float value) {
        return apply(value, cfg.armorModifier, cfg.hardcore);
    }

    // ========== 悠悠球 ==========

    public static int nerfYoyoDurability(GlobalNerf cfg, int value) {
        return apply(value, cfg.yoyoDurability, cfg.hardcore);
    }

    public static float nerfYoyoAttack(GlobalNerf cfg, float value) {
        return apply(value, cfg.yoyoAttack, cfg.hardcore);
    }

    public static float nerfYoyoWeight(GlobalNerf cfg, float value) {
        return apply(value, cfg.yoyoWeight, cfg.hardcore);
    }

    public static float nerfYoyoModifier(GlobalNerf cfg, float value) {
        return apply(value, cfg.yoyoModifier, cfg.hardcore);
    }

    public static float nerfYoyoSpeed(GlobalNerf cfg, float value) {
        return apply(value, cfg.yoyoSpeed, cfg.hardcore);
    }

    public static float nerfYoyoRange(GlobalNerf cfg, float value) {
        return apply(value, cfg.yoyoRange, cfg.hardcore);
    }
}