package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Cards short_dry_grass and tall_dry_grass: 26.4 ShortDryGrassBlock (46
 * lines) and TallDryGrassBlock (47 lines), both extending DryVegetationBlock
 * (mayPlaceOn uses SUPPORTS_DRY_VEGETATION). The pair converts: short bonemeal
 * turns into tall, tall bonemeal spreads short grass to a shuffled horizontal
 * neighbour. Both animateTick call
 * AmbientDesertBlockSoundsPlayer.playAmbientDryGrassSounds.
 *
 * Block.column(12,0,10) -> Shapes.box(2,0,2,14,10,14) and
 * Block.column(14,0,16) -> Shapes.box(1,0,1,15,16,15) are exact algebraic
 * expansions of the 26.4 source (half sizes 6 and 7 around BLOCK_CENTER 8).
 */
public final class DryGrass {
    private DryGrass() {}

    public static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_YELLOW)
                .replaceable()
                .noCollission()
                .instabreak()
                .sound(net.minecraft.world.level.block.SoundType.GRASS)
                .ignitedByLava()
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY);
    }

    /** 26.4 ShortDryGrassBlock. */
    public static final class Short extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {
        public static final MapCodec<Short> CODEC = simpleCodec(Short::new);
        private static final VoxelShape SHAPE = Shapes.box(2.0, 0.0, 2.0, 14.0, 10.0, 14.0);

        public Short(BlockBehaviour.Properties properties) { super(properties); }
        @Override public MapCodec<Short> codec() { return CODEC; }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(VegetationTags.SUPPORTS_DRY_VEGETATION);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            AmbientDryGrassSound.playAmbientDryGrassSounds(level, pos, random);
        }

        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return true; }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            level.setBlockAndUpdate(pos, VegetationBlocks.get("tall_dry_grass").defaultBlockState());
        }
    }

    /** 26.4 TallDryGrassBlock. */
    public static final class Tall extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {
        public static final MapCodec<Tall> CODEC = simpleCodec(Tall::new);
        private static final VoxelShape SHAPE = Shapes.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

        public Tall(BlockBehaviour.Properties properties) { super(properties); }
        @Override public MapCodec<Tall> codec() { return CODEC; }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(VegetationTags.SUPPORTS_DRY_VEGETATION);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            AmbientDryGrassSound.playAmbientDryGrassSounds(level, pos, random);
        }

        @Override
        public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return BonemealSpread.hasSpreadableNeighbourPos(level, pos,
                    VegetationBlocks.get("short_dry_grass").defaultBlockState());
        }

        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }

        @Override
        public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockState shortState = VegetationBlocks.get("short_dry_grass").defaultBlockState();
            BonemealSpread.findSpreadableNeighbourPos(level, pos, shortState)
                    .ifPresent(target -> level.setBlockAndUpdate(target, shortState));
        }
    }
}
