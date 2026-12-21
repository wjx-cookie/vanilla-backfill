package vanillabackfill.content.poplar;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Card shelf_mushroom: 26.4 ShelfMushroomBlock.txt, method for method, on
 *  1.21.1 natives. Exact constants from the pinned 26.4 Blocks.java:2675:
 *  TERRACOTTA_YELLOW map colour, bounceRestitution 0.75F,
 *  fallDistanceReduction 0.5F, SHELF_MUSHROOM sound set, noOcclusion, POPPED.
 *
 *  1.21.1 has no bounceRestitution / fallDistanceReduction properties, no
 *  Block.column and no Shapes.rotateHorizontal. The bounce, the fall-distance
 *  reduction and the 8-shape table are self-built equivalents, recorded in
 *  docs/known_diffs.md; every other method follows the pseudocode literally. */
public final class ShelfMushroomBlock extends HorizontalDirectionalBlock implements BonemealableBlock {
    public static final int MAX_AGE = 1;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);
    private static final MapCodec<? extends HorizontalDirectionalBlock> CODEC =
            simpleCodec(ShelfMushroomBlock::new);

    /** 26.4 bounceRestitution(0.75F) / fallDistanceReduction(0.5F). */
    private static final float BOUNCE_RESTITUTION = 0.75F;
    private static final float FALL_DISTANCE_REDUCTION = 0.5F;

    /** Age x horizontal-facing shape table. NORTH is the base; the other
     *  three are algebraic rotations around the block centre (8,8,8), which
     *  is what 26.4's Shapes.rotateHorizontal does. This is an explicitly
     *  approximate expansion of the four-argument column expression in the
     *  pseudocode: see known_diffs.md. */
    private static final Map<Direction, VoxelShape>[] SHAPES = buildShapes();

    @SuppressWarnings("unchecked")
    private static Map<Direction, VoxelShape>[] buildShapes() {
        Map<Direction, VoxelShape>[] out = new Map[MAX_AGE + 1];
        for (int age = 0; age <= MAX_AGE; age++) {
            VoxelShape north = northShape(age);
            Map<Direction, VoxelShape> byFacing = new EnumMap<>(Direction.class);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                byFacing.put(d, rotateNorth(north, d));
            }
            out[age] = byFacing;
        }
        return out;
    }

    /** Column(width, height, z1, z2) in pixels, moved by (0, dy, dz) in
     *  0..1 block units, exactly the offsets in the pseudocode. */
    private static VoxelShape northShape(int age) {
        double dy = (8 - 2 * age) / 16.0;
        double dzBig = (4.5 - 1.5 * age) / 16.0;
        double dzSmall = (6 - age) / 16.0;
        double bigW = 10 + 4 * age, bigH = 7 + 3 * age, bigZ1 = 1 + age, bigZ2 = 3 + 2 * age;
        double smallW = 6 + 2 * age, smallH = 4 + 2 * age, smallZ1 = 0, smallZ2 = 1 + age;
        VoxelShape big = box(bigW, bigH, bigZ1, bigZ2).move(0.0, dy, dzBig);
        VoxelShape small = box(smallW, smallH, smallZ1, smallZ2).move(0.0, dy, dzSmall);
        return Shapes.or(big, small).optimize();
    }

    private static VoxelShape box(double width, double height, double z1, double z2) {
        double off = (16.0 - width) / 2.0;
        return Block.box(off, 0.0, z1, 16.0 - off, height, z2);
    }

    /** Rotate a NORTH-based box by 0/90/180/270 degrees around (8,8,8). */
    private static VoxelShape rotateNorth(VoxelShape north, Direction facing) {
        if (facing == Direction.NORTH) return north;
        int quarter = switch (facing) {
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        VoxelShape s = north;
        for (int i = 0; i < quarter; i++) {
            s = rotateQuarter(s);
        }
        return s;
    }

    private static VoxelShape rotateQuarter(VoxelShape shape) {
        // quarter turn: (x,z) -> (z, 16-x), expressed on the shape's AABB
        // bounds; the two columns are axis-aligned boxes, so bounds suffice.
        double minX = shape.min(net.minecraft.core.Direction.Axis.X) * 16.0;
        double maxX = shape.max(net.minecraft.core.Direction.Axis.X) * 16.0;
        double minY = shape.min(net.minecraft.core.Direction.Axis.Y) * 16.0;
        double maxY = shape.max(net.minecraft.core.Direction.Axis.Y) * 16.0;
        double minZ = shape.min(net.minecraft.core.Direction.Axis.Z) * 16.0;
        double maxZ = shape.max(net.minecraft.core.Direction.Axis.Z) * 16.0;
        return Block.box(minZ, minY, 16.0 - maxX, maxZ, maxY, 16.0 - minX);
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
        return SHAPES[state.getValue(AGE)].get(state.getValue(FACING));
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
                BlockState candidate = state.setValue(FACING, direction.getOpposite());
                if (candidate.canSurvive(level, pos)) return candidate;
            }
        }
        return null;
    }

    /** [弹跳于] bounce sound + upward velocity for non-item, non-lit-TNT
     *  entities, and [fallDistanceReduction] before vanilla fall damage. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        double before = entity.getDeltaMovement().y;
        super.fallOn(level, state, pos, entity, fallDistance * FALL_DISTANCE_REDUCTION);
        if (!(entity instanceof ItemEntity) && entity.getType() != EntityType.TNT) {
            level.playSound(null, pos, PoplarSounds.get("block.shelf_mushroom.bounce"),
                    SoundSource.BLOCKS);
            entity.setDeltaMovement(entity.getDeltaMovement().x,
                    Math.max(0.0, -before) * BOUNCE_RESTITUTION,
                    entity.getDeltaMovement().z);
        }
    }

    /** [更新形状] drop when the support face is gone. */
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

    /** [施骨粉] setBlock(pos, state.cycle(AGE), 2). */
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
