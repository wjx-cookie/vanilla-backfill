package vanillabackfill.content.palegarden;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** 26.4 tag ids that 1.21.1 lacks; data files are supplied by the injector. */
public final class PaleGardenTags {
    public static final TagKey<Item> GAZE_DISGUISE_EQUIPMENT =
            TagKey.create(Registries.ITEM, vanillabackfill.content.PaleGarden.vanilla("gaze_disguise_equipment"));
    public static final TagKey<Block> PALE_OAK_LOGS =
            TagKey.create(Registries.BLOCK, vanillabackfill.content.PaleGarden.vanilla("pale_oak_logs"));
    private PaleGardenTags() {}
}
