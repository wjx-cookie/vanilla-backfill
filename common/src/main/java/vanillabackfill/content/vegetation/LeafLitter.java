package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Card leaf_litter: 26.4 LeafLitterBlock (66 lines) carried by 1.21.1's
 * native BushBlock. 26.4 SegmentableBlock has no 1.21.1 counterpart, so its
 * four interface methods are reproduced here with 1.21.1 primitives:
 * SEGMENT_AMOUNT is a self-created IntegerProperty with the exact 26.4 name
 * ("segment_amount", 1..4), not FLOWER_AMOUNT (that belongs to wildflowers).
 *
 * Its canSurvive uses the below block's isFaceSturdy(UP), NOT the vegetation
 * tag; that difference is verified against the 26.4 source and preserved.
 */
public final class LeafLitter extends net.minecraft.world.level.block.BushBlock {

    public static final MapCodec<LeafLitter> CODEC = simpleCodec(LeafLitter::new);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 26.4 BlockStateProperties.SEGMENT_AMOUNT; 1.21.1 has no such property. */
    public static final IntegerProperty SEGMENT_AMOUNT = IntegerProperty.create("segment_amount", 1, 4);

    private static final BiFunction<Direction, Integer, VoxelShape> SHAPES =
            SegmentShapes.calculator(1.0);  // SegmentableBlock.getShapeHeight() default

    public LeafLitter(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(SEGMENT_AMOUNT, 1));
    }

    @Override public MapCodec<LeafLitter> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SEGMENT_AMOUNT);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** 26.4 LeafLitterBlock.canBeReplaced: segment check first, else super. */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return segmentReplaceable(state, context)
                || super.canBeReplaced(state, context);
    }

    /** 26.4 SegmentableBlock.canBeReplaced. */
    private boolean segmentReplaceable(BlockState state, BlockPlaceContext context) {
        return !context.isSecondaryUseActive()
                && context.getItemInHand().is(state.getBlock().asItem())
                && state.getValue(SEGMENT_AMOUNT) < 4;
    }

    /** 26.4 LeafLitterBlock.canSurvive, face-sturdy check (not mayPlaceOn). */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.apply(state.getValue(FACING), state.getValue(SEGMENT_AMOUNT));
    }

    /** 26.4 SegmentableBlock.getStateForPlacement. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        return state.is(this)
                ? state.setValue(SEGMENT_AMOUNT, Math.min(4, state.getValue(SEGMENT_AMOUNT) + 1))
                : this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    public static LeafLitter create() {
        return new LeafLitter(BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_BROWN)
                .replaceable()
                .noCollission()
                .sound(net.minecraft.world.level.block.SoundType.GRASS)  // 26.4 LEAF_LITTER sound set: see known_diffs
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }
}
