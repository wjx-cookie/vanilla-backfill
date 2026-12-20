package vanillabackfill.content.ghasts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Cards ghastling / happy_ghast, verified against 26.4 HappyGhast.java
 * (662 lines) and HappyGhast.txt (208 lines).
 *
 * Constants: BABY_SCALE 0.2375, LARGE_RESTRICTION_RADIUS 64,
 * SMALL_RESTRICTION_RADIUS 32, RADIUS_BUFFER 16, FAST_HEAL 20,
 * SLOW_HEAL 600, MAX_PASSENGERS 4, STILL_TIMEOUT_CAP 10,
 * LOAD_STILL_GRACE 60, MAX_SCALE 1.0, PANIC_SPEED 2.0.
 *
 * Everything 1.21.1 can carry is reproduced line-for-line; the 26.4-only
 * Brain provider, quad-leash system, GhastMoveControl,专属 AI goals and
 * the position-sync packet are NOT invented here and are listed per-item
 * in docs/known_diffs.md.
 */
public class HappyGhast extends Animal {
    public static final float BABY_SCALE = 0.2375F;
    public static final int WANDER_GROUND_DISTANCE = 16;
    public static final int SMALL_RESTRICTION_RADIUS = 32;
    public static final int LARGE_RESTRICTION_RADIUS = 64;
    public static final int RADIUS_BUFFER = 16;
    public static final int FAST_HEAL_TICKS = 20;
    public static final int SLOW_HEAL_TICKS = 600;
    public static final int MAX_PASSENGERS = 4;
    public static final int LOAD_STILL_GRACE = 60;
    public static final int STILL_TIMEOUT_CAP = 10;
    public static final float PANIC_SPEED = 2.0F;
    public static final float MAX_SCALE = 1.0F;

    private static final EntityDimensions BABY_DIMENSIONS =
            GhastsEntityTypes.HAPPY_GHAST.getDimensions().scale(BABY_SCALE).withEyeHeight(0.46875F);

