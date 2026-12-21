package vanillabackfill.content.poplar;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Card shelf_mushroom: 26.4 ShelfMushroomBlock.java, method for method, on
 *  1.21.1 natives. Registration values read from the pinned 26.4
 *  Blocks.java:2675 (TERRACOTTA_YELLOW, 0.75F bounceRestitution, 0.5F
 *  fallDistanceReduction, SHELF_MUSHROOM sound set, noOcclusion, POPPED).
 *
 *  The shape table is the EXACT 26.4 expression, not an approximation:
 *  - 26.4 Block.column(DDDD) = box(8-w/2, y1, 8-h/2, 8+w/2, y2, 8+h/2)
 *    (verified against the pinned client.jar bytecode), reproduced by the
 *    private column() below using 1.21.1 Block.box, which has the identical
 *    /16.0 scaling.
 *  - 26.4 Shapes.rotateHorizontal uses OctahedralGroup BLOCK_ROT_Y_90/180/270
 *    around BLOCK_CENTER. ROT_90_Y_NEG = P321 with X inverted, i.e.
 *    (x,z) -> (1-z, x); the other two are its square and cube. Both column
 *    boxes stay on the 1/16 grid after .move(), so rotating each box and
 *    re-or-ing is voxel-identical to DiscreteVoxelShape.rotate.
 *  - 26.4 bounceOn only plays the sound. The rebound itself and the
 *    fall-distance reduction are engine-side BlockBehaviour properties
 *    consumed by 26.4 Entity.restituteMovementAfterCollisions; 1.21.1 has no
 *    such carrier. They are recorded as an engine-layer gap in
 *    docs/known_diffs.md, NOT faked here. */
public final class ShelfMushroomBlock extends HorizontalDirectionalBlock implements BonemealableBlock {
    public static final int MAX_AGE = 1;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_1;
    private static final MapCodec<? extends HorizontalDirectionalBlock> CODEC =
            simpleCodec(ShelfMushroomBlock::new);

    /** 26.4 Shapes.rotateHorizontal map: NORTH=identity, EAST=90,
     *  SOUTH=180, WEST=270. */
    private static final List<Map<Direction, VoxelShape>> SHAPES = buildShapes();

    private static List<Map<Direction, VoxelShape>> buildShapes() {
        List<Map<Direction, VoxelShape>> out = new ArrayList<>();
        for (int age = 0; age <= MAX_AGE; age++) {
            List<VoxelShape> north = northShapes(age);
            Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                int quarters = switch (facing) {
                    case EAST -> 1;
                    case SOUTH -> 2;
                    case WEST -> 3;
                    default -> 0;   // NORTH
                };
                List<VoxelShape> rotated = new ArrayList<>();
                for (VoxelShape box : north) {
                    VoxelShape s = box;
                    for (int q = 0; q < quarters; q++) s = rotateYNeg90(s);
                    rotated.add(s);
                }
                byFacing.put(facing, Shapes.or(rotated.get(0), rotated.get(1)).optimize());
            }
            out.add(byFacing);
        }
        return out;
    }

    /** 26.4 SHAPES expression, verbatim in 1.21.1 carriers. */
    private static List<VoxelShape> northShapes(int i) {
        return List.of(
            column(10 + i * 4, 7 + i * 3, 1 + i, 3 + i * 2)
                .move(0.0, (8 - i * 2) / 16.0, -(i * 1.5 - 4.5) / 16.0).optimize(),
            column(6 + i * 2, 4 + i * 2, 0.0, 1 + i)
                .move(0.0, (8 - i * 2) / 16.0, -(i - 6) / 16.0).optimize()
        );
    }

    /** 26.4 Block.column(DDDD): a vertical column centred on X and Z,
     *  height running along Y from y1 to y2. All parameters are pixels. */
    private static VoxelShape column(double width, double depth, double y1, double y2) {
        return Block.box(8.0 - width / 2.0, y1, 8.0 - depth / 2.0,
                8.0 + width / 2.0, y2, 8.0 + depth / 2.0);
    }

    /** OctahedralGroup ROT_90_Y_NEG on an axis-aligned box: (x,z) -> (1-z, x). */
    private static VoxelShape rotateYNeg90(VoxelShape box) {
        return Shapes.box(1.0 - box.max(Direction.Axis.Z), box.min(Direction.Axis.Y),
                box.min(Direction.Axis.X), 1.0 - box.min(Direction.Axis.Z),
                box.max(Direction.Axis.Y), box.max(Direction.Axis.X));
    }

    public ShelfMushroomBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(AGE, 0));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AGE);
    }

    /** [可存活] support face sturdy in FACING direction. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(AGE)).get(state.getValue(FACING));
    }

    /** [放置状态] first horizontal nearest-looked direction that survives. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        LevelReader level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                state = state.setValue(FACING, direction.getOpposite());
                if (state.canSurvive(level, pos)) return state;
            }
        }
        return null;
    }

    /** 26.4 bounceOn, carried by 1.21.1's native fallOn hook. The rebound
     *  velocity itself is engine-side and is NOT reimplemented (see javadoc). */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance);
        if (!(entity instanceof ItemEntity) && !(entity instanceof PrimedTnt)) {
            level.playSound(null, pos, PoplarSounds.get("block.shelf_mushroom.bounce"),
                    SoundSource.BLOCKS);
        }
    }

    /** [更新形状] 26.4's 8-arg updateShape lowered to 1.21.1's 6-arg one. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
            LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }
    @Override public BonemealableBlock.Type getType() { return BonemealableBlock.Type.NEIGHBOR_SPREADER; }

    /** [施骨粉] setBlock(pos, state.setValue(AGE, AGE+1), 2). */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 2);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    public static ShelfMushroomBlock create() {
        return new ShelfMushroomBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_YELLOW)
                .sound(SoundType.WOOD)   // 26.4 SHELF_MUSHROOM sound set: see known_diffs
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY));
    }
}
