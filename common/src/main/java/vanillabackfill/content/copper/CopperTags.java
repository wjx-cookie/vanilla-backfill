package vanillabackfill.content.copper;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/** 26.4 data tags the copper-golem card consumes, injected verbatim. */
public final class CopperTags {
    private CopperTags() {}

    /** 26.4 tags/item/shearable_from_copper_golem.json: [minecraft:poppy]. */
    public static final TagKey<Item> SHEARABLE_FROM_COPPER_GOLEM = TagKey.create(
            Registries.ITEM, vanillabackfill.content.CopperAge.vanilla("shearable_from_copper_golem"));
}
