package org.leavesmc.leaves.util;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LightBlock;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.jetbrains.annotations.NotNull;
import org.leavesmc.leaves.LeavesConfig;

import java.util.ArrayList;
import java.util.List;

public final class IllegalItemRecipeHelper {

    private static final String KEY_PREFIX = "illegal_item_recipe_";

    private IllegalItemRecipeHelper() {
    }

    public static void reloadRecipes() {
        clearRecipes();
        if (!LeavesConfig.modify.illegalItemRecipes.enable) {
            return;
        }

        if (LeavesConfig.modify.illegalItemRecipes.reinforcedDeepslate) {
            addRecipe(
                "reinforced_deepslate",
                new org.bukkit.inventory.ItemStack(Material.REINFORCED_DEEPSLATE),
                "ABA",
                "BCB",
                "ABA",
                'A', Material.SANDSTONE,
                'B', Material.DEEPSLATE,
                'C', Material.NETHERITE_INGOT
            );
        }

        if (LeavesConfig.modify.illegalItemRecipes.bedrock) {
            addRecipe(
                "bedrock",
                new org.bukkit.inventory.ItemStack(Material.BEDROCK),
                "AAA",
                "ABA",
                "AAA",
                'A', Material.DEEPSLATE,
                'B', Material.REINFORCED_DEEPSLATE
            );
        }

        if (LeavesConfig.modify.illegalItemRecipes.barrier) {
            addRecipe(
                "barrier",
                new org.bukkit.inventory.ItemStack(Material.BARRIER),
                "A  ",
                "   ",
                "   ",
                'A', Material.BEDROCK
            );
        }

        if (LeavesConfig.modify.illegalItemRecipes.endPortalFrame) {
            addRecipe(
                "end_portal_frame",
                new org.bukkit.inventory.ItemStack(Material.END_PORTAL_FRAME, 3),
                "   ",
                "ABA",
                "CDE",
                'A', Material.SCULK_CATALYST,
                'B', Material.REINFORCED_DEEPSLATE,
                'C', Material.END_STONE,
                'D', Material.END_STONE,
                'E', Material.END_STONE
            );
        }

        if (LeavesConfig.modify.illegalItemRecipes.light15) {
            addRecipe(
                "light_15",
                CraftItemStack.asCraftMirror(LightBlock.setLightOnStack(new ItemStack(Items.LIGHT), 15)),
                " A ",
                " B ",
                "   ",
                'A', Material.TORCH,
                'B', Material.GLASS_BOTTLE
            );
        }

        if (LeavesConfig.modify.illegalItemRecipes.lightLower) {
            for (int level = 14; level >= 1; level--) {
                addRecipe(
                    "light_" + level,
                    CraftItemStack.asCraftMirror(LightBlock.setLightOnStack(new ItemStack(Items.LIGHT), level)),
                    " AB",
                    "   ",
                    "   ",
                    'A', new RecipeChoice.ExactChoice(CraftItemStack.asCraftMirror(LightBlock.setLightOnStack(new ItemStack(Items.LIGHT), level + 1))),
                    'B', Material.GLASS_PANE
                );
            }
        }
    }

    private static void clearRecipes() {
        for (String key : recipeKeys()) {
            NamespacedKey namespacedKey = new NamespacedKey("leaves", KEY_PREFIX + key);
            if (Bukkit.getRecipe(namespacedKey) != null) {
                Bukkit.removeRecipe(namespacedKey);
            }
        }
    }

    private static @NotNull List<String> recipeKeys() {
        List<String> keys = new ArrayList<>();
        keys.add("reinforced_deepslate");
        keys.add("bedrock");
        keys.add("barrier");
        keys.add("end_portal_frame");
        keys.add("light_15");
        for (int level = 14; level >= 1; level--) {
            keys.add("light_" + level);
        }
        return keys;
    }

    private static void addRecipe(String key, org.bukkit.inventory.ItemStack result, String row1, String row2, String row3, Object... mappings) {
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey("leaves", KEY_PREFIX + key), result);
        recipe.shape(row1, row2, row3);
        recipe.setCategory(CraftingBookCategory.MISC);
        for (int i = 0; i < mappings.length; i += 2) {
            char symbol = (Character) mappings[i];
            Object ingredient = mappings[i + 1];
            if (ingredient instanceof Material material) {
                recipe.setIngredient(symbol, material);
            } else if (ingredient instanceof RecipeChoice.ExactChoice exactChoice) {
                recipe.setIngredient(symbol, exactChoice);
            } else if (ingredient instanceof RecipeChoice.MaterialChoice materialChoice) {
                recipe.setIngredient(symbol, materialChoice);
            }
        }
        Bukkit.addRecipe(recipe, true);
    }
}
