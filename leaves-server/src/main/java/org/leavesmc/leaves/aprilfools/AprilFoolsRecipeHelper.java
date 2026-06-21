package org.leavesmc.leaves.aprilfools;

public final class AprilFoolsRecipeHelper {

    private AprilFoolsRecipeHelper() {
    }

    public static void reloadRecipes() {
        // Recipes are injected directly through NMS RecipeManager to avoid Bukkit's
        // custom item mapping limitations with aprilfools registry entries.
    }
}
