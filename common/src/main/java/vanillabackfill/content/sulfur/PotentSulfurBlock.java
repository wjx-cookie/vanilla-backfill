package vanillabackfill.content.sulfur;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** Card potent_sulfur: 26.4 PotentSulfurBlock.java (decompiled) is a
 *  BaseEntityBlock with STATE = BlockStateProperties.POTENT_SULFUR_STATE,
 *  ALLOWED_WATER_BLOCKS_ABOVE = 4, newBlockEntity and getTicker picking the
 *  nausea / waiting-countdown / launch / client tickers by state.
 *  1.21.1 HAS BaseEntityBlock, createTickerHelper, EnumProperty.create,
 *  StateDefinition.Builder.add and BlockEntityTicker: exact native carriers
 *  for the block + block-entity + ticker chain. The geyser particle/sound
 *  and the ValueInput/ValueOutput-based save chain are explicit gaps. */
public final class PotentSulfurBlock extends BaseEntityBlock {
    public static final int ALLOWED_WATER_BLOCKS_ABOVE = 4;
    public static final EnumProperty<PotentSulfurState> STATE =
        EnumProperty.create("state", PotentSulfurState.class);

    public PotentSulfurBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STATE, PotentSulfurState.DRY));
    }

    /** 1.21.1 BaseEntityBlock.codec() is an abstract MapCodec hook. */
    @Override protected MapCodec<? extends BaseEntityBlock> codec() {
        return BlockBehaviour.simpleCodec(PotentSulfurBlock::new);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    /** 26.4's two geyser tags (BlockTags.CAUSES_*_GEYSER_ERUPTIONS) have no
     *  1.21.1 field, but TagKey is the native data-driven carrier and the
     *  injector lands the exact 26.4 tag json into data/minecraft/tags/block/. */
    public static final TagKey<Block> CAUSES_CONTINUOUS_GEYSER_ERUPTIONS =
        TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("causes_continuous_geyser_eruptions"));
    public static final TagKey<Block> CAUSES_PERIODIC_GEYSER_ERUPTIONS =
        TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("causes_periodic_geyser_eruptions"));

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PotentSulfurBlockEntity(pos, state);
    }

    /** 26.4 validBlockState, exactly: DRY without a water source above,
     *  CONTINUOUS / DORMANT for the two geyser tags, else WET. */
    public static BlockState validBlockState(BlockState state, LevelReader level, BlockPos pos) {
        if (!level.getFluidState(pos.above()).isSourceOfType(Fluids.WATER)) {
            return state.setValue(STATE, PotentSulfurState.DRY);
        }
        BlockState below = level.getBlockState(pos.below());
        if (below.is(CAUSES_CONTINUOUS_GEYSER_ERUPTIONS) && isSourceIfFluid(below)) {
            return state.setValue(STATE, PotentSulfurState.CONTINUOUS);
        }
        if (below.is(CAUSES_PERIODIC_GEYSER_ERUPTIONS) && isSourceIfFluid(below)) {
            boolean isGeyser = state.getValue(STATE) == PotentSulfurState.ERUPTING
                || state.getValue(STATE) == PotentSulfurState.DORMANT;
            if (!isGeyser && level.getBlockEntity(pos) instanceof PotentSulfurBlockEntity be) {
                be.waitingCountdown = -1; // 26.4 resetCountdown()
            }
            return state.getValue(STATE) == PotentSulfurState.ERUPTING
                ? state : state.setValue(STATE, PotentSulfurState.DORMANT);
        }
        return state.setValue(STATE, PotentSulfurState.WET);
    }

    private static boolean isSourceIfFluid(BlockState state) {
        FluidState fluid = state.getFluidState();
        return fluid.isEmpty() || fluid.isSource();
    }

    /** 26.4's 8-arg updateShape -> 1.21.1's native 6-arg hook. */
    @Override protected BlockState updateShape(BlockState state, Direction direction,
            BlockState neighbourState, net.minecraft.world.level.LevelAccessor level,
            BlockPos pos, BlockPos neighbourPos) {
        return validBlockState(state, level, pos);
    }

    @Override public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return validBlockState(this.defaultBlockState(), ctx.getLevel(), ctx.getClickedPos());
    }

    /** 26.4 onPlace: blockEvent(0,0), the exact start sound and BLOCK_ACTIVATE. */
    @Override protected void onPlace(BlockState state, Level level, BlockPos pos,
            BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        PotentSulfurState st = state.getValue(STATE);
        if (st == PotentSulfurState.ERUPTING || st == PotentSulfurState.CONTINUOUS) {
            level.blockEvent(pos, this, 0, 0);
            level.playSound(null, pos,
                SulfurRegistries.sound(st == PotentSulfurState.CONTINUOUS
                    ? "block.potent_sulfur.geyser_continuous_eruption"
                    : "block.potent_sulfur.geyser_eruption"),
                SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(GameEvent.BLOCK_ACTIVATE, pos, GameEvent.Context.of(state));
        }
    }

    /** 26.4 animateTick: two bubble bursts at y+1 and a 1/10 noxious-gas
     *  ambient sound, only for non-DRY states with a water source above. */
    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(STATE) == PotentSulfurState.DRY) return;
        if (!level.getFluidState(pos.above()).isSourceOfType(Fluids.WATER)) return;
        spawnBubbles(level, random, pos.getX(), pos.getY() + 1, pos.getZ());
        spawnBubbles(level, random, pos.getX(), pos.getY() + 1, pos.getZ());
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                SulfurRegistries.sound("block.potent_sulfur.noxious_gas"),
                SoundSource.AMBIENT, 1.0F, 1.0F, false);
        }
    }

    private static void spawnBubbles(Level level, RandomSource random, double x, double y, double z) {
        level.addAlwaysVisibleParticle(ParticleTypes.BUBBLE,
            x + random.nextFloat(), y + random.nextFloat(), z + random.nextFloat(),
            0.0, 0.0, 0.0);
    }

    /** 26.4 triggerEvent: eruptionTick = level.getGameTime(). */
    @Override protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int b0, int b1) {
        if (level.getBlockEntity(pos) instanceof PotentSulfurBlockEntity be) {
            be.eruptionTick = level.getGameTime();
        }
        return true;
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        PotentSulfurState st = state.getValue(STATE);
        if (level.isClientSide) {
            return createTickerHelper(type, SulfurRegistries.POTENT_SULFUR_BLOCK_ENTITY,
                (l, p, s2, be) -> {
                    if (st == PotentSulfurState.DRY) return;
                    PotentSulfurBlockEntity.CLIENT_NOXIOUS_GAS_TICKER.tick(l, p, s2, be);
                    if (st == PotentSulfurState.ERUPTING || st == PotentSulfurState.CONTINUOUS) {
                        PotentSulfurBlockEntity.clientGeyserPlumeTicker(
                            SulfurRegistries.sound(st == PotentSulfurState.CONTINUOUS
                                ? "block.potent_sulfur.geyser_continuous_eruption"
                                : "block.potent_sulfur.geyser_eruption"))
                            .tick(l, p, s2, be);
                    }
                });
        }
        return createTickerHelper(type, SulfurRegistries.POTENT_SULFUR_BLOCK_ENTITY,
            (l, p, s2, be) -> {
                PotentSulfurBlockEntity.SERVER_NAUSEA_EFFECT_TICKER.tick(l, p, s2, be);
                if (st == PotentSulfurState.DORMANT || st == PotentSulfurState.ERUPTING) {
                    PotentSulfurBlockEntity.SERVER_WAITING_COUNTDOWN_TICKER.tick(l, p, s2, be);
                }
                if (st == PotentSulfurState.ERUPTING || st == PotentSulfurState.CONTINUOUS) {
                    PotentSulfurBlockEntity.LAUNCH_ENTITY_TICKER.tick(l, p, s2, be);
                }
            });
    }
}
