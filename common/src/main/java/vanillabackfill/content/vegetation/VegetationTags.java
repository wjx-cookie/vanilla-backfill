package vanillabackfill.content.vegetation;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * 26.4 block tag ids that 1.21.1 lacks. Data files are supplied by the
 * injected asset layer (tags/block/<name>.json), never by this repository.
 * Checked against 26.4 BlockTags.java and the injected tag JSONs.
 */
public final class VegetationTags {
    private VegetationTags() {}

    public static final TagKey<Block> SUPPORTS_VEGETATION = create("supports_vegetation");
    public static final TagKey<Block> SUPPORTS_DRY_VEGETATION = create("supports_dry_vegetation");
    public static final TagKey<Block> SUPPORT_OVERRIDE_CACTUS_FLOWER = create("support_override_cactus_flower");
    public static final TagKey<Block> SUBSTRATE_OVERWORLD = create("substrate_overworld");
    public static final TagKey<Block> TRIGGERS_AMBIENT_DESERT_DRY_VEGETATION_BLOCK_SOUNDS =
            create("triggers_ambient_desert_dry_vegetation_block_sounds");

    private static TagKey<Block> create(String path) {
        return TagKey.create(Registries.BLOCK, vanillabackfill.content.Vegetation.vanilla(path));
    }
}
