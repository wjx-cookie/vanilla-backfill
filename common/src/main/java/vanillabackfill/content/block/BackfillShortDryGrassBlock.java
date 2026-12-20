package vanillabackfill.content.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import vanillabackfill.content.BackfillTags;
import vanillabackfill.content.BackfillBlocks;

/** 26.4 ShortDryGrassBlock: centred column, bonemeal turns into tall dry grass. */
public class BackfillShortDryGrassBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<BackfillShortDryGrassBlock> CODEC = simpleCodec(BackfillShortDryGrassBlock::new);
    private static final VoxelShape SHAPE = BlockShapes.column(12.0, 0.0, 10.0);

    public BackfillShortDryGrassBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BackfillTags.SUPPORTS_DRY_VEGETATION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, BackfillBlocks.TALL_DRY_GRASS.defaultBlockState());
    }
}
