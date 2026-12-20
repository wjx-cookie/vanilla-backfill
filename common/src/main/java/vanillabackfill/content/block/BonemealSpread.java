package vanillabackfill.content.block;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 26.4 BonemealableBlock.getSpreadableNeighbourPos, expressed with 1.21.1 API.
 * Verified against the 26.4 source: only the four HORIZONTAL directions are
 * considered, in shuffled order for the mutating call, first match wins;
 * condition is isEmptyBlock(neighbour) && blockToPlace.canSurvive(...).
 */
public final class BonemealSpread {

    private BonemealSpread() {}

    public static boolean hasSpreadableNeighbour(LevelReader level, BlockPos pos, BlockState wanted) {
        return getSpreadable(Direction.Plane.HORIZONTAL, level, pos, wanted).isPresent();
    }

    public static Optional<BlockPos> findSpreadableNeighbour(Level level, BlockPos pos, BlockState wanted) {
        return getSpreadable(Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom()), level, pos, wanted);
    }

    private static Optional<BlockPos> getSpreadable(Iterable<Direction> directions, LevelReader level, BlockPos pos, BlockState wanted) {
        for (Direction direction : directions) {
            BlockPos neighbour = pos.relative(direction);
            if (level.isEmptyBlock(neighbour) && wanted.canSurvive(level, neighbour)) {
                return Optional.of(neighbour);
            }
        }
        return Optional.empty();
    }

    /** 1.21.1 BlockState.isFaceSturdy(BlockGetter, BlockPos, Direction). */
    public static boolean isSupportSturdy(BlockGetter level, BlockPos pos, BlockState support) {
        return support.isFaceSturdy(level, pos, Direction.UP);
    }
}
