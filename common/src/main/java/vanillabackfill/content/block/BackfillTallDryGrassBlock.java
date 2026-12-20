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

/** 26.4 TallDryGrassBlock: centred column, horizontal bonemeal spread of short grass. */
public class BackfillTallDryGrassBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<BackfillTallDryGrassBlock> CODEC = simpleCodec(BackfillTallDryGrassBlock::new);
    private static final VoxelShape SHAPE = BlockShapes.column(14.0, 0.0, 16.0);

    public BackfillTallDryGrassBlock(BlockBehaviour.Properties properties) {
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
        return BonemealSpread.hasSpreadableNeighbour(level, pos, BackfillBlocks.SHORT_DRY_GRASS.defaultBlockState());
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BonemealSpread.findSpreadableNeighbour(level, pos, BackfillBlocks.SHORT_DRY_GRASS.defaultBlockState())
                .ifPresent(target -> level.setBlockAndUpdate(target, BackfillBlocks.SHORT_DRY_GRASS.defaultBlockState()));
    }
}
