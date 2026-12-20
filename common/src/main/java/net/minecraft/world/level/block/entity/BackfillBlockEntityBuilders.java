package net.minecraft.world.level.block.entity;

import com.mojang.datafixers.types.Type;
import java.util.Set;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.21.1 declares BlockEntityType.BlockEntitySupplier package-private, so
 * outside code cannot target Builder.of(...) with a method reference. This
 * helper lives in the same package and exposes a BiFunction-based entry
 * point; the resulting BlockEntityType is identical to
 * {@code BlockEntityType.Builder.of(...).build(type)} (build() calls exactly
 * this constructor). No vanilla class is modified.
 */
public final class BackfillBlockEntityBuilders {
    private BackfillBlockEntityBuilders() {}

    public static <T extends BlockEntity> BlockEntityType<T> create(
            BiFunction<BlockPos, BlockState, T> factory, Set<Block> validBlocks, Type<?> type) {
        return new BlockEntityType<>(factory::apply, validBlocks, type);
    }

    /** 1.21.1 ChestBlockEntity's (BlockEntityType, pos, state) constructor
     *  is protected; ChestBlock.newBlockEntity hardcodes BlockEntityType.CHEST.
     *  Copper-chest blocks override newBlockEntity with their own type, so
     *  this same-package entry point is needed. No vanilla class is modified. */
    public static ChestBlockEntity createChestEntity(
            BlockEntityType<?> type, BlockPos pos, BlockState state) {
        return new ChestBlockEntity(type, pos, state);
    }
}
