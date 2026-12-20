package vanillabackfill.content.block;

import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 1.21.1 StairBlock's constructor is protected; exposing it through a plain
 * subclass is the normal mod way to register an extra stair without touching
 * any vanilla class. Behaviour is entirely inherited (including the native
 * occlusion path that carries 26.4's near-plane view-blocking predicate).
 */
public class BackfillStairBlock extends StairBlock {
    public BackfillStairBlock(BlockState baseState, BlockBehaviour.Properties properties) {
        super(baseState, properties);
    }
}
