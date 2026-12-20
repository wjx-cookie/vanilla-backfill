package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Card wildflowers: 26.4 FlowerBedBlock (98 lines, WILDFLOWERS registered with
 * shapeHeight 3). Carried by 1.21.1 native BushBlock + BonemealableBlock;
 * FLOWER_AMOUNT and HORIZONTAL_FACING are 1.21.1 properties (PinkPetalsBlock
 * uses the same pair), so only mayPlaceOn is overridden for the 26.4 tag.
 *
 * Bonemeal grows in place (setBlock flag 2) or pops one ItemStack of itself,
 * never spreading to neighbours; that is 26.4's source behaviour and the
 * card's expectation.
 */
public final class FlowerBed extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {

    /** 26.4 WILDFLOWERS registers FlowerBedBlock(3); simpleCodec takes a
     *  Function<Properties, B>, so bind the shape height in the lambda. */
    public static final MapCodec<FlowerBed> CODEC = simpleCodec(p -> new FlowerBed(p, 3));
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty AMOUNT = BlockStateProperties.FLOWER_AMOUNT;

    private final int shapeHeight;
    private final BiFunction<Direction, Integer, VoxelShape> shapes;

    public FlowerBed(BlockBehaviour.Properties properties, int shapeHeight) {
        super(properties);
        this.shapeHeight = shapeHeight;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(AMOUNT, 1));
        this.shapes = SegmentShapes.calculator(shapeHeight);
    }

    @Override public MapCodec<FlowerBed> codec() { return CODEC; }

    public int shapeHeight() { return this.shapeHeight; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AMOUNT);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(VegetationTags.SUPPORTS_VEGETATION);
    }

    @Override
    protected BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** 26.4 FlowerBedBlock.canBeReplaced: segment check first, else super. */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return (!context.isSecondaryUseActive()
                && context.getItemInHand().is(state.getBlock().asItem())
                && state.getValue(AMOUNT) < 4)
                || super.canBeReplaced(state, context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shapes.apply(state.getValue(FACING), state.getValue(AMOUNT));
    }

    /** 26.4 SegmentableBlock.getStateForPlacement. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        return state.is(this)
                ? state.setValue(AMOUNT, Math.min(4, state.getValue(AMOUNT) + 1))
                : this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        int current = state.getValue(AMOUNT);
        if (current < 4) {
            level.setBlock(pos, state.setValue(AMOUNT, current + 1), 2);
        } else {
            Block.popResource(level, pos, new ItemStack(this));
        }
    }

    public static FlowerBed create() {
        return new FlowerBed(BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.PLANT)
                .noCollission()
                .sound(net.minecraft.world.level.block.SoundType.PINK_PETALS)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), 3);
    }
}
