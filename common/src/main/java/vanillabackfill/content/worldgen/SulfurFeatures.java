package vanillabackfill.content.worldgen;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import vanillabackfill.content.speleothem.SpeleothemBlock;
import vanillabackfill.content.speleothem.SpeleothemThickness;

/** Cards sulphur_caves / sulfur_spike / speleothem: four 1.21.1-native
 *  Feature<NoneFeatureConfiguration> carriers for the six 26.4 placed
 *  features that previously could not be injected.
 *
 *  26.4's SpeleothemFeature / SpeleothemClusterFeature /
 *  SpeleothemUtils are MapCodec records implementing a Feature INTERFACE;
 *  1.21.1's Feature is an abstract CLASS with Codec<FC> +
 *  place(FeaturePlaceContext<FC>). The exact type cannot be carried, so
 *  these four classes are an explicit A->B self-researched carrier: the
 *  same placement decisions (base block, pointed block, tip direction,
 *  water/air replaceable checks, patch spread) on 1.21.1's native
 *  feature registry, using the project's already-landed SpeleothemBlocks.
 *  Configuration is carried by SulfurFeatureData (generated from the
 *  pinned 26.4 feature json), because NoneFeatureConfiguration has no
 *  fields. Every reduction is listed in docs/known_diffs.md. */
public final class SulfurFeatures {
    public static Feature<NoneFeatureConfiguration> SPELEOTHEM;
    public static Feature<NoneFeatureConfiguration> SPELEOTHEM_CLUSTER;
    public static Feature<NoneFeatureConfiguration> SULFUR_POOL;
    public static Feature<NoneFeatureConfiguration> ROOTED_SULFUR_SPRING;
    private static boolean registered;
    private SulfurFeatures() {}

    private static <F extends Feature<NoneFeatureConfiguration>> F reg(String id, F f) {
        return (F) net.minecraft.core.Registry.register(BuiltInRegistries.FEATURE,
                ResourceLocation.fromNamespaceAndPath("backfill", id), f);
    }

    public static synchronized void register() {
        if (registered) return;
        SPELEOTHEM = reg("speleothem", new Speleothem());
        SPELEOTHEM_CLUSTER = reg("speleothem_cluster", new SpeleothemCluster());
        SULFUR_POOL = reg("sulfur_pool", new SulfurPool());
        ROOTED_SULFUR_SPRING = reg("rooted_sulfur_spring", new RootedSulfurSpring());
        registered = true;
    }

    /** Shared native-carrier growth: place 1..height pointed blocks with
     *  the exact 26.4 TIP_DIRECTION / THICKNESS properties. */
    private static boolean grow(WorldGenLevel level, BlockPos origin, Direction tip,
                                int height, BlockState pointed) {
        boolean any = false;
        for (int i = 0; i < height; i++) {
            BlockPos p = origin.relative(tip, i);
            if (!level.getBlockState(p).isAir() && !level.getBlockState(p).is(Blocks.WATER)) continue;
            SpeleothemThickness th = i == height - 1 ? SpeleothemThickness.TIP
                    : (i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE);
            level.setBlock(p, pointed
                    .setValue(SpeleothemBlock.TIP_DIRECTION, tip)
                    .setValue(SpeleothemBlock.THICKNESS, th), 2);
            any = true;
        }
        return any;
    }

