package vanillabackfill;

import java.util.List;
import java.util.Set;

/**
 * Recipe semantics from world/item/crafting/*.txt. 1.21.1 keeps its
 * RecipeSerializer interface and 24 static constants untouched; the new 26.4
 * recipe kinds and property sets live here as mod-owned descriptors.
 */
public final class RecipeSemantics {

    /** Spec heading says 24 constants; its itemised list has 23, all reproduced here. */
    public static final List<String> SERIALIZERS_1_21_1 = List.of(
            "crafting_shaped", "crafting_shapeless", "crafting_special_armordye",
            "crafting_special_bookcloning", "crafting_special_mapcloning",
            "crafting_special_mapextending", "crafting_special_firework_rocket",
            "crafting_special_firework_star", "crafting_special_firework_star_fade",
            "crafting_special_tippedarrow", "crafting_special_bannerduplicate",
            "crafting_special_shielddecoration", "crafting_special_shulkerboxcoloring",
            "crafting_special_suspiciousstew", "crafting_special_repairitem",
            "smelting", "blasting", "smoking", "campfire_cooking", "stonecutting",
            "smithing_transform", "smithing_trim", "crafting_decorated_pot");

    /** Smelting-family cook times in ticks. */
    public static final List<int[]> COOK_TIMES = List.of(
            new int[] {200, 0}, new int[] {100, 1}, new int[] {100, 2}, new int[] {100, 3});

    /** 10 recipe property set keys. */
    public static final List<String> PROPERTY_SETS = List.of(
            "smithing_base", "smithing_template", "smithing_addition",
            "furnace_input", "blast_furnace_input", "smoker_input", "campfire_input",
            "brewing_input", "brewing_reagent", "brewing_container");

    /** Recipe kinds introduced by 26.4 that must be implemented positively. */
    public static final Set<String> NEW_RECIPE_KINDS = Set.of(
            "brewing", "dye", "imbue", "transmute", "selectable");

    // TransmuteRecipe.txt
    public static final int TRANSMUTE_MIN_MATERIAL = 1;
    public static final int TRANSMUTE_MAX_MATERIAL = 8;

    private RecipeSemantics() {}

    /** RecipePropertySet.test: compare the item registry reference, not the stack. */
    public static boolean propertySetTest(Set<String> itemRefs, String itemRef) {
        return itemRefs.contains(itemRef);
    }

    /** TransmuteRecipe: material count range is validated at load time. */
    public static boolean transmuteRangeValid(int min, int max) {
        return min >= TRANSMUTE_MIN_MATERIAL && max <= TRANSMUTE_MAX_MATERIAL && min <= max;
    }

    /** TransmuteRecipe.computeResultSize. */
    public static int transmuteResultSize(int materialCount, int resultCount, boolean addMaterialCount) {
        return addMaterialCount ? materialCount + resultCount : resultCount;
    }

    /** TransmuteRecipe.matches: one input slot plus materialCount ingredients. */
    public static boolean transmuteIngredientCountValid(int ingredients, int minMaterial, int maxMaterial) {
        return ingredients >= minMaterial + 1 && ingredients <= maxMaterial + 1;
    }

    /** DyeRecipe.matches: exactly one target, all others must be valid dyes. */
    public static boolean dyeRecipeMatches(int ingredientCount, boolean hasTarget,
            boolean hasDye, boolean allOthersValidDyes) {
        return ingredientCount >= 2 && hasTarget && hasDye && allOthersValidDyes;
    }

    /** BrewingRecipe: not placeable, special, no toast, misc crafting category. */
    public static boolean brewingPlaceable() {
        return false;
    }

    public static boolean brewingSpecial() {
        return true;
    }

    public static boolean brewingNotification() {
        return false;
    }

    public static String brewingBookCategory() {
        return "crafting_misc";
    }

    /** BrewingRecipe.matches: two slots tested separately, world unused. */
    public static boolean brewingMatches(boolean inputMatches, boolean reagentMatches) {
        return inputMatches && reagentMatches;
    }
}
