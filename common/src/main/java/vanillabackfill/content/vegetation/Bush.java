package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Card bush: 26.4 BushBlock (48 lines) implemented by subclassing 1.21.1's
 * native BushBlock and implementing its BonemealableBlock. No 1.21.1 class is
 * modified: the group boundary says 1.21.1 BushBlock's canSurvive /
 * updateShape / propagatesSkylightDown / isPathfindable are borrowed directly,
 * only mayPlaceOn is overridden to use the 26.4 tag.
 *
 * Verified against 26.4 VegetationBlock.java (mayPlaceOn uses
 * BlockTags.SUPPORTS_VEGETATION) and BonemealableBlock.java (HORIZONTAL
 * plane, shuffledCopy(level.getRandom()), isEmptyBlock + canSurvive).
 *
 * 26.4 Block.column(16.0, 0.0, 13) has no 1.21.1 equivalent; Shapes.box
 * (0,0,0)-(16,13,16) is the exact algebraic expansion. The 1.21.1
 * BonemealableBlock interface lacks the BonemealSource parameter, so the
 * three methods keep the same bodies with native signatures.
 */
public final class Bush extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {

    public static final int DEFAULT_SHAPE_HEIGHT = 13;
    public static final MapCodec<Bush> CODEC = simpleCodec(Bush::new);

    private final VoxelShape shape;
    private final int shapeHeight;

    public Bush(BlockBehaviour.Properties properties) {
        this(properties, DEFAULT_SHAPE_HEIGHT);
    }

    public Bush(BlockBehaviour.Properties properties, int shapeHeight) {
        super(properties);
        this.shapeHeight = shapeHeight;
        this.shape = Shapes.box(0.0, 0.0, 0.0, 16.0, shapeHeight, 16.0);
    }

    @Override
    public MapCodec<Bush> codec() {
        return CODEC;
    }

    public int shapeHeight() {
        return this.shapeHeight;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return this.shape;
    }

    /** 26.4 VegetationBlock.mayPlaceOn: SUPPORTS_VEGETATION tag. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(VegetationTags.SUPPORTS_VEGETATION);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return hasSpreadableNeighbourPos(Direction.Plane.HORIZONTAL, level, pos, state).isPresent();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        findSpreadableNeighbourPos(level, pos, state)
                .ifPresent(target -> level.setBlockAndUpdate(target, this.defaultBlockState()));
    }

    /** 26.4 BonemealableBlock.hasSpreadableNeighbourPos (unshuffled plane). */
    private static Optional<BlockPos> hasSpreadableNeighbourPos(Iterable<Direction> directions,
                                                                LevelReader level, BlockPos pos, BlockState toPlace) {
        return getSpreadableNeighbourPos(directions, level, pos, toPlace);
    }

    /** 26.4 BonemealableBlock.findSpreadableNeighbourPos (shuffled plane). */
    private static Optional<BlockPos> findSpreadableNeighbourPos(Level level, BlockPos pos, BlockState toPlace) {
        return getSpreadableNeighbourPos(Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom()), level, pos, toPlace);
    }

    /** 26.4 getSpreadableNeighbourPos, first hit wins, in iteration order. */
    private static Optional<BlockPos> getSpreadableNeighbourPos(Iterable<Direction> directions,
                                                                LevelReader level, BlockPos pos, BlockState toPlace) {
        for (Direction direction : directions) {
            BlockPos neighbour = pos.relative(direction);
            if (level.isEmptyBlock(neighbour) && toPlace.canSurvive(level, neighbour)) {
                return Optional.of(neighbour);
            }
        }
        return Optional.empty();
    }

    /** Factory used by the registry: Blocks.txt [5] properties. */
    public static Bush create() {
        return new Bush(BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.PLANT)
                .replaceable()
                .noCollission()
                .instabreak()
                .sound(net.minecraft.sounds.SoundType.GRASS)
                .ignitedByLava()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }
}