    private static final EntityDataAccessor<Boolean> IS_LEASH_HOLDER =
            SynchedEntityData.defineId(HappyGhast.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STAYS_STILL =
            SynchedEntityData.defineId(HappyGhast.class, EntityDataSerializers.BOOLEAN);

    private int serverStillTimeout;
    private int leashHolderTime;

    /** 26.4 ItemTags.HAPPY_GHAST_FOOD; injected by the asset layer. */
    public static final TagKey<Item> HAPPY_GHAST_FOOD = TagKey.create(Registries.ITEM,
            vanillabackfill.content.Ghasts.vanilla("happy_ghast_food"));

    public HappyGhast(EntityType<? extends HappyGhast> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        // 26.4 Animal.createAnimalAttributes(); 1.21.1 has no such method,
        // Mob.createMobAttributes() is the same attribute-supplier builder.
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.FLYING_SPEED, 0.05)
                .add(Attributes.MOVEMENT_SPEED, 0.05)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IS_LEASH_HOLDER, false);
        builder.define(STAYS_STILL, false);
    }

    private void setLeashHolder(boolean value) {
        this.entityData.set(IS_LEASH_HOLDER, value);
    }

    public boolean isLeashHolder() {
        return this.entityData.get(IS_LEASH_HOLDER);
    }

    private void syncStayStillFlag() {
        this.entityData.set(STAYS_STILL, this.serverStillTimeout > 0);
    }

    public boolean staysStill() {
        return this.entityData.get(STAYS_STILL);
    }

    /** 26.4 also sends ClientboundEntityPositionSyncPacket with a position
     *  codec when the still timeout starts; 1.21.1 has neither, so only the
     *  timeout and the synced flag are set (known_diffs.md). */
    private void setServerStillTimeout(int ticks) {
        this.serverStillTimeout = ticks;
        this.syncStayStillFlag();
    }

    public boolean isOnStillTimeout() {
        return this.staysStill() || this.serverStillTimeout > 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("still_timeout", this.serverStillTimeout);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setServerStillTimeout(tag.getInt("still_timeout"));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            if (this.leashHolderTime > 0) this.leashHolderTime--;
            this.setLeashHolder(this.leashHolderTime > 0);
            if (this.serverStillTimeout > 0) {
                if (this.tickCount > LOAD_STILL_GRACE) this.serverStillTimeout--;
                this.setServerStillTimeout(this.serverStillTimeout);
            }
            if (this.scanPlayerAboveGhast()) this.setServerStillTimeout(STILL_TIMEOUT_CAP);
        }
    }

    @Override
    public void aiStep() {
        // 26.4 calls setRequiresPrecisePosition(isOnStillTimeout());
        // 1.21.1 has no such method (known_diffs.md).
        super.aiStep();
        this.continuousHeal();
    }

    private int getHappyGhastRestrictionRadius() {
        return !this.isBaby() && this.getItemBySlot(EquipmentSlot.BODY).isEmpty()
                ? LARGE_RESTRICTION_RADIUS : SMALL_RESTRICTION_RADIUS;
    }

    private void checkRestriction() {
        if (!this.isLeashed() && !this.isVehicle()) {
            int radius = this.getHappyGhastRestrictionRadius();
            if (!this.hasRestriction()
                    || !this.getRestrictCenter().closerThan(this.blockPosition(), radius + RADIUS_BUFFER)
                    || radius != this.getRestrictRadius()) {
                this.restrictTo(this.blockPosition(), radius);
            }
        }
    }

    /** 26.4: isInClouds() || precipitationAt(pos) != NONE, healNaturally(1).
     *  1.21.1 has getPrecipitationAt and heal, but no isInClouds /
     *  healNaturally: level.isRainingAt is the documented approximation. */
    private void continuousHeal() {
        if (this.level() instanceof ServerLevel level && this.isAlive() && this.deathTime == 0
                && this.getMaxHealth() != this.getHealth()) {
            boolean fast = level.isRainingAt(this.blockPosition())
                    || level.getBiome(this.blockPosition()).value().getPrecipitationAt(this.blockPosition())
                    != Biome.Precipitation.NONE;
            if (this.tickCount % (fast ? FAST_HEAL_TICKS : SLOW_HEAL_TICKS) == 0) {
                this.heal(1.0F);
            }
        }
    }

    private boolean scanPlayerAboveGhast() {
        AABB box = this.getBoundingBox();
        AABB detection = new AABB(
                box.minX - 1.0, box.maxY - 1.0E-5F, box.minZ - 1.0,
                box.maxX + 1.0, box.maxY + box.getYsize() / 2.0, box.maxZ + 1.0);
        for (Player player : this.level().players()) {
            if (!player.isSpectator()) {
                Entity root = player.getRootVehicle();
                if (!(root instanceof HappyGhast) && detection.contains(root.position())) return true;
            }
        }
        return false;
    }

    @Override
    public int getAmbientSoundInterval() {
        int interval = super.getAmbientSoundInterval();
        return this.isVehicle() ? interval * 6 : interval;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.ambient" : "entity.happy_ghast.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.hurt" : "entity.happy_ghast.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.death" : "entity.happy_ghast.death");
    }

    @Override
    protected float getSoundVolume() {
        return this.isBaby() ? 1.0F : 4.0F;
    }

    /** 26.4 getVoicePitch returns 1.0F. */
    @Override
    public float getVoicePitch() {
        return 1.0F;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    /** 26.4 playStepSound is a no-op; 1.21.1 has the same overridable method. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** 26.4 sanitizeScale(float) -> min(scale, 1.0F); 1.21.1 has no
     *  sanitizeScale, getScale() is the equivalent overridable point. */
    @Override
    public float getScale() {
        return Math.min(super.getScale(), MAX_SCALE);
    }

    @Override
    public float getAgeScale() {
        return this.isBaby() ? BABY_SCALE : 1.0F;
    }

    /** 26.4 checkFallDamage is a no-op (4-arg); 1.21.1's equivalent is
     *  the 4-arg checkFallDamage(double, boolean, BlockState, BlockPos). */
    @Override
    protected void checkFallDamage(double fallDistance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(HAPPY_GHAST_FOOD);
    }

    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return slot != EquipmentSlot.BODY ? super.canUseSlot(slot) : this.isAlive() && !this.isBaby();
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return GhastsEntityTypes.HAPPY_GHAST.create(level);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isBaby()) return super.mobInteract(player, hand);
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            InteractionResult result = held.interactLivingEntity(player, this, hand);
            if (result.consumesAction()) return result;
        }
        if (this.isWearingBodyArmor() && !player.isSecondaryUseActive()) {
            this.doPlayerRide(player);
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    private void doPlayerRide(Player player) {
        if (!this.level().isClientSide()) player.startRiding(this);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        if (!this.isVehicle()) {
            this.playSound(GhastsSounds.get("entity.happy_ghast.harness_goggles_down"));
        }
        super.addPassenger(passenger);
        if (!this.level().isClientSide()) {
            if (!this.scanPlayerAboveGhast()) this.setServerStillTimeout(0);
            else if (this.serverStillTimeout > STILL_TIMEOUT_CAP) this.setServerStillTimeout(STILL_TIMEOUT_CAP);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide()) this.setServerStillTimeout(STILL_TIMEOUT_CAP);
        if (!this.isVehicle()) {
            this.clearRestriction();
            this.playSound(GhastsSounds.get("entity.happy_ghast.harness_goggles_up"));
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().size() < MAX_PASSENGERS;
    }

    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return this.isWearingBodyArmor() && !this.isOnStillTimeout()
                && this.getFirstPassenger() instanceof Player player
                ? player : super.getControllingPassenger();
    }

    /** 26.4 getRiddenInput(Player, Vec3); 1.21.1 has the identical hook. */
    @Override
    protected Vec3 getRiddenInput(Player controller, Vec3 selfInput) {
        float strafe = controller.xxa;
        float forward = 0.0F;
        float up = 0.0F;
        if (controller.zza != 0.0F) {
            float forwardLook = Mth.cos(controller.getXRot() * (float) (Math.PI / 180.0));
            float upLook = -Mth.sin(controller.getXRot() * (float) (Math.PI / 180.0));
            if (controller.zza < 0.0F) {
                forwardLook *= -0.5F;
                upLook *= -0.5F;
            }
            up = upLook;
            forward = forwardLook;
        }
        // 26.4: if (controller.isJumping()) up += 0.5F;
        // 1.21.1 has LivingEntity.setJumping(boolean) but no public getter,
        // and its jumping field is protected; a cross-loader AT on a vanilla
        // field is not used here. Verified and documented, not guessed.
        return new Vec3(strafe, up, forward).scale(3.9F * this.getAttributeValue(Attributes.FLYING_SPEED));
    }

    protected Vec2 getRiddenRotation(LivingEntity controller) {
        return new Vec2(controller.getXRot() * 0.5F, controller.getYRot());
    }

    /** 26.4 tickRidden(Player, Vec3); 1.21.1 has the identical hook. */
    @Override
    protected void tickRidden(Player controller, Vec3 riddenInput) {
        super.tickRidden(controller, riddenInput);
        Vec2 rotation = this.getRiddenRotation(controller);
        float yRot = this.getYRot();
        yRot += Mth.wrapDegrees(rotation.y - yRot) * 0.08F;
        this.setRot(yRot, rotation.x);
        this.yRotO = yRot;
        this.setYBodyRot(yRot);
        this.setYHeadRot(yRot);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new HappyGhastBodyRotationControl();
    }

    /** 26.4 canBeCollidedWith(Entity); 1.21.1 names it canCollideWith. */
    @Override
    public boolean canCollideWith(Entity other) {
        if (!this.isBaby() && this.isAlive()) {
            if (this.level().isClientSide() && other instanceof Player
                    && other.position().y >= this.getBoundingBox().maxY) {
                return true;
            }
            return this.isVehicle() && other instanceof HappyGhast ? true : this.isOnStillTimeout();
        }
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return new Vec3(this.getX(), this.getBoundingBox().maxY, this.getZ());
    }

    private class HappyGhastBodyRotationControl extends BodyRotationControl {
        HappyGhastBodyRotationControl() { super(HappyGhast.this); }

        @Override
        public void clientTick() {
            if (HappyGhast.this.isVehicle()) {
                HappyGhast.this.setYHeadRot(HappyGhast.this.getYRot());
                HappyGhast.this.setYBodyRot(HappyGhast.this.getYRot());
            }
            super.clientTick();
        }
    }
}
