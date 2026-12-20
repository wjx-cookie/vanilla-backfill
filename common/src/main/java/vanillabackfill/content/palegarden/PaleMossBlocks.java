package vanillabackfill.content.palegarden;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;

/** Card pale_moss_blocks: Blocks.txt [47]-[49]. */
public final class PaleMossBlocks {
    private PaleMossBlocks() {}

    public static void create(Map<String, Block> out) {
        Block moss = new FeaturePlacerMoss(BlockBehaviour.Properties.of().ignitedByLava()
                .mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.1F).sound(SoundType.MOSS)
                .pushReaction(PushReaction.DESTROY));
        Block carpet = new MossyCarpet(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY)
                .strength(0.1F).sound(SoundType.MOSS_CARPET).pushReaction(PushReaction.DESTROY).noOcclusion());
        Block hanging = new HangingMoss(BlockBehaviour.Properties.of().ignitedByLava()
                .mapColor(MapColor.COLOR_LIGHT_GRAY).noCollission().sound(SoundType.MOSS_CARPET)
                .pushReaction(PushReaction.DESTROY));
        out.put("pale_moss_block", moss);
        out.put("pale_moss_carpet", carpet);
        out.put("pale_hanging_moss", hanging);
    }

    /** 26.4 BonemealableFeaturePlacerBlock(PALE_MOSS_PATCH_BONEMEAL). */
    public static final class FeaturePlacerMoss extends Block implements BonemealableBlock {
        public static final MapCodec<FeaturePlacerMoss> CODEC = simpleCodec(FeaturePlacerMoss::new);
        private static final ResourceKey<ConfiguredFeature<?, ?>> FEATURE =
                ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        vanillabackfill.content.PaleGarden.vanilla("pale_moss_patch_bonemeal"));

        public FeaturePlacerMoss(BlockBehaviour.Properties properties) { super(properties); }

        @Override protected MapCodec<? extends Block> codec() { return CODEC; }

        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            return level.getBlockState(pos.above()).isAir();
        }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return true;
        }
        @Override public BonemealableBlock.Type getType() { return BonemealableBlock.Type.NEIGHBOR_SPREADER; }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            Optional<Holder.Reference<ConfiguredFeature<?, ?>>> feature =
                    level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getHolder(FEATURE);
            if (feature.isPresent()) {
                feature.get().value().place(level, level.getChunkSource().getGenerator(), random, pos.above());
            }
        }
    }

    /** 26.4 MossyCarpetBlock: 1/16 high carpet shape, no occlusion. */
    public static final class MossyCarpet extends Block {
        public static final MapCodec<MossyCarpet> CODEC = simpleCodec(MossyCarpet::new);
        private static final VoxelShape SHAPE = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.0625, 1.0);
        public MossyCarpet(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) { return SHAPE; }
    }

    /** 26.4 HangingMossBlock: hanging, no collision. */
    public static final class HangingMoss extends Block {
        public static final MapCodec<HangingMoss> CODEC = simpleCodec(HangingMoss::new);
        private static final VoxelShape SHAPE = Shapes.box(0.125, 0.0, 0.125, 0.875, 1.0, 0.875);
        public HangingMoss(BlockBehaviour.Properties properties) { super(properties); }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) { return SHAPE; }
    }
}
