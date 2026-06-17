package com.foxink.shiba.util;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import com.foxink.shiba.config.TraitLocalization;
import net.minecraft.util.text.translation.I18n;

import java.io.*;
import java.util.HashMap;
import java.util.Map;

public class TraitLanguageManager {
    private static final File LANG_FILE = new File("config/shiba/traits.lang");
    private static Map<String, String> customNames = new HashMap<>();
    private static Map<String, String> customDescs = new HashMap<>();

    public static void load() {
        customNames.clear();
        customDescs.clear();

        // 1. 从 traits.lang 文件加载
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
                    if (key.startsWith("trait.") && key.endsWith(".name")) {
                        customNames.put(key.substring(6, key.length() - 5), value);
                    } else if (key.startsWith("trait.") && key.endsWith(".desc")) {
                        customDescs.put(key.substring(6, key.length() - 5), value);
                    }
                }
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to load traits.lang", e);
        }

        // 2. 从配置文件加载（覆盖文件中的值）
        ShibaConfig config = ConfigManager.get();
        if (config.customTraitLocalizations != null) {
            for (Map.Entry<String, TraitLocalization> entry : config.customTraitLocalizations.entrySet()) {
                String traitId = entry.getKey();
                TraitLocalization loc = entry.getValue();
                if (loc.name != null && !loc.name.isEmpty()) {
                    customNames.put(traitId, loc.name);
                }
                if (loc.description != null && !loc.description.isEmpty()) {
                    customDescs.put(traitId, loc.description);
                }
            }
        }
    }

    private static void createDefault() {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LANG_FILE))) {
            writer.write("# 自定义词条名称和描述");
            writer.newLine();
            writer.write("# 格式: trait.<词条ID>.name=显示名称");
            writer.newLine();
            writer.write("#       trait.<词条ID>.desc=描述");
            writer.newLine();
            writer.write("trait.shiba_haste_trait.name=超级急速");
            writer.newLine();
            writer.write("trait.shiba_haste_trait.desc=增加挖掘速度和攻击速度");
            writer.newLine();
            writer.write("trait.shiba_sharp_trait.name=超级锋利");
            writer.newLine();
            writer.write("trait.shiba_sharp_trait.desc=增加攻击伤害");
            writer.newLine();
        } catch (IOException e) {
            Shiba.logger.error("Failed to create default traits.lang", e);
        }
    }

    public static void saveEntry(String traitId, String name, String desc) {
        // 先读取现有文件内容
        Map<String, String> fileNames = new HashMap<>();
        Map<String, String> fileDescs = new HashMap<>();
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
                        if (key.startsWith("trait.") && key.endsWith(".name")) {
                            fileNames.put(key.substring(6, key.length() - 5), value);
                        } else if (key.startsWith("trait.") && key.endsWith(".desc")) {
                            fileDescs.put(key.substring(6, key.length() - 5), value);
                        }
                    }
                }
            } catch (IOException e) {
                Shiba.logger.error("Failed to read traits.lang for saving", e);
            }
        }

        // 更新对应条目
        if (name != null && !name.isEmpty()) {
            fileNames.put(traitId, name);
        }
        if (desc != null && !desc.isEmpty()) {
            fileDescs.put(traitId, desc);
        }

        // 写回文件
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(LANG_FILE))) {
            writer.write("# 自定义词条名称和描述");
            writer.newLine();
            writer.write("# 格式: trait.<词条ID>.name=显示名称");
            writer.newLine();
            writer.write("#       trait.<词条ID>.desc=描述");
            writer.newLine();
            for (Map.Entry<String, String> e : fileNames.entrySet()) {
                writer.write("trait." + e.getKey() + ".name=" + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, String> e : fileDescs.entrySet()) {
                writer.write("trait." + e.getKey() + ".desc=" + e.getValue());
                writer.newLine();
            }
        } catch (IOException e) {
            Shiba.logger.error("Failed to save traits.lang", e);
        }

        // 同时更新配置文件中的 customTraitLocalizations
        ShibaConfig config = ConfigManager.get();
        TraitLocalization loc = config.customTraitLocalizations.get(traitId);
        if (loc == null) {
            loc = new TraitLocalization();
            config.customTraitLocalizations.put(traitId, loc);
        }
        if (name != null && !name.isEmpty()) loc.name = name;
        if (desc != null && !desc.isEmpty()) loc.description = desc;
        ConfigManager.save();

        // 重新加载内存中的映射
        load();
    }

    public static String getLocalizedName(String traitId) {
        if (customNames.containsKey(traitId)) return customNames.get(traitId);
        return I18n.translateToLocal("trait." + traitId + ".name");
    }

    public static String getLocalizedDesc(String traitId) {
        if (customDescs.containsKey(traitId)) return customDescs.get(traitId);
        return I18n.translateToLocal("trait." + traitId + ".desc");
    }
}