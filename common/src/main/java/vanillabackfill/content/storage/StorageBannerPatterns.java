package vanillabackfill.content.storage;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * Cards banner_pattern_field_masoned / banner_pattern_bordure_indented.
 *
 * Verified against 26.4 Items.java: the two items do NOT add new banner
 * patterns. They are stacks-to-1 items whose PROVIDES_BANNER_PATTERNS
 * component points at tags/banner_pattern/pattern_item/<name>, and those tags
 * contain existing patterns (minecraft:bricks / minecraft:border). 1.21.1
 * BannerPatternItem carries the same tag directly, so the normal mod-side
 * equivalent is a BannerPatternItem with a TagKey in the vanilla namespace.
 * The tag JSON, recipe, advancement recipe, item model and texture come from
 * the injected asset layer, not from this repository.
 */
public final class StorageBannerPatterns {
    private StorageBannerPatterns() {}

    public static final TagKey<BannerPattern> PATTERN_ITEM_FIELD_MASONED =
            TagKey.create(Registries.BANNER_PATTERN,
                    vanillabackfill.content.StorageBasics.vanilla("pattern_item/field_masoned"));
    public static final TagKey<BannerPattern> PATTERN_ITEM_BORDURE_INDENTED =
            TagKey.create(Registries.BANNER_PATTERN,
                    vanillabackfill.content.StorageBasics.vanilla("pattern_item/bordure_indented"));

    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        register("field_masoned_banner_pattern", new BannerPatternItem(PATTERN_ITEM_FIELD_MASONED, new Item.Properties().stacksTo(1)));
        register("bordure_indented_banner_pattern", new BannerPatternItem(PATTERN_ITEM_BORDURE_INDENTED, new Item.Properties().stacksTo(1)));
        registered = true;
    }

    private static void register(String id, Item item) {
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.StorageBasics.vanilla(id), item));
    }

    /** Kept in register("...") form for the injector's landed-id reader. */
    public static String[] ids() {
        return new String[]{"field_masoned_banner_pattern", "bordure_indented_banner_pattern"};
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}
