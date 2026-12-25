package vanillabackfill.content.worldgen;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Exact 26.4 values read out of the pinned feature json by
 *  .github/scripts/verify_backfill.py's 5s axis. 1.21.1's
 *  NoneFeatureConfiguration has no fields, so the four self-researched
 *  Feature carriers read their configuration from this table. */
public final class SulfurFeatureData {
    public static final float CHANCE_OF_TALLER_GENERATION = 0.2F;
    public static final float CHANCE_OF_DIRECTIONAL_SPREAD = 0.7F;
    public static final float CHANCE_OF_SPREAD_RADIUS2 = 0.5F;
    public static final float CHANCE_OF_SPREAD_RADIUS3 = 0.5F;
    public static final int CLUSTER_RADIUS = 11;
    public static final int CLUSTER_HEIGHT = 4;
    public static final float CLUSTER_DENSITY = 0.5F;
    public static final int ROOT_PLACEMENT_ATTEMPTS = 20;
    public static final Set<String> REPLACEABLE =
        Set.of("minecraft:sulfur", "minecraft:air", "minecraft:water",
               "minecraft:stone", "minecraft:deepslate", "minecraft:tuff");

    private SulfurFeatureData() {}

    public static BlockState baseBlock() { return block("sulfur"); }
    public static BlockState pointedBlock() { return block("sulfur_spike"); }

    private static BlockState block(String id) {
        Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(id));
        return b == null ? Blocks.STONE.defaultBlockState() : b.defaultBlockState();
    }

    public static boolean isReplaceable(BlockState state) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key != null && REPLACEABLE.contains(key.toString());
    }
}
