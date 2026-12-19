package vanillabackfill;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * minecraft:bush, the 26.4 BushBlock expressed with 1.21.1 vanilla classes.
 *
 * 26.4 uses Block.column(16.0, 0.0, 13) and BonemealableBlock static helpers
 * hasSpreadableNeighbourPos / findSpreadableNeighbourPos with a BonemealSource
 * parameter. 1.21.1 has neither, so the column is built with Block.box and the
 * three bonemeal methods use the 1.21.1 BonemealableBlock signature. The
 * spread algorithm itself (horizontal neighbours, empty, canSurvive) is kept.
 */
public final class BackfillBushBlock extends BushBlock implements BonemealableBlock {

    public static final int DEFAULT_SHAPE_HEIGHT = 13;
    public static final MapCodec<BackfillBushBlock> CODEC = simpleCodec(BackfillBushBlock::new);

    private final VoxelShape shape;
    private final int shapeHeight;

    public BackfillBushBlock(BlockBehaviour.Properties properties) {
        this(properties, DEFAULT_SHAPE_HEIGHT);
    }

    public BackfillBushBlock(BlockBehaviour.Properties properties, int shapeHeight) {
        super(properties);
        this.shapeHeight = shapeHeight;
        this.shape = Block.box(0.0, 0.0, 0.0, 16.0, (double) shapeHeight, 16.0);
    }

    @Override
    public MapCodec<BackfillBushBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }

    public int shapeHeight() {
        return this.shapeHeight;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return spreadableNeighbourPos(Direction.Plane.HORIZONTAL, level, pos, state).isPresent();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        List<Direction> directions = new ArrayList<>();
        Direction.Plane.HORIZONTAL.forEach(directions::add);
        for (int i = directions.size() - 1; i > 0; i--) {
            Collections.swap(directions, i, level.getRandom().nextInt(i + 1));
        }
        spreadableNeighbourPos(directions, level, pos, state)
            .ifPresent(target -> level.setBlockAndUpdate(target, this.defaultBlockState()));
    }

    /** 1.21.1 form of BonemealableBlock.getSpreadableNeighbourPos. */
    private static Optional<BlockPos> spreadableNeighbourPos(
        Iterable<Direction> directions, LevelReader level, BlockPos pos, BlockState state
    ) {
        for (Direction direction : directions) {
            BlockPos target = pos.relative(direction);
            if (level.isEmptyBlock(target) && state.canSurvive(level, target)) {
                return Optional.of(target);
            }
        }
        return Optional.empty();
    }
}
