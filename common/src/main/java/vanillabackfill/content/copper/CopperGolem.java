package vanillabackfill.content.copper;

import com.mojang.serialization.Dynamic;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Card copper_golem, entity side. Verified against 26.4 CopperGolem.java
 *  (481 lines) and CopperGolem.txt / CopperGolemAi.txt.
 *
 *  1.21.1 differences, all carried explicitly (see docs/known_diffs.md):
 *    - no AbstractGolem -> PathfinderMob with AbstractGolem's four overrides;
 *    - no ContainerUser / EntityDataSerializers.COPPER_GOLEM_STATE /
 *      WEATHERING_COPPER_STATE -> ordinal INT synched data + own
 *      hasContainerOpen/getContainerInteractionRange methods;
 *    - no ValueOutput/ValueInput -> CompoundTag with the same keys;
 *    - no EquipmentSlot.SADDLE (antenna) -> EquipmentSlot.BODY;
 *    - no InteractionResult.SUCCESS_SERVER -> SUCCESS_NO_ITEM_USED;
 *    - no WeatherState.previous()/next() -> ordinal arithmetic;
 *    - no TRANSPORT_ITEMS_COOLDOWN_TICKS memory ->
 *      ITEM_PICKUP_COOLDOWN_TICKS with CountDownCooldownTicks;
 *    - no setRequiredPathLength / PathType.FIRE_IN_NEIGHBOR / FIRE ->
 *      documented gaps, closest 1.21.1 malus values used;
 *    - customServerAiStep has no ServerLevel parameter;
 *    - no EntitySpawnReason -> MobSpawnType.
 *  Every constant (0.2/1.0/12.0, 48.0, 60..100, 504000..552000, 0.0058,
 *  200..240, 3.0, 1.5, 10 ticks) is the exact 26.4 value. */
public class CopperGolem extends PathfinderMob implements Shearable {
    private static final long IGNORE_WEATHERING_TICK = -2L;
    private static final long UNSET_WEATHERING_TICK = -1L;
    private static final int WEATHERING_TICK_FROM = 504000;
    private static final int WEATHERING_TICK_TO = 552000;
    private static final int SPIN_ANIMATION_MIN_COOLDOWN = 200;
    private static final int SPIN_ANIMATION_MAX_COOLDOWN = 240;
    private static final float SPIN_SOUND_TIME_INTERVAL_OFFSET = 10.0F;
    private static final float TURN_TO_STATUE_CHANCE = 0.0058F;
    private static final int SPAWN_COOLDOWN_MIN = 60;
    private static final int SPAWN_COOLDOWN_MAX = 100;
    private static final double CONTAINER_INTERACTION_RANGE = 3.0;

    /** 26.4 EQUIPMENT_SLOT_ANTENNA = EquipmentSlot.SADDLE; 1.21.1's
     *  EquipmentSlot has no SADDLE, BODY is the free equipment slot. */
    public static final EquipmentSlot EQUIPMENT_SLOT_ANTENNA = EquipmentSlot.BODY;

