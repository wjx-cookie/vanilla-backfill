package vanillabackfill.content.speleothem;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/** Card icicle: 26.4 IcicleBlock.txt / .java, method for method.
 *  MAX_GROWING_LENGTH 4, BREAKS_IF_ABOVE_LIGHT_LEVEL 4, drip probability
 *  0.02, ONLY_GROW_STALACTITES, shouldMergeTips false, landing sound 1055.
 *  26.4 EnvironmentAttributes.WATER_EVAPORATES has no 1.21.1 carrier; the
 *  equivalent native `Level.dimensionType().ultraWarm()` is used and
 *  recorded in docs/known_diffs.md. The 1055 level event is carried by the
 *  exact `block.icicle.land` SoundEvent (see SpeleothemBlock). */
public final class IcicleBlock extends SpeleothemBlock {
    public static final MapCodec<IcicleBlock> CODEC = simpleCodec(
            p -> new IcicleBlock(Blocks.PACKED_ICE.defaultBlockState(), p));
    private static final int MAX_GROWING_LENGTH = 4;
    private static final int BREAKS_IF_ABOVE_LIGHT_LEVEL = 4;
    private static final BooleanProperty ATTACHED = BlockStateProperties.ATTACHED;
    private static final List<Direction> ONLY_GROW_STALACTITES = List.of(Direction.DOWN);
    private static final float DRIP_PROBABILITY_PER_ANIMATE_TICK = 0.02F;

    /** 26.4 BlockTags.MELTS_ICICLE_ABOVE (values: magma_block). */
    public static final TagKey<Block> MELTS_ICICLE_ABOVE =
            TagKey.create(Registries.BLOCK, vanillabackfill.content.Speleothems.vanilla("melts_icicle_above"));

    public IcicleBlock(BlockState blockToGrowOn, BlockBehaviour.Properties properties) {
        super(blockToGrowOn, properties);
        this.registerDefaultState(this.defaultBlockState().setValue(ATTACHED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ATTACHED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        if (state == null) {
            return null;
        }
        boolean attached = isStalactiteStartPos(state, context.getLevel(), context.getClickedPos())
                || isStalagmiteStartPos(state, context.getLevel(), context.getClickedPos());
        return state.setValue(ATTACHED, attached);
    }

    /** 26.4's fallOn -> super.fallOnDamage is already the native fallOn in
     *  SpeleothemBlock; no override needed on 1.21.1. */

    @Override
    protected SoundEvent getLandingSound() {
        return SpeleothemSounds.get("block.icicle.land");
    }

    @Override
    protected int getMaxGrowthLength() {
        return MAX_GROWING_LENGTH;
    }

    @Override
    protected boolean canGrow(LevelReader level, BlockPos pos) {
        return super.canGrow(level, pos) && !this.wouldMelt(level, pos) && isStalactite(level.getBlockState(pos));
    }

    @Override
    protected boolean shouldMergeTips() {
        return false;
    }

    @Override
    protected List<Direction> getNaturalGrowthDirections() {
        return ONLY_GROW_STALACTITES;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (isFreeHangingStalactite(state) && random.nextFloat() <= DRIP_PROBABILITY_PER_ANIMATE_TICK) {
            this.spawnDripParticle(level, pos, state, pos.above(), null);
        }
    }

    @Override
    protected @Nullable ParticleOptions getDripParticle(Level level, @Nullable net.minecraft.world.level.material.Fluid fluidAbove, BlockPos posAbove) {
        return new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SNOW.defaultBlockState());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!this.isStartPos(state, level, pos) && this.wouldMelt(level, pos)) {
            if (!isStalagmite(state) && (!isTip(state, true) || level.getBlockState(pos.below()).isAir())) {
                spawnFallingStalactite(state, level, pos);
            } else {
                level.destroyBlock(pos, true);
            }
        } else {
            super.randomTick(state, level, pos, random);
        }
    }

    private boolean isStartPos(BlockState state, LevelReader level, BlockPos pos) {
        return isStalactiteStartPos(state, level, pos) || isStalagmiteStartPos(state, level, pos);
    }

    private boolean wouldMelt(LevelReader level, BlockPos pos) {
        // 26.4 environmentAttributes().getValue(WATER_EVAPORATES, pos)
        // is carried by 1.21.1's ultraWarm dimension flag.
        boolean waterEvaporates = level instanceof Level l && l.dimensionType().ultraWarm();
        return waterEvaporates || this.isTooBright(level, pos) || this.isAboveMeltingBlock(level, pos);
    }

    private boolean isAboveMeltingBlock(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(MELTS_ICICLE_ABOVE)
                || level.getBlockState(pos.below(2)).is(MELTS_ICICLE_ABOVE);
    }

    private boolean isTooBright(LevelReader level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos) > BREAKS_IF_ABOVE_LIGHT_LEVEL;
    }
}
