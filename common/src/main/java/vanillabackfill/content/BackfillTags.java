package vanillabackfill.content;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** 26.4 block tags that 1.21.1 lacks, kept under the vanilla namespace. */
public final class BackfillTags {

    public static final TagKey<Block> SUPPORTS_VEGETATION = tag("supports_vegetation");
    public static final TagKey<Block> SUPPORTS_DRY_VEGETATION = tag("supports_dry_vegetation");
    public static final TagKey<Block> SUBSTRATE_OVERWORLD = tag("substrate_overworld");
    public static final TagKey<Block> SUPPORT_OVERRIDE_CACTUS_FLOWER = tag("support_override_cactus_flower");

    private BackfillTags() {}

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace(path));
    }
}
