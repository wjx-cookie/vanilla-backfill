package vanillabackfill.content.vegetation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;

/**
 * Card fallen_trees: 26.4 FallenTreeFeature.java (183 lines), line for line
 * on 1.21.1's native Feature<FC> / TreeDecorator.Context contract.
 *
 * 26.4's FallenTreeFeature is a record implementing the 26.4 Feature
 * interface (data-driven, place(level, generator, random, origin));
 * 1.21.1 uses Feature<FC extends FeatureConfiguration> with a Codec<FC> and
 * FeaturePlaceContext. The config fields carry the same four names, so the
 * injected 26.4 data files lower into 1.21.1 configured_feature entries
 * without losing anything.
 *
 * Verified 1.21.1 natives used below: Feature.markAboveForPostProcessing,
 * IntProvider.codec(0,16), BlockStateProvider.CODEC, TreeDecorator.CODEC,
 * TreeDecorator.Context(6 args), TreeFeature.validTreePos,
 * RotatedPillarBlock.AXIS, BlockState.trySetValue, BlockPos.MutableBlockPos.
 */
public final class FallenTreeFeature extends Feature<FallenTreeFeatureConfig> {

    private static final int STUMP_HEIGHT = 1;
    private static final int STUMP_HEIGHT_PLUS_EMPTY_SPACE = 2;
    private static final int FALLEN_LOG_MAX_FALL_HEIGHT_TO_GROUND = 5;
    private static final int FALLEN_LOG_MAX_GROUND_GAP = 2;
    private static final int FALLEN_LOG_MAX_SPACE_FROM_STUMP = 2;

    private static FallenTreeFeature registered;

    public static synchronized FallenTreeFeature register() {
        if (registered == null) {
            registered = Registry.register(BuiltInRegistries.FEATURE,
                    vanillabackfill.content.Vegetation.vanilla("fallen_tree"),
                    new FallenTreeFeature());
        }
        return registered;
    }

    private FallenTreeFeature() { super(FallenTreeFeatureConfig.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<FallenTreeFeatureConfig> context) {
        this.placeFallenTree(context.origin(), context.level(), context.random(), context.config());
        return true;
    }

    private void placeFallenTree(BlockPos origin, WorldGenLevel level, RandomSource random,
                                FallenTreeFeatureConfig config) {
        this.placeStump(level, random, origin.mutable(), config);
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int logLength = config.logLength().sample(random) - 2;
        BlockPos.MutableBlockPos logStartPos = origin.relative(direction, 2 + random.nextInt(2)).mutable();
        this.setGroundHeightForFallenLogStartPos(level, logStartPos);
        if (this.canPlaceEntireFallenLog(level, logLength, logStartPos, direction)) {
            this.placeFallenLog(level, random, logLength, logStartPos, direction, config);
        }
    }

    private void setGroundHeightForFallenLogStartPos(WorldGenLevel level, BlockPos.MutableBlockPos start) {
        start.move(Direction.UP, 1);
        for (int i = 0; i < 6; i++) {
            if (this.mayPlaceOn(level, start)) return;
            start.move(Direction.DOWN);
        }
    }

    private void placeStump(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos stumpPos,
                            FallenTreeFeatureConfig config) {
        BlockPos stump = this.placeLogBlock(level, random, stumpPos, Function.identity(), config);
        this.decorateLogs(level, random, Set.of(stump), config.stumpDecorators());
    }

    private boolean canPlaceEntireFallenLog(WorldGenLevel level, int logLength,
                                            BlockPos.MutableBlockPos start, Direction direction) {
        int gapInGround = 0;
        for (int i = 0; i < logLength; i++) {
            if (!TreeFeature.validTreePos(level, start)) return false;
            if (!this.isOverSolidGround(level, start)) {
                if (++gapInGround > FALLEN_LOG_MAX_GROUND_GAP) return false;
            } else {
                gapInGround = 0;
            }
            start.move(direction);
        }
        start.move(direction.getOpposite(), logLength);
        return true;
    }

    private void placeFallenLog(WorldGenLevel level, RandomSource random, int logLength,
                                BlockPos.MutableBlockPos start, Direction direction,
                                FallenTreeFeatureConfig config) {
        Set<BlockPos> fallenLog = new HashSet<>();
        for (int i = 0; i < logLength; i++) {
            fallenLog.add(this.placeLogBlock(level, random, start, getSidewaysStateModifier(direction), config));
            start.move(direction);
        }
        this.decorateLogs(level, random, fallenLog, config.logDecorators());
    }

    private boolean mayPlaceOn(LevelAccessor level, BlockPos pos) {
        return TreeFeature.validTreePos(level, pos) && this.isOverSolidGround(level, pos);
    }

    private boolean isOverSolidGround(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos, Direction.UP);
    }

    private BlockPos placeLogBlock(WorldGenLevel level, RandomSource random, BlockPos.MutableBlockPos pos,
                                   Function<BlockState, BlockState> modifier, FallenTreeFeatureConfig config) {
        // 26.4 WorldGenLevel.setBlockAndUpdate == 1.21.1 Level.setBlock(pos, state, 3)
        // (verified in 1.21.1 Level.java:297); 1.21.1's WorldGenLevel is an
        // interface without setBlockAndUpdate, so the flag is explicit here.
        level.setBlock(pos, modifier.apply(config.trunkProvider().getState(random, pos)), 3);
        this.markAboveForPostProcessing(level, pos);
        return pos.immutable();
    }

    private void decorateLogs(WorldGenLevel level, RandomSource random, Set<BlockPos> logs,
                              List<TreeDecorator> decorators) {
        if (!decorators.isEmpty()) {
            TreeDecorator.Context ctx = new TreeDecorator.Context(
                    level, this.getDecorationSetter(level), random, logs, Set.of(), Set.of());
            decorators.forEach(d -> d.place(ctx));
        }
    }

    private BiConsumer<BlockPos, BlockState> getDecorationSetter(WorldGenLevel level) {
        return (pos, state) -> level.setBlock(pos, state, 19);
    }

    /** 26.4 uses RotatedPillarBlock.AXIS; 1.21.1 has the same property via
     *  BlockStateProperties.AXIS and trySetValue on StateHolder. */
    private static Function<BlockState, BlockState> getSidewaysStateModifier(Direction direction) {
        return state -> state.trySetValue(RotatedPillarBlock.AXIS, direction.getAxis());
    }
}
