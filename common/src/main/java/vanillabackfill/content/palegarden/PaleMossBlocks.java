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

    /** 26.4 HangingMossBlock, line-for-line: TIP state, two shapes, ambient
     *  idle sound, survival, tip update, scheduled destruction and bonemeal
     *  growth. 1.21.1 updateShape has no ScheduledTickAccess; the same
     *  scheduleTick(pos, this, 1) is called on its LevelAccessor. */
    public static final class HangingMoss extends Block implements BonemealableBlock {
        public static final MapCodec<HangingMoss> CODEC = simpleCodec(HangingMoss::new);
        private static final VoxelShape SHAPE_BASE = Shapes.box(0.0625, 0.0, 0.0625, 0.9375, 1.0, 0.9375);
        private static final VoxelShape SHAPE_TIP = Shapes.box(0.0625, 0.125, 0.0625, 0.9375, 1.0, 0.9375);
        /** 26.4 BlockStateProperties.TIP ("tip"); 1.21.1 lacks it. */
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty TIP =
                net.minecraft.world.level.block.state.properties.BooleanProperty.create("tip");

        public HangingMoss(BlockBehaviour.Properties properties) {
            super(properties);
            this.registerDefaultState(this.stateDefinition.any().setValue(TIP, true));
        }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(
                net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(TIP);
        }
        @Override protected VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
                BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
            return state.getValue(TIP) ? SHAPE_TIP : SHAPE_BASE;
        }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(500) == 0) {
                BlockState above = level.getBlockState(pos.above());
                if (above.is(vanillabackfill.content.palegarden.PaleGardenTags.PALE_OAK_LOGS)
                        || above.is(PaleGardenBlocks.get("pale_oak_leaves"))) {
                    level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                            Sounds.get("block.pale_hanging_moss.idle"),
                            net.minecraft.sounds.SoundSource.AMBIENT, 1.0F, 1.0F, false);
                }
            }
        }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            return canStayAtPosition(level, pos);
        }
        private boolean canStayAtPosition(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            BlockPos neighbourPos = pos.relative(net.minecraft.core.Direction.UP);
            BlockState neighbour = level.getBlockState(neighbourPos);
            return net.minecraft.world.level.block.MultifaceBlock.canAttachTo(
                    level, net.minecraft.core.Direction.UP, neighbourPos, neighbour) || neighbour.is(this);
        }
        @Override protected BlockState updateShape(BlockState state, net.minecraft.core.Direction direction,
                BlockState neighbourState, net.minecraft.world.level.LevelAccessor level,
                BlockPos pos, BlockPos neighbourPos) {
            if (!canStayAtPosition(level, pos)) level.scheduleTick(pos, this, 1);
            return state.setValue(TIP, !level.getBlockState(pos.below()).is(this));
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!canStayAtPosition(level, pos)) level.destroyBlock(pos, true);
        }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
            BlockPos growPos = getTip(level, pos).below();
            // 26.4 LevelReader.isInsideBuildHeight(BlockPos); 1.21.1 has
            // LevelHeightAccessor min/max instead.
            return level.getBlockState(growPos).isAir()
                    && growPos.getY() >= level.getMinBuildHeight()
                    && growPos.getY() < level.getMaxBuildHeight();
        }
        public BlockPos getTip(net.minecraft.world.level.BlockGetter level, BlockPos pos) {
            BlockPos.MutableBlockPos forwardPos = pos.mutable();
            BlockState forwardState;
            do {
                forwardPos.move(net.minecraft.core.Direction.DOWN);
                forwardState = level.getBlockState(forwardPos);
            } while (forwardState.is(this));
            return forwardPos.relative(net.minecraft.core.Direction.UP).immutable();
        }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
            return true;
        }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            BlockPos tipPos = getTip(level, pos).below();
            if (level.getBlockState(tipPos).isAir()) {
                level.setBlockAndUpdate(tipPos, state.setValue(TIP, true));
            }
        }
    }
}
