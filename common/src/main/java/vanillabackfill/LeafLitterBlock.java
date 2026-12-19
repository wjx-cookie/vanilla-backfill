package vanillabackfill;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * minecraft:leaf_litter. Written against 1.21.1 vanilla classes; the 26.4
 * SegmentableBlock / VegetationBlock / getShapeForEachState APIs are expressed
 * with the native 1.21.1 state-definition shape that PinkPetalsBlock uses.
 *
 * Kept behaviour: facing north by default, segment_amount 1..4, one-pixel-high
 * quadrant shapes, rotation, mirror, replacement by another leaf litter,
 * placement onto an existing segment, survival on a sturdy upper face.
 * No bonemeal behaviour is added: the 26.4 class does not have it.
 */
public final class LeafLitterBlock extends BushBlock {

    public static final MapCodec<LeafLitterBlock> CODEC = simpleCodec(LeafLitterBlock::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Same property name and range as 26.4 BlockStateProperties.SEGMENT_AMOUNT. */
    public static final IntegerProperty SEGMENT_AMOUNT = IntegerProperty.create("segment_amount", 1, 4);

    private static final Map<Direction, VoxelShape> QUADRANTS = Util.make(new EnumMap<>(Direction.class), map -> {
        map.put(Direction.NORTH, Block.box(0.0, 0.0, 0.0, 8.0, 1.0, 8.0));
        map.put(Direction.EAST, Block.box(8.0, 0.0, 0.0, 16.0, 1.0, 8.0));
        map.put(Direction.SOUTH, Block.box(8.0, 0.0, 8.0, 16.0, 1.0, 16.0));
        map.put(Direction.WEST, Block.box(0.0, 0.0, 8.0, 8.0, 1.0, 16.0));
    });

    private static final BiFunction<Direction, Integer, VoxelShape> SHAPE_BY_PROPERTIES = Util.memoize(
        (facing, count) -> {
            VoxelShape shape = Shapes.empty();
            Direction direction = facing;
            for (int i = 0; i < count; i++) {
                shape = Shapes.or(shape, QUADRANTS.get(direction));
                direction = direction.getCounterClockWise();
            }
            return shape.singleEncompassing();
        }
    );

    public LeafLitterBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
            .setValue(FACING, Direction.NORTH)
            .setValue(SEGMENT_AMOUNT, 1));
    }

    @Override
    public MapCodec<LeafLitterBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive()
            && context.getItemInHand().is(this.asItem())
            && state.getValue(SEGMENT_AMOUNT) < 4
            ? true
            : super.canBeReplaced(state, context);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_BY_PROPERTIES.apply(state.getValue(FACING), state.getValue(SEGMENT_AMOUNT));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        return state.is(this)
            ? state.setValue(SEGMENT_AMOUNT, Math.min(4, state.getValue(SEGMENT_AMOUNT) + 1))
            : this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SEGMENT_AMOUNT);
    }
}
