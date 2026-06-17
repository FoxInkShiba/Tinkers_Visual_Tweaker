package com.foxink.shiba.util;

public class NumberUtils {
    /**
     * 安全解析为 double，支持 "5", "5.0", "0.2", "1,5"
     */
    public static double parseDoubleSafe(String str, double defaultValue) {
        if (str == null || str.equals("d")) return defaultValue;
        String normalized = str.trim().replace(',', '.');
        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * 解析为整数，向上取整 (ceil)
     * 用于耐久度、等级、弹药数量等必须为整数的字段
     */
    public static int parseIntCeil(String str, int defaultValue) {
        double d = parseDoubleSafe(str, defaultValue);
        return (int) Math.ceil(d);
    }
}