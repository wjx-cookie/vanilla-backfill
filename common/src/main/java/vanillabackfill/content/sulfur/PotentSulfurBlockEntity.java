package vanillabackfill.content.sulfur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;

/** Card potent_sulfur: 26.4 PotentSulfurBlockEntity.java (decompiled) exact
 *  constants and the two server tickers, lowered onto 1.21.1's native
 *  BlockEntity / BlockEntityTicker / CompoundTag.saveAdditional chain.
 *  EFFECT_APPLICATION_FREQUENCY_TICKS 10, EFFECT_DURATION_IN_TICKS 80,
 *  EFFECT_RANGE 3.0, PARTICLE_FREQUENCY_TICKS 20, SOUND_FREQUENCY_TICKS 40,
 *  GEYSER_BASE_LAUNCH_SPEED 0.3, GEYSER_LAUNCH_FORCE 0.2, GEYSER_SALT
 *  -904011478L; save key "countdown".
 *  1.21.1 has no XoroshiroRandomSource-based geyserPositional, no
 *  ValueInput/ValueOutput, no GeyserParticleOptions and no
 *  BlockStateProperties.POTENT_SULFUR_STATE: those are explicit gaps in
 *  known_diffs.md, not silent substitutions. */
public final class PotentSulfurBlockEntity extends BlockEntity {
    public static final int EFFECT_APPLICATION_FREQUENCY_TICKS = 10;
    public static final float EFFECT_DURATION_IN_SECONDS = 4.0F;
    public static final int EFFECT_DURATION_IN_TICKS = 80;
    public static final float EFFECT_RANGE = 3.0F;
    public static final int PARTICLE_FREQUENCY_TICKS = 20;
    public static final int SOUND_FREQUENCY_TICKS = 40;
    public static final float GEYSER_BASE_LAUNCH_SPEED = 0.3F;
    public static final float GEYSER_LAUNCH_FORCE = 0.2F;
    public static final long GEYSER_SALT = -904011478L;
    public static final int ALLOWED_WATER_BLOCKS_ABOVE = 4;

    public int waitingCountdown = -1;
    public long eruptionTick = -1L;

    public PotentSulfurBlockEntity(BlockPos pos, BlockState state) {
        super(SulfurRegistries.POTENT_SULFUR_BLOCK_ENTITY, pos, state);
    }

    /** 1.21.1 BlockEntity.saveAdditional(CompoundTag, HolderLookup.Provider)
     *  is the exact native save chain (26.4 uses ValueOutput/ValueInput). */
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("countdown", this.waitingCountdown);
    }

    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.waitingCountdown = tag.getInt("countdown");
    }

    @Override public void setLevel(Level level) {
        super.setLevel(level);
        if (this.eruptionTick == -1L) this.eruptionTick = level.getGameTime();
    }

    /** 26.4 SERVER_NAUSEA_EFFECT_TICKER: every 10 ticks, living entities
     *  within EFFECT_RANGE of the noxious-gas source get CONFUSION for 80
     *  ticks (amplifier 0, ambient true, visible true). */
    public static final BlockEntityTicker<PotentSulfurBlockEntity> SERVER_NAUSEA_EFFECT_TICKER =
        (level, pos, state, be) -> {
            if (level.getGameTime() % EFFECT_APPLICATION_FREQUENCY_TICKS != 0L) return;
            AABB area = new AABB(pos).inflate(EFFECT_RANGE);
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, area)) {
                entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION,
                        EFFECT_DURATION_IN_TICKS, 0, true, true));
            }
        };

    /** 26.4 SERVER_WAITING_COUNTDOWN_TICKER: every 20 ticks, decrement the
     *  countdown and flip DORMANT <-> ERUPTING; entering DORMANT emits
     *  GameEvent.BLOCK_DEACTIVATE. The exact 26.4 countdown formula uses
     *  10*(waterBlocks-1)+rand(15..30) for DORMANT and
     *  (waterBlocks-1)+rand(1..2) otherwise. */
    public static final BlockEntityTicker<PotentSulfurBlockEntity> SERVER_WAITING_COUNTDOWN_TICKER =
        (level, pos, state, be) -> {
            if (level.getGameTime() % PARTICLE_FREQUENCY_TICKS != 0L) return;
            int waterBlocks = ALLOWED_WATER_BLOCKS_ABOVE - 1;
            boolean dormant = state.getValue(PotentSulfurBlock.STATE) == PotentSulfurState.DORMANT;
            if (be.waitingCountdown <= 0) {
                be.waitingCountdown = dormant
                    ? 10 * (waterBlocks - 1) + level.getRandom().nextIntBetweenInclusive(15, 30)
                    : waterBlocks - 1 + level.getRandom().nextIntBetweenInclusive(1, 2);
            }
            if (be.waitingCountdown > 0) be.waitingCountdown--;
            if (be.waitingCountdown == 0) {
                PotentSulfurState next = dormant
                    ? PotentSulfurState.ERUPTING : PotentSulfurState.DORMANT;
                level.setBlockAndUpdate(pos, state.setValue(PotentSulfurBlock.STATE, next));
                if (next == PotentSulfurState.DORMANT) {
                    level.gameEvent(GameEvent.BLOCK_DEACTIVATE, pos, GameEvent.Context.of(state));
                }
            }
        };
}
