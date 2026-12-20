package vanillabackfill.content.vegetation;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 26.4 BonemealableBlock's three spread helpers, verbatim in 1.21.1 terms.
 * Shared by bush, tall_dry_grass and the later vegetation cards, so every
 * card uses the same horizontal shuffled-first-hit semantics.
 *
 * 1.21.1 lacks BonemealSource and the static helpers on the interface, but
 * has Plane.HORIZONTAL.shuffledCopy, LevelReader.isEmptyBlock and
 * BlockState.canSurvive, which are all the bodies need.
 */
public final class BonemealSpread {
    private BonemealSpread() {}

    /** 26.4 hasSpreadableNeighbourPos (unshuffled horizontal plane). */
    public static boolean hasSpreadableNeighbourPos(LevelReader level, BlockPos pos, BlockState toPlace) {
        return getSpreadableNeighbourPos(Direction.Plane.HORIZONTAL, level, pos, toPlace).isPresent();
    }

    /** 26.4 findSpreadableNeighbourPos (shuffled horizontal plane). */
    public static Optional<BlockPos> findSpreadableNeighbourPos(Level level, BlockPos pos, BlockState toPlace) {
        return getSpreadableNeighbourPos(
                Direction.Plane.HORIZONTAL.shuffledCopy(level.getRandom()), level, pos, toPlace);
    }

    /** 26.4 getSpreadableNeighbourPos: first hit wins, in iteration order. */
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
}
