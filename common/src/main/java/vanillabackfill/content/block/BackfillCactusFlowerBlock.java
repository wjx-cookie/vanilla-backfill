package vanillabackfill.content.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 26.4 CactusFlowerBlock: centred column, tag override or CENTER support. */
public class BackfillCactusFlowerBlock extends BushBlock {
    public static final MapCodec<BackfillCactusFlowerBlock> CODEC = simpleCodec(BackfillCactusFlowerBlock::new);
    private static final VoxelShape SHAPE = BlockShapes.column(14.0, 0.0, 12.0);

    public BackfillCactusFlowerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(vanillabackfill.content.BackfillTags.SUPPORT_OVERRIDE_CACTUS_FLOWER) || state.isFaceSturdy(level, pos, Direction.UP, SupportType.CENTER);
    }
}