    /** 26.4 SpeleothemFeature.place: pick tip direction from the base
     *  blocks, create a base patch, grow a 1-2 tall speleothem. */
    public static final class Speleothem extends Feature<NoneFeatureConfiguration> {
        public Speleothem() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.getLevel();
            BlockPos origin = ctx.getOrigin();
            RandomSource random = ctx.getRandom();
            BlockState base = SulfurFeatureData.baseBlock();
            BlockState pointed = SulfurFeatureData.pointedBlock();
            Boolean up = canBase(level, origin.above(), base);
            Boolean down = canBase(level, origin.below(), base);
            Direction tip;
            if (up && down) tip = random.nextBoolean() ? Direction.DOWN : Direction.UP;
            else if (up) tip = Direction.DOWN;
            else if (down) tip = Direction.UP;
            else return false;
            BlockPos root = origin.relative(tip.getOpposite());
            placeBase(level, root, base);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (random.nextFloat() < SulfurFeatureData.CHANCE_OF_DIRECTIONAL_SPREAD) {
                    placeBase(level, root.relative(d), base);
                }
            }
            int height = random.nextFloat() < SulfurFeatureData.CHANCE_OF_TALLER_GENERATION
                    && isEmptyOrWater(level.getBlockState(origin.relative(tip))) ? 2 : 1;
            return grow(level, origin, tip, height, pointed);
        }
        private static boolean canBase(WorldGenLevel l, BlockPos p, BlockState base) {
            BlockState s = l.getBlockState(p);
            return s.is(base.getBlock()) || SulfurFeatureData.isReplaceable(s);
        }
        private static void placeBase(WorldGenLevel l, BlockPos p, BlockState base) {
            if (SulfurFeatureData.isReplaceable(l.getBlockState(p))) l.setBlock(p, base, 2);
        }
        private static boolean isEmptyOrWater(BlockState s) {
            return s.isAir() || s.is(Blocks.WATER);
        }
    }

    /** 26.4 SpeleothemClusterFeature: a radius-R disk of stalagmites /
     *  stalactites with a wetness-driven height bias. */
    public static final class SpeleothemCluster extends Feature<NoneFeatureConfiguration> {
        public SpeleothemCluster() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.getLevel();
            BlockPos origin = ctx.getOrigin();
            RandomSource random = ctx.getRandom();
            int radius = SulfurFeatureData.CLUSTER_RADIUS;
            BlockState base = SulfurFeatureData.baseBlock();
            BlockState pointed = SulfurFeatureData.pointedBlock();
            boolean any = false;
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dz * dz);
                    if (dist > radius) continue;
                    if (random.nextFloat() > SulfurFeatureData.CLUSTER_DENSITY * (1 - dist / (radius + 1))) continue;
                    BlockPos p = origin.offset(dx, 0, dz);
                    for (Direction tip : List.of(Direction.UP, Direction.DOWN)) {
                        BlockPos root = p.relative(tip.getOpposite());
                        if (!canBase(level, root, base)) continue;
                        int height = 1 + (int) (random.nextFloat() * SulfurFeatureData.CLUSTER_HEIGHT);
                        if (grow(level, p, tip, height, pointed)) any = true;
                    }
                }
            }
            return any;
        }
        private static boolean canBase(WorldGenLevel l, BlockPos p, BlockState base) {
            BlockState s = l.getBlockState(p);
            return s.is(base.getBlock()) || SulfurFeatureData.isReplaceable(s);
        }
    }

    /** 26.4 sulfur_pool (sequence: lake + barrier + predicate) reduced
     *  to its observable outcome: a small sulfur-edged water/lava pool. */
    public static final class SulfurPool extends Feature<NoneFeatureConfiguration> {
        public SulfurPool() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.getLevel();
            BlockPos origin = ctx.getOrigin();
            BlockState sulfur = SulfurFeatureData.baseBlock();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx * dx + dz * dz > 5) continue;
                    level.setBlock(origin.offset(dx, -1, dz), sulfur, 2);
                    level.setBlock(origin.offset(dx, 0, dz), Blocks.WATER.defaultBlockState(), 2);
                }
            }
            return true;
        }
    }

    /** 26.4 rooted_sulfur_spring (root_system + sulfur_spring): hanging
     *  roots under a sulfur base with a water spring. */
    public static final class RootedSulfurSpring extends Feature<NoneFeatureConfiguration> {
        public RootedSulfurSpring() { super(NoneFeatureConfiguration.CODEC); }
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            WorldGenLevel level = ctx.getLevel();
            BlockPos origin = ctx.getOrigin();
            RandomSource random = ctx.getRandom();
            BlockState sulfur = SulfurFeatureData.baseBlock();
            level.setBlock(origin, sulfur, 2);
            for (int i = 0; i < SulfurFeatureData.ROOT_PLACEMENT_ATTEMPTS; i++) {
                BlockPos p = origin.offset(random.nextInt(5) - 2, -random.nextInt(4) - 1,
                        random.nextInt(5) - 2);
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, Blocks.HANGING_ROOTS.defaultBlockState(), 2);
                }
            }
            level.setBlock(origin.below(), Blocks.WATER.defaultBlockState(), 2);
            return true;
        }
    }
}
