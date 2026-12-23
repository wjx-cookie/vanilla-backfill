package vanillabackfill.content.extras;

import java.util.LinkedHashSet;
import java.util.Set;

/** Identity-layer ids landed in this batch of cards.
 *
 *  cushion (杨木与斑驳森林): 26.4 Items.CUSHION is a ColorCollection of
 *  16 <dye>_cushion ids; CushionItem uses stacksTo(16) and a CUSHION_COLOR
 *  component that 1.21.1 has no carrier for, so only the item identity,
 *  exact 26.4 assets, recipes and recipe-book advancements land here.
 *
 *  sulfur_cube_spawn_egg (硫黄与洞穴): 26.4 Items.SULFUR_CUBE_SPAWN_EGG is
 *  a SpawnEggItem for EntityTypes.SULFUR_CUBE; 1.21.1 has neither the entity
 *  type nor the component, so only the item identity and exact 26.4 assets
 *  land here. docs/known_diffs.md records both behaviour gaps. */
public final class ExtrasIds {
    private ExtrasIds() {}

    private static final String[] COLORS = {
        "white", "orange", "magenta", "light_blue", "yellow", "lime",
        "pink", "gray", "light_gray", "cyan", "purple", "blue",
        "brown", "green", "red", "black"};

    /** 26.4 ColorCollection / DyeColor order, exact. */
    public static Set<String> cushionIds() {
        Set<String> out = new LinkedHashSet<>();
        for (String c : COLORS) out.add(c + "_cushion");
        return out;
    }

    /** Explicit literals, because inject_assets.group_ids() reads this
     *  method body to select exact 26.4 asset/data channels. */
    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "white_cushion", "orange_cushion", "magenta_cushion",
            "light_blue_cushion", "yellow_cushion", "lime_cushion",
            "pink_cushion", "gray_cushion", "light_gray_cushion",
            "cyan_cushion", "purple_cushion", "blue_cushion",
            "brown_cushion", "green_cushion", "red_cushion", "black_cushion",
            "sulfur_cube_spawn_egg"
        ));
    }
}