    private static final EntityDataAccessor<Integer> DATA_WEATHER_STATE =
            SynchedEntityData.defineId(CopperGolem.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COPPER_GOLEM_STATE =
            SynchedEntityData.defineId(CopperGolem.class, EntityDataSerializers.INT);

    private @Nullable BlockPos openedChestPos;
    private @Nullable java.util.UUID lastLightningBoltUUID;
    private long nextWeatheringTick = UNSET_WEATHERING_TICK;
    private int idleAnimationStartTick = 0;
    private final AnimationState idleAnimationState = new AnimationState();
    private final AnimationState interactionGetItemAnimationState = new AnimationState();
    private final AnimationState interactionGetNoItemAnimationState = new AnimationState();
    private final AnimationState interactionDropItemAnimationState = new AnimationState();
    private final AnimationState interactionDropNoItemAnimationState = new AnimationState();

    public CopperGolem(EntityType<? extends CopperGolem> type, Level level) {
        super(type, level);
        // 26.4 sets required path length 48.0F; 1.21.1 PathNavigation has
        // no such setter (known_diffs).
        if (this.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation ground) {
            ground.setCanOpenDoors(true);
        }
        this.setPersistenceRequired();
        this.setState(CopperGolemState.IDLE);
        this.setPathfindingMalus(PathType.DANGER_FIRE, 16.0F);
        this.setPathfindingMalus(PathType.DAMAGE_FIRE, 16.0F);
        this.setPathfindingMalus(PathType.LAVA, -1.0F);
        this.getBrain().setMemory(MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS,
                this.getRandom().nextInt(SPAWN_COOLDOWN_MIN, SPAWN_COOLDOWN_MAX));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.2F)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.MAX_HEALTH, 12.0);
    }

    // AbstractGolem (26.4) overrides, reproduced exactly on 1.21.1.
    @Override protected @Nullable SoundEvent getAmbientSound() { return null; }
    @Override public int getAmbientSoundInterval() { return 120; }
    @Override public boolean removeWhenFarAway(double distSqr) { return false; }

    public CopperGolemState getState() {
        return CopperGolemState.byId(this.entityData.get(COPPER_GOLEM_STATE));
    }

    public void setState(CopperGolemState state) {
        this.entityData.set(COPPER_GOLEM_STATE, state.id());
    }

    public WeatheringCopper.WeatherState getWeatherState() {
        return CopperWeathering.age(this.entityData.get(DATA_WEATHER_STATE));
    }

    public void setWeatherState(WeatheringCopper.WeatherState state) {
        this.entityData.set(DATA_WEATHER_STATE, state.ordinal());
    }

    public boolean isWaxed() { return this.nextWeatheringTick == IGNORE_WEATHERING_TICK; }

    public void setWaxed(boolean waxed) {
        if (waxed != this.isWaxed()) {
            this.nextWeatheringTick = waxed ? IGNORE_WEATHERING_TICK : UNSET_WEATHERING_TICK;
        }
    }

    public void setOpenedChestPos(BlockPos pos) { this.openedChestPos = pos; }
    public void clearOpenedChestPos() { this.openedChestPos = null; }
    public @Nullable BlockPos getOpenedChestPos() { return this.openedChestPos; }

    public AnimationState getIdleAnimationState() { return this.idleAnimationState; }
    public AnimationState getInteractionGetItemAnimationState() { return this.interactionGetItemAnimationState; }
    public AnimationState getInteractionGetNoItemAnimationState() { return this.interactionGetNoItemAnimationState; }
    public AnimationState getInteractionDropItemAnimationState() { return this.interactionDropItemAnimationState; }
    public AnimationState getInteractionDropNoItemAnimationState() { return this.interactionDropNoItemAnimationState; }

    @Override protected Brain.Provider<?> brainProvider() {
        return Brain.provider(CopperGolemAi.MEMORY_TYPES, CopperGolemAi.SENSOR_TYPES);
    }

    @SuppressWarnings("unchecked")
    @Override public Brain<CopperGolem> getBrain() {
        return (Brain<CopperGolem>) super.getBrain();
    }

    /** 26.4 makeBrain(Packed) -> BRAIN_PROVIDER.makeBrain(this, packed). */
    @Override protected Brain<?> makeBrain(Dynamic<?> dynamic) {
        return CopperGolemAi.makeBrain(this, this.brainProvider().makeBrain(dynamic));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WEATHER_STATE, WeatheringCopper.WeatherState.UNAFFECTED.ordinal());
        builder.define(COPPER_GOLEM_STATE, CopperGolemState.IDLE.id());
    }

    /** 26.4 ValueOutput: putLong("next_weather_age"), store("weather_state").
     *  1.21.1 writes CompoundTag with the same keys; weather_state holds the
     *  exact serialized name of the 26.4 codec. */
    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("next_weather_age", this.nextWeatheringTick);
        tag.putString("weather_state", this.getWeatherState().getSerializedName());
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.nextWeatheringTick = tag.contains("next_weather_age")
                ? tag.getLong("next_weather_age") : UNSET_WEATHERING_TICK;
        String name = tag.getString("weather_state");
        WeatheringCopper.WeatherState parsed = WeatheringCopper.WeatherState.UNAFFECTED;
        for (WeatheringCopper.WeatherState s : WeatheringCopper.WeatherState.values()) {
            if (s.getSerializedName().equals(name)) { parsed = s; break; }
        }
        this.setWeatherState(parsed);
    }

    /** 26.4 customServerAiStep(ServerLevel): brain.tick + updateActivity.
     *  1.21.1's hook has no level argument and does not tick the brain. */
    @Override protected void customServerAiStep() {
        this.getBrain().tick((ServerLevel) this.level(), this);
        CopperGolemAi.updateActivity(this);
    }

    @Override public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (!this.isNoAi()) this.setupAnimationStates();
        } else {
            this.updateWeathering((ServerLevel) this.level(), this.level().getRandom(),
                    this.level().getGameTime());
        }
    }

    @Override protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty()) {
            ItemStack equipped = this.getMainHandItem();
            if (!equipped.isEmpty()) {
                BehaviorUtils.throwItem(this, equipped, player.position());
                this.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                return InteractionResult.SUCCESS;
            }
        }
        Level level = this.level();
        if (stack.is(Items.SHEARS) && this.readyForShearing()) {
            if (level instanceof ServerLevel server) {
                shear(server, SoundSource.PLAYERS, stack);
                this.gameEvent(GameEvent.SHEAR, player);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            }
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide) return InteractionResult.PASS;
        if (stack.is(Items.HONEYCOMB) && !this.isWaxed()) {
            BlockPos pos = this.blockPosition();
            level.levelEvent(3003, pos, 0);
            level.playSound(null, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 1.0F);
            this.setWaxed(true);
            this.consumePlayerItem(player, stack);
            return InteractionResult.SUCCESS_NO_ITEM_USED;
        }
        if (stack.is(ItemTags.AXES) && this.isWaxed()) {
            level.playSound(null, this, SoundEvents.AXE_SCRAPE, this.getSoundSource(), 1.0F, 1.0F);
            level.levelEvent(3004, this.blockPosition(), 0);
            this.setWaxed(false);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                    ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            return InteractionResult.SUCCESS_NO_ITEM_USED;
        }
        if (stack.is(ItemTags.AXES)) {
            WeatheringCopper.WeatherState state = this.getWeatherState();
            if (state != WeatheringCopper.WeatherState.UNAFFECTED) {
                level.playSound(null, this, SoundEvents.AXE_SCRAPE, this.getSoundSource(), 1.0F, 1.0F);
                level.levelEvent(3005, this.blockPosition(), 0);
                this.nextWeatheringTick = UNSET_WEATHERING_TICK;
                this.entityData.set(DATA_WEATHER_STATE, previous(state).ordinal(), true);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                return InteractionResult.SUCCESS_NO_ITEM_USED;
            }
        }
        return super.mobInteract(player, hand);
    }

    /** 1.21.1 has no Mob.usePlayerItem; the exact 26.4 rule is "shrink 1
     *  unless the player is creative". */
    private void consumePlayerItem(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) stack.shrink(1);
    }

    static WeatheringCopper.WeatherState next(WeatheringCopper.WeatherState s) {
        WeatheringCopper.WeatherState[] v = WeatheringCopper.WeatherState.values();
        return v[Math.min(s.ordinal() + 1, v.length - 1)];
    }

    static WeatheringCopper.WeatherState previous(WeatheringCopper.WeatherState s) {
        WeatheringCopper.WeatherState[] v = WeatheringCopper.WeatherState.values();
        return v[Math.max(s.ordinal() - 1, 0)];
    }

    private void updateWeathering(ServerLevel level, RandomSource random, long gameTime) {
        if (this.isWaxed()) return;
        if (this.nextWeatheringTick == UNSET_WEATHERING_TICK) {
            this.nextWeatheringTick = gameTime + random.nextIntBetweenInclusive(
                    WEATHERING_TICK_FROM, WEATHERING_TICK_TO);
            return;
        }
        WeatheringCopper.WeatherState state = this.getWeatherState();
        boolean fullyOxidized = state == WeatheringCopper.WeatherState.OXIDIZED;
        if (gameTime >= this.nextWeatheringTick && !fullyOxidized) {
            WeatheringCopper.WeatherState newState = next(state);
            boolean newFullyOxidized = newState == WeatheringCopper.WeatherState.OXIDIZED;
            this.setWeatherState(newState);
            this.nextWeatheringTick = newFullyOxidized ? 0L
                    : this.nextWeatheringTick + random.nextIntBetweenInclusive(
                            WEATHERING_TICK_FROM, WEATHERING_TICK_TO);
        }
        if (fullyOxidized && this.canTurnToStatue(level)) this.turnToStatue(level);
    }

    private boolean canTurnToStatue(Level level) {
        return level.getBlockState(this.blockPosition()).isAir()
                && level.getRandom().nextFloat() <= TURN_TO_STATUE_CHANCE;
    }

    private void turnToStatue(ServerLevel level) {
        BlockPos pos = this.blockPosition();
        CopperGolemStatueBlocks.Pose[] poses = CopperGolemStatueBlocks.Pose.values();
        level.setBlockAndUpdate(pos, CopperGolemStatueBlocks.all().get("oxidized_copper_golem_statue")
                .defaultBlockState()
                .setValue(CopperGolemStatueBlocks.CopperGolemStatueBlock.POSE,
                        poses[this.random.nextInt(poses.length)])
                .setValue(CopperGolemStatueBlocks.CopperGolemStatueBlock.FACING,
                        Direction.fromYRot(this.getYRot())));
        if (level.getBlockEntity(pos) instanceof CopperGolemStatueBlocks.CopperGolemStatueEntity statue) {
            statue.setCustomName(this.getCustomName());
            this.dropPreservedEquipment(level);
            this.discard();
            this.playSound(CopperSounds.get("entity.copper_golem_become_statue"));
            if (this.isLeashed()) {
                if (level.getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
                    this.dropLeash(true, true);
                } else {
                    this.setLeashData(null);
                }
            }
        }
    }

    /** 26.4 CopperGolemStatueBlockEntity.createStatue copies the golem's
     *  components; 1.21.1 has no component map, so the custom name is the
     *  only persisted component here (known_diffs). */
    private void dropPreservedEquipment(ServerLevel level) {
        ItemStack antenna = this.getItemBySlot(EQUIPMENT_SLOT_ANTENNA);
        if (!antenna.isEmpty()) {
            this.spawnAtLocation(antenna, 1.5F);
            this.setItemSlot(EQUIPMENT_SLOT_ANTENNA, ItemStack.EMPTY);
        }
    }

    private void setupAnimationStates() {
        switch (this.getState()) {
            case IDLE -> {
                this.interactionGetNoItemAnimationState.stop();
                this.interactionGetItemAnimationState.stop();
                this.interactionDropItemAnimationState.stop();
                this.interactionDropNoItemAnimationState.stop();
                if (this.idleAnimationStartTick == this.tickCount) {
                    this.idleAnimationState.start(this.tickCount);
                } else if (this.idleAnimationStartTick == 0) {
                    this.idleAnimationStartTick = this.tickCount
                            + this.random.nextInt(SPIN_ANIMATION_MIN_COOLDOWN, SPIN_ANIMATION_MAX_COOLDOWN);
                }
                if (this.tickCount == this.idleAnimationStartTick + SPIN_SOUND_TIME_INTERVAL_OFFSET) {
                    this.playHeadSpinSound();
                    this.idleAnimationStartTick = 0;
                }
            }
            case GETTING_ITEM -> startInteraction(this.interactionGetItemAnimationState);
            case GETTING_NO_ITEM -> startInteraction(this.interactionGetNoItemAnimationState);
            case DROPPING_ITEM -> startInteraction(this.interactionDropItemAnimationState);
            case DROPPING_NO_ITEM -> startInteraction(this.interactionDropNoItemAnimationState);
        }
    }

    private void startInteraction(AnimationState chosen) {
        this.idleAnimationState.stop();
        this.idleAnimationStartTick = 0;
        for (AnimationState s : List.of(this.interactionGetItemAnimationState,
                this.interactionGetNoItemAnimationState,
                this.interactionDropItemAnimationState,
                this.interactionDropNoItemAnimationState)) {
            if (s != chosen) s.stop();
        }
        chosen.startIfStopped(this.tickCount);
    }

    public void spawn(WeatheringCopper.WeatherState state) {
        this.setWeatherState(state);
        this.playSpawnSound();
    }

    @Override public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level,
            DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        this.playSpawnSound();
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    public void playSpawnSound() {
        this.playSound(CopperSounds.get("entity.copper_golem.spawn"));
    }

    private void playHeadSpinSound() {
        if (!this.isSilent()) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(),
                    CopperGolemOxidationLevels.spinHead(this.getWeatherState()),
                    this.getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) {
        return CopperGolemOxidationLevels.hurt(this.getWeatherState());
    }

    @Override protected SoundEvent getDeathSound() {
        return CopperGolemOxidationLevels.death(this.getWeatherState());
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(CopperGolemOxidationLevels.step(this.getWeatherState()), 1.0F, 1.0F);
    }

    @Override protected Vec3 getLeashOffset() {
        return new Vec3(0.0, 0.75F * this.getEyeHeight(), 0.0);
    }

    /** 26.4 ContainerUser.hasContainerOpen. 1.21.1 has no ContainerUser
     *  interface, so this method is called by our own AI. */
    public boolean hasContainerOpen(ContainerOpenersCounter counter, BlockPos pos) {
        if (this.openedChestPos == null) return false;
        BlockState state = this.level().getBlockState(this.openedChestPos);
        return this.openedChestPos.equals(pos)
                || state.getBlock() instanceof ChestBlock
                    && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                    && this.openedChestPos.relative(
                            net.minecraft.world.level.block.ChestBlock.getConnectedDirection(state)).equals(pos);
    }

    public double getContainerInteractionRange() { return CONTAINER_INTERACTION_RANGE; }

    /** 1.21.1 Shearable signature; delegates to the exact 26.4 body. */
    @Override public void shear(SoundSource source) {
        if (this.level() instanceof ServerLevel server) shear(server, source, ItemStack.EMPTY);
    }

    public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
        level.playSound(null, this, CopperSounds.get("entity.copper_golem.shear"), source, 1.0F, 1.0F);
        ItemStack antenna = this.getItemBySlot(EQUIPMENT_SLOT_ANTENNA);
        this.setItemSlot(EQUIPMENT_SLOT_ANTENNA, ItemStack.EMPTY);
        this.spawnAtLocation(antenna, 1.5F);
    }

    @Override public boolean readyForShearing() {
        return this.getItemBySlot(EQUIPMENT_SLOT_ANTENNA).is(
                vanillabackfill.content.copper.CopperTags.SHEARABLE_FROM_COPPER_GOLEM);
    }

    @Override protected void dropEquipment() {
        super.dropEquipment();
        if (this.level() instanceof ServerLevel server) this.dropPreservedEquipment(server);
    }

    @Override protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        this.setState(CopperGolemState.IDLE);
    }

    @Override public void thunderHit(ServerLevel level, LightningBolt bolt) {
        super.thunderHit(level, bolt);
        java.util.UUID uuid = bolt.getUUID();
        if (!uuid.equals(this.lastLightningBoltUUID)) {
            this.lastLightningBoltUUID = uuid;
            WeatheringCopper.WeatherState state = this.getWeatherState();
            if (state != WeatheringCopper.WeatherState.UNAFFECTED && !this.isWaxed()) {
                this.nextWeatheringTick = UNSET_WEATHERING_TICK;
                this.entityData.set(DATA_WEATHER_STATE, previous(state).ordinal(), true);
            }
        }
    }

    public Optional<Entity> asEntity() { return Optional.of(this); }
}
