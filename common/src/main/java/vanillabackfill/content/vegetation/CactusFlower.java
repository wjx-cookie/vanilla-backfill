package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Card cactus_flower: 26.4 CactusFlowerBlock (29 lines) for shape and
 * mayPlaceOn, plus the card's "bonemeal feature placer" expectation built
 * from the shared BonemealableFeaturePlacerBlock.txt base (26.4's
 * BonemealableFeaturePlacerBlock, 44 lines).
 *
 * Verified difference (written to known_diffs.md): 26.4's own
 * CactusFlowerBlock does NOT implement BonemealableBlock; the bonemeal
 * behaviour is a card requirement. The only 26.4 feature key tied to cactus
 * flowers is VegetationFeatures.CACTUS ("minecraft:cactus"), whose
 * block_column layers place cactus plus a cactus_flower tip, so that is the
 * "corresponding feature" placed one block above.
 *
 * 26.4 Registries.FEATURE (data-driven ResourceKey<Feature>) maps to 1.21.1
 * Registries.CONFIGURED_FEATURE; the lookup below is the same pattern as the
 * already-landed PaleMossBlocks.FeaturePlacerMoss.
 */
public final class CactusFlower extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {

    public static final MapCodec<CactusFlower> CODEC = simpleCodec(CactusFlower::new);
    private static final VoxelShape SHAPE = Shapes.box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0);
    private static final ResourceKey<ConfiguredFeature<?, ?>> FEATURE =
            ResourceKey.create(Registries.CONFIGURED_FEATURE,
                    vanillabackfill.content.Vegetation.vanilla("cactus"));

    public CactusFlower(BlockBehaviour.Properties properties) { super(properties); }
    @Override public MapCodec<CactusFlower> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** 26.4 CactusFlowerBlock.mayPlaceOn: tag override OR CENTER-sturdy face.
     *  1.21.1 natively has SupportType.CENTER, so this is exact. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        BlockState below = level.getBlockState(pos);
        return below.is(VegetationTags.SUPPORT_OVERRIDE_CACTUS_FLOWER)
                || below.isFaceSturdy(level, pos, Direction.UP, SupportType.CENTER);
    }

    @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockState(pos.above()).isAir();
    }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
    @Override public BonemealableBlock.Type getType() { return BonemealableBlock.Type.NEIGHBOR_SPREADER; }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        Optional<Holder.Reference<ConfiguredFeature<?, ?>>> feature =
                level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(FEATURE);
        if (feature.isPresent()) {
            feature.get().value().place(level, level.getChunkSource().getGenerator(), random, pos.above());
        }
    }

    public static CactusFlower create() {
        return new CactusFlower(BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.COLOR_PINK)
                .noCollission()
                .instabreak()
                .ignitedByLava()
                .sound(SoundType.GRASS)  // 26.4 CACTUS_FLOWER sound set: see known_diffs
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }
}
