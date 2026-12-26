package vanillabackfill.content.sulfur;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Card potent_sulfur: 26.4 PotentSulfurBlockEntity.java (decompiled) exact
 *  constants and the two server tickers, lowered onto 1.21.1's native
 *  BlockEntity / BlockEntityTicker / CompoundTag.saveAdditional chain.
 *  EFFECT_APPLICATION_FREQUENCY_TICKS 10, EFFECT_DURATION_IN_TICKS 80,
 *  EFFECT_RANGE 3.0, PARTICLE_FREQUENCY_TICKS 20, SOUND_FREQUENCY_TICKS 40,
 *  GEYSER_BASE_LAUNCH_SPEED 0.3, GEYSER_LAUNCH_FORCE 0.2, GEYSER_SALT
 *  -904011478L; save key "countdown".
 *  1.21.1 HAS XoroshiroRandomSource.forkPositional().at(BlockPos), so
 *  geyserPositional() is now exact. Still absent: ValueInput/ValueOutput,
 *  GeyserParticleOptions and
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
                // 26.4 geyserPositional(ServerLevel, BlockPos) exactly:
                // new XoroshiroRandomSource(level.getSeed() ^ GEYSER_SALT)
                //     .forkPositional().at(pos)
                RandomSource geyserPositional =
                    geyserPositional((net.minecraft.server.level.ServerLevel) level, pos);
                if (dormant) {
                    be.waitingCountdown = 10 * (waterBlocks - 1)
                        + geyserPositional.nextIntBetweenInclusive(15, 30);
                } else {
                    geyserPositional.nextInt();
                    be.waitingCountdown = waterBlocks - 1
                        + geyserPositional.nextIntBetweenInclusive(1, 2);
                }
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

    /** 26.4 PotentSulfurBlockEntity.geyserPositional, on 1.21.1's exact
     *  native XoroshiroRandomSource.forkPositional().at(BlockPos). */
    public static RandomSource geyserPositional(net.minecraft.server.level.ServerLevel level,
            BlockPos pos) {
        return new XoroshiroRandomSource(level.getSeed() ^ GEYSER_SALT)
                .forkPositional().at(pos);
    }

    /** 26.4 LAUNCH_ENTITY_TICKER, method for method on 1.21.1's native
     *  BlockEntityTicker / Entity / AABB / getDeltaMovement chain.
     *  Exact 26.4 values: GEYSER_BASE_LAUNCH_SPEED 0.3F + waterBlocks*0.1,
     *  GEYSER_LAUNCH_FORCE 0.2F, 6*waterBlocks unobstructed height,
     *  EFFECT_PREDICATE = NO_SPECTATORS.and(ENTITY_STILL_ALIVE).
     *  Explicit gaps (documented): 26.4 checkFallDistanceAccumulation,
     *  canSimulateMovement and EntityTypeTags.NOT_AFFECTED_BY_GEYSERS have
     *  no 1.21.1 counterpart; the flight check uses Player.getAbilities()
     *  .flying and isPassenger() which are native. */
    public static final BlockEntityTicker<PotentSulfurBlockEntity> LAUNCH_ENTITY_TICKER =
        (level, pos, state, be) -> {
            BlockPos source = findNoxiousGasSourceBlock(level, pos);
            if (source == null) return;
            int waterBlocks = source.getY() - pos.getY() - 1;
            int height = getUnobstructedBlockCount(level, pos.above(), waterBlocks);
            AABB area = new AABB(pos.above()).expandTowards(0.0, height - 1, 0.0);
            for (Entity e : level.getEntitiesOfClass(Entity.class, area,
                    EntitySelector.NO_SPECTATORS.and(EntitySelector.ENTITY_STILL_ALIVE))) {
                Vec3 velocity = e.getDeltaMovement();
                if (e instanceof Player player && player.getAbilities().flying) continue;
                if (e.isPassenger()) continue;
                if (velocity.y < GEYSER_BASE_LAUNCH_SPEED + waterBlocks * 0.1F) {
                    e.addDeltaMovement(new Vec3(0.0, GEYSER_LAUNCH_FORCE, 0.0));
                }
            }
        };

    /** 26.4 CLIENT_NOXIOUS_GAS_TICKER: every 20 ticks spawn a gas-cloud
     *  particle at the noxious-gas source. 26.4's
     *  ParticleTypes.NOXIOUS_GAS_CLOUD has no 1.21.1 twin; the nearest
     *  native particle is used and recorded as an explicit reduction. */
    public static final BlockEntityTicker<PotentSulfurBlockEntity> CLIENT_NOXIOUS_GAS_TICKER =
        (level, pos, state, be) -> {
            if (level.getGameTime() % PARTICLE_FREQUENCY_TICKS != 0L) return;
            BlockPos source = findNoxiousGasSourceBlock(level, pos);
            if (source != null) {
                Vec3 at = Vec3.atCenterOf(source);
                level.addParticle(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 0.0, 0.0, 0.0);
            }
        };

    /** 26.4 CLIENT_GEYSER_PLUME_TICKER.apply(SoundEvent) -> a ticker that
     *  every 20 ticks spawns the plume and every 40 ticks plays the exact
     *  active-eruption sound; eruptionTime = gameTime - eruptionTick. */
    public static BlockEntityTicker<PotentSulfurBlockEntity> clientGeyserPlumeTicker(
            net.minecraft.sounds.SoundEvent sound) {
        return (level, pos, state, be) -> {
            BlockPos source = findNoxiousGasSourceBlock(level, pos);
            if (source == null) return;
            long eruptionTime = level.getGameTime() - be.eruptionTick;
            if (eruptionTime % PARTICLE_FREQUENCY_TICKS == 0L) {
                // 26.4 GeyserParticleOptions(ParticleTypes.GEYSER,
                // waterBlocks) has no 1.21.1 counterpart: native BUBBLE
                // used, recorded in known_diffs.md.
                level.addParticle(ParticleTypes.BUBBLE,
                    source.getX() + 0.5, source.getY(), source.getZ() + 0.5,
                    0.0, 0.0, 0.0);
            }
            if (eruptionTime % SOUND_FREQUENCY_TICKS == 0L) {
                level.playLocalSound(source.getX() + 0.5, source.getY() + 0.5,
                    source.getZ() + 0.5, sound,
                    net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F, false);
            }
        };
    }

    /** 26.4 getUnobstructedBlockCount: 6*waterBlocks scan with
     *  isGeyserPassableBlock; the exact same rule on 1.21.1's native
     *  getCollisionShape(..., CollisionContext). */
    private static int getUnobstructedBlockCount(net.minecraft.world.level.Level level,
            BlockPos pos, int waterBlocks) {
        int height = 6 * waterBlocks;
        CollisionContext ctx = CollisionContext.empty();
        for (int i = 0; i < height; i++) {
            BlockPos cur = pos.above(i);
            BlockState st = level.getBlockState(cur);
            if (!isGeyserPassableBlock(st, level, cur, ctx)) return i;
        }
        return height;
    }

    private static boolean isGeyserPassableBlock(BlockState state,
            net.minecraft.world.level.Level level, BlockPos pos, CollisionContext ctx) {
        return state.isAir() || state.is(Blocks.WATER)
                || state.getCollisionShape(level, pos, ctx).isEmpty();
    }

    /** 26.4 findNoxiousGasSourceBlock: scan at most
     *  ALLOWED_WATER_BLOCKS_ABOVE+1 water-source blocks above the sulfur. */
    private static @org.jetbrains.annotations.Nullable BlockPos findNoxiousGasSourceBlock(
            net.minecraft.world.level.Level level, BlockPos origin) {
        int maxY = origin.getY() + ALLOWED_WATER_BLOCKS_ABOVE + 1;
        CollisionContext ctx = CollisionContext.empty();
        BlockPos.MutableBlockPos pos = origin.above().mutable();
        while (pos.getY() <= maxY) {
            BlockState st = level.getBlockState(pos);
            boolean water = level.getFluidState(pos).isSourceOfType(
                    net.minecraft.world.level.material.Fluids.WATER);
            if (!water || !st.is(Blocks.WATER) && !isGeyserPassableBlock(st, level, pos, ctx)) {
                if (st.isAir() || isGeyserPassableBlock(st, level, pos, ctx)) {
                    return pos.immutable();
                }
                break;
            }
            pos.move(Direction.UP);
        }
        return null;
    }

}
