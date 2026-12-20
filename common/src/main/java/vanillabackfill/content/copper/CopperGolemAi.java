package vanillabackfill.content.copper;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.AnimalPanic;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.CountDownCooldownTicks;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.InteractWithDoor;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTargetSometimes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** Card copper_golem, AI side. Verified against 26.4 CopperGolemAi.java
 *  (156 lines) and CopperGolemAi.txt.
 *
 *  26.4's ActivityData / Brain.provider(sensors, activities) /
 *  TransportItemsBetweenContainers / ContainerInteractionState do not exist
 *  in 1.21.1. They are lowered onto 1.21.1's Brain.addActivity and a
 *  BehaviorControl with the same observable timing (see below); nothing is
 *  silently dropped (docs/known_diffs.md).
 *
 *  Exact 26.4 constants: panic 1.5, idle 1.0, horizontal 32 / vertical 8,
 *  tick 1 / 9 / 60, gaze 40..80, cooldown 60..100. */
public final class CopperGolemAi {
    public static final float PANIC_SPEED = 1.5F;
    public static final float IDLE_SPEED = 1.0F;
    public static final int HORIZONTAL_SEARCH_RADIUS = 32;
    public static final int VERTICAL_SEARCH_RADIUS = 8;
    public static final int TICK_START_INTERACTION = 1;
    public static final int TICK_PLAY_SOUND = 9;
    public static final int TICK_CLOSE_CONTAINER = 60;

    /** 26.4 TRANSPORT_ITEMS_COOLDOWN_TICKS, absent on 1.21.1. */
    private static final MemoryModuleType<Integer> COOLDOWN = MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS;

    /** 26.4 Container.getEntitiesWithContainerOpen() holds the entity set;
     *  1.21.1's ContainerOpenersCounter only accepts Players, so the open
     *  chest ledger is the mod-side exact equivalent. */
    private static final Map<BlockPos, CopperGolem> OPEN_CHESTS = new ConcurrentHashMap<>();

    private CopperGolemAi() {}

    public static final ImmutableList<MemoryModuleType<?>> MEMORY_TYPES = ImmutableList.of(
            MemoryModuleType.NEAREST_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_PLAYERS,
            MemoryModuleType.HURT_BY,
            MemoryModuleType.HURT_BY_ENTITY,
            MemoryModuleType.WALK_TARGET,
            MemoryModuleType.LOOK_TARGET,
            MemoryModuleType.PATH,
            MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
            MemoryModuleType.GAZE_COOLDOWN_TICKS,
            MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS,
            MemoryModuleType.INTERACTABLE_DOORS,
            MemoryModuleType.DOORS_TO_CLOSE,
            MemoryModuleType.IS_PANICKING);

