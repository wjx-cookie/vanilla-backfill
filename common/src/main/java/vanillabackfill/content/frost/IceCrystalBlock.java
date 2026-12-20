package vanillabackfill.content.frost;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Card ice_crystal. 26.4 IceCrystalBlock extends AbstractCrystalClusterBlock
 *  (7.0 height / 10.0 width) and its animateTick defers to
 *  AmbientIceCrystalBlockSoundsPlayer. 1.21.1 has neither class, so every
 *  method of the abstract base plus the sound player is implemented here on
 *  1.21.1 natives; see the two pseudocode blocks in the reference repo.
 *
 *  Shape equivalence: 26.4 Shapes.rotateAll(boxZ(10.0, 9.0, 16.0)) takes
 *  the NORTH shape box(3,3,9,13,13,16) and rotates it around the block
 *  centre to all six directions. 1.21.1 has no Shapes.rotateAll or
 *  Block.boxZ, so the six boxes are written out algebraically below: with
 *  offset = (16 - width)/2 = 3 and height = 7 they are exactly the
 *  AmethystClusterBlock(7, 3) shape formulas already native to 1.21.1. */
public final class IceCrystalBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<IceCrystalBlock> CODEC = simpleCodec(IceCrystalBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    /** 26.4 BlockTags.TRIGGERS_AMBIENT_ICE_CRYSTAL_SOUNDS (values: packed_ice). */
    public static final TagKey<Block> TRIGGERS_AMBIENT_ICE_CRYSTAL_SOUNDS =
            TagKey.create(Registries.BLOCK,
                    vanillabackfill.content.Frost.vanilla("triggers_ambient_ice_crystal_sounds"));

    private static final float OFFSET = 3.0F;   // (16 - 10) / 2
    private static final float HEIGHT = 7.0F;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);
    static {
        SHAPES.put(Direction.NORTH, Block.box(OFFSET, OFFSET, 16.0F - HEIGHT, 16.0F - OFFSET, 16.0F - OFFSET, 16.0));
        SHAPES.put(Direction.SOUTH, Block.box(OFFSET, OFFSET, 0.0, 16.0F - OFFSET, 16.0F - OFFSET, HEIGHT));
        SHAPES.put(Direction.EAST, Block.box(0.0, OFFSET, OFFSET, HEIGHT, 16.0F - OFFSET, 16.0F - OFFSET));
        SHAPES.put(Direction.WEST, Block.box(16.0F - HEIGHT, OFFSET, OFFSET, 16.0, 16.0F - OFFSET, 16.0F - OFFSET));
        SHAPES.put(Direction.UP, Block.box(OFFSET, 0.0, OFFSET, 16.0F - OFFSET, HEIGHT, 16.0F - OFFSET));
        SHAPES.put(Direction.DOWN, Block.box(OFFSET, 16.0F - HEIGHT, OFFSET, 16.0F - OFFSET, 16.0, 16.0F - OFFSET));
    }

    public IceCrystalBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(WATERLOGGED, false).setValue(FACING, Direction.UP));
    }

    @Override
    public MapCodec<IceCrystalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction direction = state.getValue(FACING);
        BlockPos adjacentPos = pos.relative(direction.getOpposite());
        return level.getBlockState(adjacentPos).isFaceSturdy(level, adjacentPos, direction);
    }

    /** 26.4 uses an 8-arg updateShape with ScheduledTickAccess; 1.21.1's
     *  6-arg form carries the same level/tick access. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
            LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelAccessor level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return this.defaultBlockState()
                .setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER))
                .setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, FACING);
    }

    /** 26.4 AmbientIceCrystalBlockSoundsPlayer.playAmbientIceCrystalSounds:
     *  idle chance 1/250 and the block below must carry
     *  TRIGGERS_AMBIENT_ICE_CRYSTAL_SOUNDS; then one exact 26.4 ambient
     *  sound at volume/pitch 1.0, non-forced. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(250) == 0
                && level.getBlockState(pos.below()).is(TRIGGERS_AMBIENT_ICE_CRYSTAL_SOUNDS)) {
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                    FrostSounds.get("block.ice_crystal.ambient"),
                    SoundSource.AMBIENT, 1.0F, 1.0F, false);
        }
    }
}
