package vanillabackfill.content.palegarden;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import com.mojang.serialization.Dynamic;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.Nullable;

/**
 * Card creaking. Constants and guards follow Creaking.txt: 1.0/0.4/3.0/32.0
 * attributes, 15-tick attack / 8-tick invulnerability animations, entity
 * events 4 / 66, 144.0 squared activation distance, stuck counter > 4,
 * 45-tick dismantle, home_pos save key. 1.21.1 has no STEP_HEIGHT attribute,
 * CreakingLook/Move/JumpControl, CreakingPathNavigation or Brain.provider:
 * those are recorded in docs/known_diffs.md rather than invented.
 */
public class CreakingMob extends Monster {
    private static final EntityDataAccessor<Boolean> CAN_MOVE =
            SynchedEntityData.defineId(CreakingMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_ACTIVE =
            SynchedEntityData.defineId(CreakingMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> IS_TEARING_DOWN =
            SynchedEntityData.defineId(CreakingMob.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<BlockPos>> HOME_POS =
            SynchedEntityData.defineId(CreakingMob.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private int attackAnimationTicks;
    private int invulnerabilityAnimationTicks;
    private int playerStuckCounter;
    private int nextBlinkTick;
    private boolean eyesGlowing;

    public CreakingMob(EntityType<? extends CreakingMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** 1.21.1 brain provider carries the 26.4 sensor list explicitly. */
    @Override protected Brain.Provider<?> brainProvider() {
        return Brain.provider(CreakingAi.MEMORY_TYPES, CreakingAi.SENSOR_TYPES);
    }

    @SuppressWarnings("unchecked")
    @Override public Brain<CreakingMob> getBrain() {
        return (Brain<CreakingMob>) super.getBrain();
    }

    /** 26.4 makeBrain(Packed) -> BRAIN_PROVIDER.makeBrain(this, packed). */
    @Override protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return CreakingAi.makeBrain(this, this.brainProvider().makeBrain(dynamic));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CAN_MOVE, true);
        builder.define(IS_ACTIVE, false);
        builder.define(IS_TEARING_DOWN, false);
        builder.define(HOME_POS, Optional.empty());
    }

    public boolean canMove() { return this.entityData.get(CAN_MOVE); }
    public boolean isActive() { return this.entityData.get(IS_ACTIVE); }
    public boolean isTearingDown() { return this.entityData.get(IS_TEARING_DOWN); }
    public Optional<BlockPos> getHomePos() { return this.entityData.get(HOME_POS); }
    public boolean hasHome() { return getHomePos().isPresent(); }

    /** 26.4 setTemporaryHome: path maluses 8.0/8.0/8.0/0.0/0.0. */
    public void setTemporaryHome(BlockPos home) {
        this.entityData.set(HOME_POS, Optional.of(home));
        // Verified against 26.4 Creaking.setTransient: DAMAGING/POWDER_SNOW/LAVA
        // 8.0, FIRE/FIRE_IN_NEIGHBOR 0.0. 1.21.1 PathType has no FIRE /
        // FIRE_IN_NEIGHBOR / DAMAGING; mapped to the native equivalents and
        // recorded in docs/known_diffs.md.
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, 8.0F);
        this.setPathfindingMalus(PathType.POWDER_SNOW, 8.0F);
        this.setPathfindingMalus(PathType.LAVA, 8.0F);
        this.setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
    }

    public void setTearingDown() { this.entityData.set(IS_TEARING_DOWN, true); }

    /** Card: damageTarget -> attack animation 15, entity event 4. */
    @Override public boolean doHurtTarget(Entity target) {
        if (!(target instanceof LivingEntity)) return false;
        this.attackAnimationTicks = 15;
        this.level().broadcastEntityEvent(this, (byte) 4);
        return super.doHurtTarget(target);
    }

    /** Card: hurt -> invulnerability 8, entity event 66, heart notification. */
    @Override public boolean hurt(DamageSource source, float amount) {
        Optional<BlockPos> home = getHomePos();
        if (home.isEmpty() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (this.isInvulnerableTo(source) || this.invulnerabilityAnimationTicks > 0 || this.isDeadOrDying()) {
            return false;
        }
        Player responsible = getResponsiblePlayer(source);
        Entity direct = source.getDirectEntity();
        if (!(direct instanceof LivingEntity) && !(direct instanceof Projectile) && responsible == null) {
            return false;
        }
        this.invulnerabilityAnimationTicks = 8;
        this.level().broadcastEntityEvent(this, (byte) 66);
        this.level().gameEvent(this, GameEvent.ENTITY_ACTION, this.blockPosition());
        if (this.level().getBlockEntity(home.get()) instanceof CreakingHeartEntity heart
                && heart.isGuardian(this)) {
            if (responsible != null) heart.creakingHurt();
            this.playSound(this.getHurtSound(source), 1.0F, 1.0F);
        }
        return true;
    }

    private static @Nullable Player getResponsiblePlayer(DamageSource source) {
        Entity entity = source.getEntity();
        return entity instanceof Player player ? player : null;
    }

    /** 26.4 customServerAiStep(ServerLevel): brain.tick + updateActivity.
     *  1.21.1's hook has no level argument and does not tick the brain. */
    @Override protected void customServerAiStep() {
        this.getBrain().tick((ServerLevel) this.level(), this);
        CreakingAi.updateActivity(this);
    }

    @Override public void aiStep() {
        if (this.invulnerabilityAnimationTicks > 0) this.invulnerabilityAnimationTicks--;
        if (this.attackAnimationTicks > 0) this.attackAnimationTicks--;
        if (!this.level().isClientSide) {
            boolean wasMovable = this.entityData.get(CAN_MOVE);
            boolean movable = CreakingAi.checkCanMove(this);
            if (movable != wasMovable) {
                this.level().gameEvent(this, GameEvent.ENTITY_ACTION, this.blockPosition());
                if (movable) {
                    this.playSound(Sounds.get("entity.creaking.unfreeze"), 1.0F, 1.0F);
                } else {
                    this.stopInPlace();
                    this.playSound(Sounds.get("entity.creaking.freeze"), 1.0F, 1.0F);
                }
            }
            this.entityData.set(CAN_MOVE, movable);
        }
        super.aiStep();
    }

    @Override public void tick() {
        if (!this.level().isClientSide) {
            Optional<BlockPos> home = getHomePos();
            if (home.isPresent()) {
                boolean protectedByHeart = this.level().getBlockEntity(home.get())
                        instanceof CreakingHeartEntity heart && heart.isGuardian(this);
                if (!protectedByHeart) this.setHealth(0.0F);
            }
        }
        super.tick();
    }

    @Override public void handleEntityEvent(byte id) {
        if (id == 66) {
            this.invulnerabilityAnimationTicks = 8;
            this.playHurtSound(this.damageSources().generic());
        } else if (id == 4) {
            this.attackAnimationTicks = 15;
            this.playSound(Sounds.get("entity.creaking.attack"), 1.0F, 1.0F);
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Card: dismantle -> 100 pale oak / 10 heart block-crumble particles. */
    public void dismantle() {
        if (this.level() instanceof ServerLevel server) {
            AABB box = this.getBoundingBox();
            Vec3 center = box.getCenter();
            double dx = box.getXsize() * 0.3;
            double dy = box.getYsize() * 0.3;
            double dz = box.getZsize() * 0.3;
            BlockState paleOak = PaleGardenBlocks.get("pale_oak_wood").defaultBlockState();
            BlockState heart = PaleGardenBlocks.get("creaking_heart").defaultBlockState()
                    .setValue(CreakingHeart.STATE, CreakingHeartState.AWAKE);
            // 1.21.1 has no ParticleTypes.BLOCK_CRUMBLE; BLOCK is the closest
            // native crumble-capable carrier (known_diffs.md).
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, paleOak),
                    center.x, center.y, center.z, 100, dx, dy, dz, 0.0);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, heart),
                    center.x, center.y, center.z, 10, dx, dy, dz, 0.0);
        }
        this.playSound(Sounds.get("entity.creaking.death"), 1.0F, 1.0F);
        this.remove(Entity.RemovalReason.DISCARDED);
    }

    public void deathEffect(DamageSource source) {
        this.die(source);
        this.playSound(Sounds.get("entity.creaking.twitch"), 1.0F, 1.0F);
    }

    /** Card: playerStuckInBody -> > 4 ticks with eye inside bounding box. */
    public boolean playerStuckInBody() {
        List<Player> players = this.getBrain().getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
        if (players.isEmpty()) { this.playerStuckCounter = 0; return false; }
        AABB box = this.getBoundingBox();
        for (Player player : players) {
            if (box.contains(player.getEyePosition())) {
                this.playerStuckCounter++;
                return this.playerStuckCounter > 4;
            }
        }
        this.playerStuckCounter = 0;
        return false;
    }

    public void activate(Player player) {
        this.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
        this.level().gameEvent(this, GameEvent.ENTITY_ACTION, this.blockPosition());
        this.playSound(Sounds.get("entity.creaking.activate"), 1.0F, 1.0F);
        this.entityData.set(IS_ACTIVE, true);
    }

    public void deactivate() {
        this.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        this.level().gameEvent(this, GameEvent.ENTITY_ACTION, this.blockPosition());
        this.playSound(Sounds.get("entity.creaking.deactivate"), 1.0F, 1.0F);
        this.entityData.set(IS_ACTIVE, false);
    }

    @Override protected SoundEvent getAmbientSound() {
        return isActive() ? null : Sounds.get("entity.creaking.ambient");
    }
    @Override protected SoundEvent getHurtSound(DamageSource source) {
        // 26.4 uses SoundEvents.CREAKING_SWAY (entity.creaking.sway).
        return hasHome() ? Sounds.get("entity.creaking.sway") : super.getHurtSound(source);
    }
    @Override protected SoundEvent getDeathSound() { return Sounds.get("entity.creaking.death"); }

    @Override protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(Sounds.get("entity.creaking.step"), 0.15F, 1.0F);
    }