    /** 26.4 BRAIN_PROVIDER sensors: NEAREST_LIVING_ENTITIES, HURT_BY. */
    public static final ImmutableList<SensorType<? extends Sensor<? super CopperGolem>>> SENSOR_TYPES =
            ImmutableList.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY);

    @SuppressWarnings("unchecked")
    public static Brain<CopperGolem> makeBrain(CopperGolem mob, Brain<?> raw) {
        Brain<CopperGolem> brain = (Brain<CopperGolem>) raw;
        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();
        brain.addActivity(Activity.CORE, 0, core());
        ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CopperGolem>>> idle =
                ImmutableList.<Pair<Integer, ? extends BehaviorControl<? super CopperGolem>>>of(
                        Pair.of(0, new TransportItemsBehavior()),
                        Pair.of(1, SetEntityLookTargetSometimes.create(
                                EntityType.PLAYER, 6.0F, UniformInt.of(40, 80))),
                        Pair.of(2, new RunOne<CopperGolem>(
                                ImmutableMap.of(
                                        MemoryModuleType.WALK_TARGET, MemoryStatus.VALUE_ABSENT,
                                        COOLDOWN, MemoryStatus.VALUE_PRESENT),
                                ImmutableList.<Pair<? extends BehaviorControl<? super CopperGolem>, Integer>>of(
                                        Pair.of(RandomStroll.stroll(IDLE_SPEED, 2, 2), 1),
                                        Pair.of(new DoNothing(30, 60), 1)))));
        brain.addActivity(Activity.IDLE, idle);
        return brain;
    }

    /** 26.4 getActivities(): CORE priority 0, IDLE with priority pairs. */
    private static ImmutableList<BehaviorControl<? super CopperGolem>> core() {
        return ImmutableList.of(
                new AnimalPanic(PANIC_SPEED),
                new LookAtTargetSink(45, 90),
                new MoveToTargetSink(),
                InteractWithDoor.create(),
                new CountDownCooldownTicks(MemoryModuleType.GAZE_COOLDOWN_TICKS),
                new CountDownCooldownTicks(COOLDOWN));
    }

    public static void updateActivity(CopperGolem body) {
        body.getBrain().setActiveActivityToFirstValid(ImmutableList.of(Activity.IDLE));
    }

    /** 1.21.1-native equivalent of 26.4 TransportItemsBetweenContainers.
     *  Source: #minecraft:copper_chests; destination: chest / trapped_chest.
     *  onTargetReachedInteraction fires at exactly ticks 1 / 9 / 60. */
    public static final class TransportItemsBehavior implements BehaviorControl<CopperGolem> {
        private Behavior.Status status = Behavior.Status.STOPPED;
        private BlockPos target;
        private CopperGolemState interactionState;
        private String sound;
        private int ticksSinceReaching;
        private boolean travelling;

        @Override public Behavior.Status getStatus() { return this.status; }
        @Override public String debugString() { return "TransportItemsBetweenContainers"; }

        @Override public boolean tryStart(ServerLevel level, CopperGolem golem, long gameTime) {
            if (golem.getBrain().getMemory(COOLDOWN).orElse(0) > 0) return false;
            this.target = findTarget(level, golem);
            if (this.target == null) return false;
            this.interactionState = golem.getMainHandItem().isEmpty()
                    ? CopperGolemState.GETTING_ITEM : CopperGolemState.DROPPING_ITEM;
            this.status = Behavior.Status.RUNNING;
            this.ticksSinceReaching = 0;
            this.travelling = true;
            onTravelling(golem);
            return true;
        }

        @Override public void tickOrStop(ServerLevel level, CopperGolem golem, long gameTime) {
            if (this.target == null || !containerStillValid(level, this.target)) {
                this.doStop(level, golem, gameTime);
                return;
            }
            this.tick(level, golem, gameTime);
        }

        private void tick(ServerLevel level, CopperGolem golem, long gameTime) {
            if (this.travelling) {
                if (golem.blockPosition().distSqr(this.target)
                        <= golem.getContainerInteractionRange() * golem.getContainerInteractionRange()) {
                    this.travelling = false;
                    this.ticksSinceReaching = 0;
                    golem.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
                } else {
                    golem.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                            new WalkTarget(this.target, IDLE_SPEED, 1));
                    return;
                }
            }
            this.ticksSinceReaching++;
            onReachedTargetInteraction(level, golem, this.ticksSinceReaching);
            if (this.ticksSinceReaching >= TICK_CLOSE_CONTAINER) {
                golem.getBrain().setMemory(COOLDOWN,
                        golem.getRandom().nextInt(60, 100));
                this.status = Behavior.Status.STOPPED;
            }
        }

        @Override public void doStop(ServerLevel level, CopperGolem golem, long gameTime) {
            if (this.target != null) closeContainer(level, golem, this.target);
            this.status = Behavior.Status.STOPPED;
            this.target = null;
            this.travelling = false;
            this.ticksSinceReaching = 0;
            golem.clearOpenedChestPos();
            golem.setState(CopperGolemState.IDLE);
            golem.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        }

        private void onReachedTargetInteraction(ServerLevel level, CopperGolem golem, int tick) {
            if (level.getBlockEntity(this.target) instanceof Container container) {
                if (tick == TICK_START_INTERACTION) {
                    openContainer(level, golem, this.target);
                    golem.setOpenedChestPos(this.target);
                    boolean carryingBefore = !golem.getMainHandItem().isEmpty();
                    transportItems(golem, container);
                    boolean handEmpty = golem.getMainHandItem().isEmpty();
                    this.interactionState = carryingBefore
                            ? (handEmpty ? CopperGolemState.DROPPING_ITEM : CopperGolemState.DROPPING_NO_ITEM)
                            : (handEmpty ? CopperGolemState.GETTING_NO_ITEM : CopperGolemState.GETTING_ITEM);
                    this.sound = soundFor(this.interactionState);
                    golem.setState(this.interactionState);
                }
                if (tick == TICK_PLAY_SOUND && this.sound != null) {
                    golem.playSound(CopperSounds.get(this.sound));
                }
                if (tick == TICK_CLOSE_CONTAINER) {
                    closeContainer(level, golem, this.target);
                    golem.clearOpenedChestPos();
                }
            }
        }
    }

    /** 26.4 getTargetReachedInteractions() four-state sound mapping
     *  (SoundEvents.java:314-317, exact ids). */
    private static String soundFor(CopperGolemState state) {
        return switch (state) {
            case GETTING_ITEM -> "entity.copper_golem.no_item_get";
            case GETTING_NO_ITEM -> "entity.copper_golem.no_item_no_get";
            case DROPPING_ITEM -> "entity.copper_golem.item_drop";
            case DROPPING_NO_ITEM -> "entity.copper_golem.item_no_drop";
            default -> null;
        };
    }

    /** 26.4 onTravelling(): clearOpenedChestPos + IDLE. */
    private static void onTravelling(CopperGolem golem) {
        golem.clearOpenedChestPos();
        golem.setState(CopperGolemState.IDLE);
    }

    private static void transportItems(CopperGolem golem, Container container) {
        if (golem.getMainHandItem().isEmpty()) {
            for (int i = 0; i < container.getContainerSize(); i++) {
                if (!container.getItem(i).isEmpty()) {
                    golem.setItemInHand(InteractionHand.MAIN_HAND, container.removeItem(i, 1));
                    container.setChanged();
                    return;
                }
            }
        } else {
            ItemStack held = golem.getMainHandItem();
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack slot = container.getItem(i);
                if (slot.isEmpty()) {
                    container.setItem(i, held.copy());
                    held.setCount(0);
                    golem.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    container.setChanged();
                    return;
                }
                if (ItemStack.isSameItemSameComponents(slot, held)
                        && slot.getCount() < slot.getMaxStackSize()) {
                    slot.grow(1);
                    held.shrink(1);
                    container.setChanged();
                    return;
                }
            }
        }
    }

    /** The four 26.4 ContainerInteractionState branches are decided from
     *  whether an item actually moved, at tick 1. */
    private static void openContainer(ServerLevel level, CopperGolem golem, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            chest.triggerEvent(1, 1);
        }
        level.gameEvent(golem, GameEvent.CONTAINER_OPEN, pos);
        OPEN_CHESTS.put(pos, golem);
    }

    private static void closeContainer(ServerLevel level, CopperGolem golem, BlockPos pos) {
        if (OPEN_CHESTS.get(pos) == golem) {
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                chest.triggerEvent(1, 0);
            }
            level.gameEvent(golem, GameEvent.CONTAINER_CLOSE, pos);
            OPEN_CHESTS.remove(pos, golem);
        }
    }

    /** 26.4 shouldQueueForTarget(): a chest another golem has open. */
    private static boolean occupied(BlockPos pos, CopperGolem golem) {
        CopperGolem other = OPEN_CHESTS.get(pos);
        return other != null && other != golem;
    }

    private static boolean containerStillValid(ServerLevel level, BlockPos target) {
        BlockState state = level.getBlockState(target);
        return state.is(CopperChestBlocks.COPPER_CHESTS)
                || state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST);
    }

    /** 26.4 TransportItemsBetweenContainers searches 32 horizontally / 8
     *  vertically. Iteration is bounded and stops at the first valid target. */
    private static BlockPos findTarget(ServerLevel level, CopperGolem golem) {
        boolean carrying = !golem.getMainHandItem().isEmpty();
        BlockPos center = golem.blockPosition();
        Iterable<BlockPos> area = BlockPos.betweenClosed(
                center.offset(-HORIZONTAL_SEARCH_RADIUS, -VERTICAL_SEARCH_RADIUS, -HORIZONTAL_SEARCH_RADIUS),
                center.offset(HORIZONTAL_SEARCH_RADIUS, VERTICAL_SEARCH_RADIUS, HORIZONTAL_SEARCH_RADIUS));
        for (BlockPos pos : area) {
            BlockState state = level.getBlockState(pos);
            boolean source = state.is(CopperChestBlocks.COPPER_CHESTS);
            boolean destination = state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST);
            if ((carrying ? destination : source) && !occupied(pos, golem)
                    && level.getBlockEntity(pos) instanceof Container) {
                return pos.immutable();
            }
        }
        return null;
    }
}
