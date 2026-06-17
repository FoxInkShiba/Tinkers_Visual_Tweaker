package com.foxink.shiba.tweaks;

import com.foxink.shiba.Shiba;
import com.foxink.shiba.config.ConfigManager;
import com.foxink.shiba.config.ShibaConfig;
import slimeknights.mantle.util.RecipeMatch;
import slimeknights.tconstruct.library.TinkerRegistry;
import slimeknights.tconstruct.library.modifiers.IModifier;
import slimeknights.tconstruct.library.modifiers.Modifier;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

public class ModifierRecipeInjector {

    private static Method addRecipeMatchMethod = null;
    private static Field itemsField = null;

    static {
        // 查找 addRecipeMatch 方法
        try {
            addRecipeMatchMethod = findAddRecipeMatchMethod(Modifier.class);
            if (addRecipeMatchMethod != null) {
                addRecipeMatchMethod.setAccessible(true);
                Shiba.logger.debug("Found addRecipeMatch method");
            }
        } catch (Exception e) {
            Shiba.logger.warn("Could not find addRecipeMatch method", e);
        }

        // 查找 items 字段
        try {
            itemsField = findItemsField(Modifier.class);
            if (itemsField != null) {
                itemsField.setAccessible(true);
                Shiba.logger.debug("Found items field");
            }
        } catch (Exception e) {
            Shiba.logger.warn("Could not find items field", e);
        }
    }

    private static Method findAddRecipeMatchMethod(Class<?> clazz) {
        for (Method m : clazz.getDeclaredMethods()) {
            if (m.getParameterCount() == 1 &&
                    m.getParameterTypes()[0] == RecipeMatch.class &&
                    m.getReturnType() == void.class) {
                return m;
            }
        }
        if (clazz.getSuperclass() != null && clazz.getSuperclass() != Object.class) {
            return findAddRecipeMatchMethod(clazz.getSuperclass());
        }
        return null;
    }

    private static Field findItemsField(Class<?> clazz) {
        for (Field f : clazz.getDeclaredFields()) {
            if (f.getType() == List.class) {
                String name = f.getName().toLowerCase();
                if (name.contains("items") || name.contains("recipe")) {
                    return f;
                }
            }
        }
        if (clazz.getSuperclass() != null && clazz.getSuperclass() != Object.class) {
            return findItemsField(clazz.getSuperclass());
        }
        return null;
    }

    private static void addRecipesViaMethod(Modifier modifier, List<RecipeMatch> matches) {
        if (addRecipeMatchMethod == null) return;
        try {
            for (RecipeMatch match : matches) {
                addRecipeMatchMethod.invoke(modifier, match);
            }
            Shiba.logger.debug("Added {} recipes via method for {}", matches.size(), modifier.getIdentifier());
        } catch (Exception e) {
            Shiba.logger.warn("Failed to add recipes via method for " + modifier.getIdentifier(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private static void addRecipesViaField(Modifier modifier, List<RecipeMatch> matches) {
        if (itemsField == null) return;
        try {
            List<RecipeMatch> items = (List<RecipeMatch>) itemsField.get(modifier);
            items.addAll(matches);
            Shiba.logger.debug("Added {} recipes via field for {}", matches.size(), modifier.getIdentifier());
        } catch (Exception e) {
            Shiba.logger.warn("Failed to add recipes via field for " + modifier.getIdentifier(), e);
        }
    }

    public static void applyRecipes() {
        Shiba.logger.info("========== Applying modifier recipes from config ==========");

        ShibaConfig config = ConfigManager.get();
        Map<String, List<String>> recipeStrings = config.modifierRecipes;

        if (recipeStrings == null || recipeStrings.isEmpty()) {
            Shiba.logger.info("No modifier recipes configured");
            return;
        }

        for (Map.Entry<String, List<String>> entry : recipeStrings.entrySet()) {
            String id = entry.getKey();
            List<String> recipeStrs = entry.getValue();

            IModifier modifier = TinkerRegistry.getModifier(id);
            if (modifier == null) {
                Shiba.logger.warn("Modifier {} not found", id);
                continue;
            }

            if (!(modifier instanceof Modifier)) {
                Shiba.logger.warn("Modifier {} is not a Modifier instance, cannot inject recipes", id);
                continue;
            }

            // 解析配方
            List<RecipeMatch> matches = new java.util.ArrayList<>();
            for (String recipeStr : recipeStrs) {
                RecipeMatch match = RecipeParser.parse(recipeStr);
                if (match != null) {
                    matches.add(match);
                } else {
                    Shiba.logger.warn("Failed to parse recipe: {} for modifier {}", recipeStr, id);
                }
            }

            if (matches.isEmpty()) {
                Shiba.logger.warn("No valid recipes for modifier {}", id);
                continue;
            }

            // 尝试注入
            boolean added = false;
            addRecipesViaMethod((Modifier) modifier, matches);
            if (addRecipeMatchMethod != null) added = true;

            if (!added && itemsField != null) {
                addRecipesViaField((Modifier) modifier, matches);
                added = true;
            }

            if (added) {
                Shiba.logger.info("Injected {} recipes for modifier {}", matches.size(), id);
            } else {
                Shiba.logger.error("Failed to inject recipes for modifier {}", id);
            }
        }

        Shiba.logger.info("========== Modifier recipes applied ==========");
    }
}