    /** 1.21.1 has no Attributes.STEP_HEIGHT; maxUpStep() is the native
     *  equivalent of 26.4's 1.0625 attribute (Creaking.createAttributes). */
    @Override public float maxUpStep() { return 1.0625F; }

    /** 26.4 tickDeath: > 45 ticks of tearing-down then dismantle. */
    @Override protected void tickDeath() {
        if (hasHome() && isTearingDown()) {
            this.deathTime++;
            if (!this.level().isClientSide && this.deathTime > 45 && !this.isRemoved()) {
                this.dismantle();
            }
        } else {
            super.tickDeath();
        }
    }

    @Override public boolean isPushable() { return super.isPushable() && canMove(); }
    @Override public void push(Entity entity) { if (canMove()) super.push(entity); }
    @Override public void knockback(double strength, double x, double z) {
        if (canMove()) super.knockback(strength, x, z);
    }
    @Override public boolean fireImmune() { return hasHome() || super.fireImmune(); }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // 1.21.1 NbtUtils.writeBlockPos writes an int array [x,y,z] under
        // the given key; readBlockPos(tag, key) returns Optional<BlockPos>.
        getHomePos().ifPresent(pos -> tag.put("home_pos", NbtUtils.writeBlockPos(pos)));
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("home_pos")) {
            NbtUtils.readBlockPos(tag, "home_pos").ifPresent(this::setTemporaryHome);
        }
    }
}
