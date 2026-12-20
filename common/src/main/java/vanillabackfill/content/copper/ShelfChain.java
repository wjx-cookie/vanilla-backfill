package vanillabackfill.content.copper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/** Card shelf: 26.4 SideChainPartBlock (SideChainPartBlock.txt) lowered to
 *  ordinary Java interfaces/classes (1.21.1 has no sealed interface or
 *  record form for this). Every branch, the neighbor cache and the
 *  "left end ... center ... right end" result order are verbatim. */
public interface ShelfChain {

    ShelfPart getSideChainPart(BlockState state);

    BlockState setSideChainPart(BlockState state, ShelfPart newPart);

    Direction getFacing(BlockState state);

    boolean isConnectable(BlockState state);

    int getMaxChainLength();

    /** 26.4 getAllBlocksConnectedTo. ArrayList + add(0, ...) / add(...)
     *  carries the same deque semantics as 26.4 ArrayListDeque. */
    default List<BlockPos> getAllBlocksConnectedTo(LevelAccessor level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!this.isConnectable(state)) {
            return List.of();
        }
        Neighbors neighbors = this.getNeighbors(level, pos, this.getFacing(state));
        List<BlockPos> results = new ArrayList<>();
        results.add(pos);
        this.addBlocksConnectingTowards(neighbors::left, ShelfPart.LEFT, p -> results.add(0, p));
        this.addBlocksConnectingTowards(neighbors::right, ShelfPart.RIGHT, results::add);
        return results;
    }

    default void addBlocksConnectingTowards(IntFunction<Neighbor> getNeighbor,
                                            ShelfPart endPart, Consumer<BlockPos> accumulator) {
        for (int steps = 1; steps < this.getMaxChainLength(); steps++) {
            Neighbor neighbor = getNeighbor.apply(steps);
            if (neighbor.connectsTowards(endPart)) {
                accumulator.accept(neighbor.pos());
            }
            if (neighbor.isUnconnectableOrChainEnd()) {
                break;
            }
        }
    }

    /** 26.4 updateNeighborsAfterPoweringDown. */
    default void updateNeighborsAfterPoweringDown(LevelAccessor level, BlockPos pos, BlockState state) {
        Neighbors neighbors = this.getNeighbors(level, pos, this.getFacing(state));
        neighbors.left().disconnectFromRight();
        neighbors.right().disconnectFromLeft();
    }

    /** 26.4 updateSelfAndNeighborsOnPoweringUp. */
    default void updateSelfAndNeighborsOnPoweringUp(LevelAccessor level, BlockPos pos,
                                                    BlockState state, BlockState oldState) {
        if (this.isConnectable(state)) {
            if (!this.isBeingUpdatedByNeighbor(state, oldState)) {
                Neighbors neighbors = this.getNeighbors(level, pos, this.getFacing(state));
                ShelfPart newPartForSelf = ShelfPart.UNCONNECTED;
                int existingChainOnTheLeft = neighbors.left().isConnectable()
                        ? this.getAllBlocksConnectedTo(level, neighbors.left().pos()).size() : 0;
                int existingChainOnTheRight = neighbors.right().isConnectable()
                        ? this.getAllBlocksConnectedTo(level, neighbors.right().pos()).size() : 0;
                int currentChainLength = 1;
                if (this.canConnect(existingChainOnTheLeft, currentChainLength)) {
                    newPartForSelf = newPartForSelf.whenConnectedToTheLeft();
                    neighbors.left().connectToTheRight();
                    currentChainLength += existingChainOnTheLeft;
                }
                if (this.canConnect(existingChainOnTheRight, currentChainLength)) {
                    newPartForSelf = newPartForSelf.whenConnectedToTheRight();
                    neighbors.right().connectToTheLeft();
                }
                this.setPart(level, pos, newPartForSelf);
            }
        }
    }

    default boolean canConnect(int newBlocksToConnectTo, int currentChainLength) {
        return newBlocksToConnectTo > 0
                && currentChainLength + newBlocksToConnectTo <= this.getMaxChainLength();
    }

    default boolean isBeingUpdatedByNeighbor(BlockState state, BlockState oldState) {
        boolean isGettingConnected = this.getSideChainPart(state).isConnected();
        boolean hasBeenConnectedBefore = this.isConnectable(oldState)
                && this.getSideChainPart(oldState).isConnected();
        return isGettingConnected || hasBeenConnectedBefore;
    }

    default Neighbors getNeighbors(LevelAccessor level, BlockPos center, Direction facing) {
        return new Neighbors(this, level, facing, center, new HashMap<>());
    }

    default void setPart(LevelAccessor level, BlockPos pos, ShelfPart newPart) {
        BlockState state = level.getBlockState(pos);
        if (this.getSideChainPart(state) != newPart) {
            // 26.4 LevelAccessor.setBlockAndUpdate == 1.21.1 setBlock(..., 3)
            // (UPDATE_NEIGHBORS | UPDATE_CLIENTS).
            level.setBlock(pos, this.setSideChainPart(state, newPart), 3);
        }
    }

    /** 26.4 SideChainPartBlock.Neighbor, ordinary interface. */
    interface Neighbor {
        BlockPos pos();

        boolean isConnectable();

        boolean isUnconnectableOrChainEnd();

        boolean connectsTowards(ShelfPart endPart);

        default void connectToTheRight() {}

        default void connectToTheLeft() {}

        default void disconnectFromRight() {}

        default void disconnectFromLeft() {}
    }

    /** 26.4 EmptyNeighbor record. */
    final class EmptyNeighbor implements Neighbor {
        private final BlockPos pos;

        public EmptyNeighbor(BlockPos pos) {
            this.pos = pos;
        }

        @Override public BlockPos pos() { return this.pos; }
        @Override public boolean isConnectable() { return false; }
        @Override public boolean isUnconnectableOrChainEnd() { return true; }
        @Override public boolean connectsTowards(ShelfPart endPart) { return false; }
    }

    /** 26.4 Neighbors record, with the same computeIfAbsent cache. */
    final class Neighbors {
        private final ShelfChain block;
        private final LevelAccessor level;
        private final Direction facing;
        private final BlockPos center;
        private final Map<BlockPos, Neighbor> cache;

        public Neighbors(ShelfChain block, LevelAccessor level, Direction facing,
                         BlockPos center, Map<BlockPos, Neighbor> cache) {
            this.block = block;
            this.level = level;
            this.facing = facing;
            this.center = center;
            this.cache = cache;
        }

        private boolean isConnectableToThisBlock(BlockState neighbor) {
            return this.block.isConnectable(neighbor) && this.block.getFacing(neighbor) == this.facing;
        }

        private Neighbor createNewNeighbor(BlockPos pos) {
            BlockState neighbor = this.level.getBlockState(pos);
            ShelfPart part = this.isConnectableToThisBlock(neighbor)
                    ? this.block.getSideChainPart(neighbor) : null;
            return part == null ? new EmptyNeighbor(pos)
                    : new SideChainNeighbor(this.level, this.block, pos, part);
        }

        private Neighbor getOrCreateNeighbor(Direction dir, int steps) {
            return this.cache.computeIfAbsent(this.center.relative(dir, steps), this::createNewNeighbor);
        }

        public Neighbor left(int steps) {
            return this.getOrCreateNeighbor(this.facing.getClockWise(), steps);
        }

        public Neighbor right(int steps) {
            return this.getOrCreateNeighbor(this.facing.getCounterClockWise(), steps);
        }

        public Neighbor left() { return this.left(1); }
        public Neighbor right() { return this.right(1); }
    }

    /** 26.4 SideChainNeighbor record. */
    final class SideChainNeighbor implements Neighbor {
        private final LevelAccessor level;
        private final ShelfChain block;
        private final BlockPos pos;
        private final ShelfPart part;

        public SideChainNeighbor(LevelAccessor level, ShelfChain block, BlockPos pos, ShelfPart part) {
            this.level = level;
            this.block = block;
            this.pos = pos;
            this.part = part;
        }

        @Override public BlockPos pos() { return this.pos; }
        @Override public boolean isConnectable() { return true; }
        @Override public boolean isUnconnectableOrChainEnd() { return this.part.isChainEnd(); }
        @Override public boolean connectsTowards(ShelfPart endPart) {
            return this.part.isConnectionTowards(endPart);
        }

        @Override
        public void connectToTheRight() {
            this.block.setPart(this.level, this.pos, this.part.whenConnectedToTheRight());
        }

        @Override
        public void connectToTheLeft() {
            this.block.setPart(this.level, this.pos, this.part.whenConnectedToTheLeft());
        }

        @Override
        public void disconnectFromRight() {
            this.block.setPart(this.level, this.pos, this.part.whenDisconnectedFromTheRight());
        }

        @Override
        public void disconnectFromLeft() {
            this.block.setPart(this.level, this.pos, this.part.whenDisconnectedFromTheLeft());
        }
    }
}
