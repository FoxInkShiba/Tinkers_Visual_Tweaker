package com.foxink.shiba.util;

import com.foxink.shiba.Shiba;
import net.minecraft.util.text.translation.I18n;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class MaterialLanguageManager {
    private static final File LANG_FILE = new File("config/shiba/materials.lang");
    private static Map<String, String> customNames = new HashMap<>();

    public static void load() {
        customNames.clear();
        if (!LANG_FILE.exists()) {
            createDefault();
        }
        try (BufferedReader reader = new BufferedReader(new FileReader(LANG_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("=", 2);
                if (parts.length == 2) {
                    String key = parts[0].trim();
                    String value = parts[1].trim();
                    if (key.startsWith("material.") && key.endsWith(".name")) {
                        String materialId = key.substring(9, key.length() - 5);
                        customNames.put(materialId, value);
                    }
                }
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to load materials.lang", e);
        }
    }

    private static void createDefault() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LANG_FILE))) {
            writer.write("# 自定义材料名称");
            writer.newLine();
            writer.write("# 格式: material.<材料ID>.name=显示名称");
            writer.newLine();
        } catch (IOException e) {
            Shiba.logger.error("Failed to create default materials.lang", e);
        }
    }

    public static void saveEntry(String materialId, String name) {
        // 读取现有文件
        Map<String, String> allNames = new HashMap<>();
        if (LANG_FILE.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(LANG_FILE))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] parts = line.split("=", 2);
                    if (parts.length == 2) {
                        String key = parts[0].trim();
                        String value = parts[1].trim();
                        if (key.startsWith("material.") && key.endsWith(".name")) {
                            allNames.put(key.substring(9, key.length() - 5), value);
                        }
                    }
                }
            } catch (IOException e) {
                Shiba.logger.error("Failed to read materials.lang for saving", e);
            }
        }

        if (name != null && !name.isEmpty()) {
            allNames.put(materialId, name);
        } else {
            allNames.remove(materialId);
        }

        // 写回文件
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LANG_FILE))) {
            writer.write("# 自定义材料名称");
            writer.newLine();
            writer.write("# 格式: material.<材料ID>.name=显示名称");
            writer.newLine();
            for (Map.Entry<String, String> e : allNames.entrySet()) {
                writer.write("material." + e.getKey() + ".name=" + e.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to save materials.lang", e);
        }

        // 更新配置文件的 customMaterialNames 作为后备
        com.foxink.shiba.config.ConfigManager.get().customMaterialNames.put(materialId, name);
        com.foxink.shiba.config.ConfigManager.save();

        load(); // 重新加载内存
    }

    public static String getLocalizedName(String materialId) {
        if (customNames.containsKey(materialId)) {
            return customNames.get(materialId);
        }
        // 尝试从配置文件获取
        String cfgName = com.foxink.shiba.config.ConfigManager.get().customMaterialNames.get(materialId);
        if (cfgName != null && !cfgName.isEmpty()) return cfgName;
        // 最后尝试原版语言文件
        String langKey = "material." + materialId + ".name";
        if (I18n.canTranslate(langKey)) {
            return I18n.translateToLocal(langKey);
        }
        return materialId; // fallback
    }
}