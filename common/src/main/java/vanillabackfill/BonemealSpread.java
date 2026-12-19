package vanillabackfill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Native form of 26.4 BonemealableBlock.getSpreadableNeighbourPos. Shared by
 * every 26.4 vegetation block with NEIGHBOR_SPREADER semantics, so the
 * algorithm exists once rather than once per block.
 */
public final class BonemealSpread {

    private BonemealSpread() {}

    public static boolean hasSpreadableNeighbourPos(LevelReader level, BlockPos pos, BlockState state) {
        return find(level, Direction.Plane.HORIZONTAL, pos, state).isPresent();
    }

    /** 26.4 findSpreadableNeighbourPos uses the level's random to shuffle the plane. */
    public static Optional<BlockPos> findSpreadableNeighbourPos(ServerLevel level, BlockPos pos, BlockState state) {
        List<Direction> directions = new ArrayList<>();
        Direction.Plane.HORIZONTAL.forEach(directions::add);
        for (int i = directions.size() - 1; i > 0; i--) {
            Collections.swap(directions, i, level.getRandom().nextInt(i + 1));
        }
        return find(level, directions, pos, state);
    }

    private static Optional<BlockPos> find(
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

    public static void spread(ServerLevel level, BlockState state, BlockPos pos) {
        findSpreadableNeighbourPos(level, pos, state)
            .ifPresent(target -> level.setBlockAndUpdate(target, state.getBlock().defaultBlockState()));
    }
}
