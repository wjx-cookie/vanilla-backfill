package vanillabackfill.content.palegarden;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.DoNothing;
import net.minecraft.world.entity.ai.behavior.LookAtTargetSink;
import net.minecraft.world.entity.ai.behavior.MeleeAttack;
import net.minecraft.world.entity.ai.behavior.MoveToTargetSink;
import net.minecraft.world.entity.ai.behavior.RandomStroll;
import net.minecraft.world.entity.ai.behavior.RunOne;
import net.minecraft.world.entity.ai.behavior.SetEntityLookTargetSometimes;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetFromAttackTargetIfTargetOutOfReach;
import net.minecraft.world.entity.ai.behavior.SetWalkTargetFromLookTarget;
import net.minecraft.world.entity.ai.behavior.StartAttacking;
import net.minecraft.world.entity.ai.behavior.StopAttackingIfTargetInvalid;
import net.minecraft.world.entity.ai.behavior.Swim;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.sensing.Sensor;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Card creaking, CreakingAi.txt. Verified against 26.4 CreakingAi.java
 * (84 lines): CORE priority 0, IDLE/FIGHT priority 10, Swim(0.8) gated on
 * canMove, StartAttacking gated on isActive, idle RunOne weights 2/2/1,
 * fight requirements ATTACK_TARGET VALUE_PRESENT, updateActivity switches
 * between useDefaultActivity and setActiveActivityToFirstValid(FIGHT, IDLE).
 * 1.21.1 has no ActivityData / Brain.provider(sensors, activities) / the
 * two-argument MeleeAttack.create / NEAREST_VISIBLE_ATTACKABLE_PLAYERS:
 * those are carried on Brain.addActivity and listed in known_diffs.md.
 */
public final class CreakingAi {
    private static final double LOOK_THRESHOLD = 0.5;
    private static final double ACTIVATION_DISTANCE_SQR = 144.0;
    private CreakingAi() {}

    public static final ImmutableList<MemoryModuleType<?>> MEMORY_TYPES = ImmutableList.of(
            MemoryModuleType.NEAREST_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_PLAYERS,
            MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER,
            MemoryModuleType.ATTACK_TARGET,
            MemoryModuleType.WALK_TARGET,
            MemoryModuleType.LOOK_TARGET,
            MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE,
            MemoryModuleType.PATH);

    /** Same bound as 1.21.1 Villager.SENSOR_TYPES, so Brain.provider accepts it. */
    public static final ImmutableList<SensorType<? extends Sensor<? super CreakingMob>>> SENSOR_TYPES =
            ImmutableList.of(SensorType.NEAREST_LIVING_ENTITIES, SensorType.NEAREST_PLAYERS);

    @SuppressWarnings("unchecked")
    public static Brain<CreakingMob> makeBrain(CreakingMob mob, Brain<?> raw) {
        Brain<CreakingMob> brain = (Brain<CreakingMob>) raw;
        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.IDLE);
        brain.useDefaultActivity();
        brain.addActivity(Activity.CORE, 0, core());
        brain.addActivity(Activity.IDLE, 10, idle());
        brain.addActivityWithConditions(Activity.FIGHT, fight(mob),
                ImmutableSet.of(Pair.of(MemoryModuleType.ATTACK_TARGET, MemoryStatus.VALUE_PRESENT)));
        return brain;
    }

    private static ImmutableList<BehaviorControl<? super CreakingMob>> core() {
        Swim swim = new Swim(0.8F) {
            @Override
            protected boolean checkExtraStartConditions(ServerLevel level, Mob body) {
                return body instanceof CreakingMob c && c.canMove()
                        && super.checkExtraStartConditions(level, body);
            }
        };
        return ImmutableList.of(swim, new LookAtTargetSink(45, 90), new MoveToTargetSink());
    }

    private static ImmutableList<BehaviorControl<? super CreakingMob>> idle() {
        return ImmutableList.of(
                StartAttacking.<CreakingMob>create(CreakingMob::isActive,
                        mob -> mob.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER)),
                SetEntityLookTargetSometimes.create(8.0F, UniformInt.of(30, 60)),
                new RunOne<>(ImmutableList.of(
                        Pair.of(RandomStroll.stroll(0.3F), 2),
                        Pair.of(SetWalkTargetFromLookTarget.create(0.3F, 3), 2),
                        Pair.of(new DoNothing(30, 60), 1))));
    }

    private static ImmutableList<Pair<Integer, ? extends BehaviorControl<? super CreakingMob>>> fight(
            CreakingMob body) {
        BiConsumer<CreakingMob, LivingEntity> stop = (mob, target) -> {
            if (!isAttackTargetStillValid(body, target)) {
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
        };
        return ImmutableList.of(
                Pair.of(10, SetWalkTargetFromAttackTargetIfTargetOutOfReach.create(1.0F)),
                Pair.of(10, new GatedMelee(MeleeAttack.create(40))),
                Pair.of(10, StopAttackingIfTargetInvalid.<CreakingMob>create(stop)));
    }

    /** 26.4 MeleeAttack.create(Creaking::canMove, 40); 1.21.1 has only
     *  MeleeAttack.create(int), so the gate is a transparent wrapper. */
    public static final class GatedMelee implements BehaviorControl<Mob> {
        private final BehaviorControl<Mob> delegate;
        public GatedMelee(BehaviorControl<Mob> delegate) { this.delegate = delegate; }
        @Override public Behavior.Status getStatus() { return delegate.getStatus(); }
        @Override public boolean tryStart(ServerLevel level, Mob mob, long gameTime) {
            return mob instanceof CreakingMob c && c.canMove() && delegate.tryStart(level, mob, gameTime);
        }
        @Override public void tickOrStop(ServerLevel level, Mob mob, long gameTime) {
            delegate.tickOrStop(level, mob, gameTime);
        }
        @Override public void doStop(ServerLevel level, Mob mob, long gameTime) {
            delegate.doStop(level, mob, gameTime);
        }
        @Override public String debugString() { return "Gated" + delegate.debugString(); }
    }

    private static boolean isAttackTargetStillValid(CreakingMob creaking, LivingEntity target) {
        // 26.4 NEAREST_VISIBLE_ATTACKABLE_PLAYERS list; 1.21.1 has only the
        // single-player memory -> equivalent containment check (known_diffs).
        Optional<Player> visible = creaking.getBrain().getMemory(MemoryModuleType.NEAREST_VISIBLE_ATTACKABLE_PLAYER);
        return visible.isPresent() && target instanceof Player player
                && visible.get() == player && creaking.canAttack(target);
    }

    public static void updateActivity(CreakingMob mob) {
        if (!mob.canMove()) {
            mob.getBrain().useDefaultActivity();
        } else {
            mob.getBrain().setActiveActivityToFirstValid(ImmutableList.of(Activity.FIGHT, Activity.IDLE));
        }
    }

    public static boolean checkCanMove(CreakingMob mob) {
        List<Player> players = mob.getBrain().getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
        boolean active = mob.isActive();
        if (players.isEmpty()) {
            if (active) mob.deactivate();
            return true;
        }
        boolean potentialTarget = false;
        for (Player player : players) {
            if (mob.canAttack(player) && !mob.isAlliedTo(player)) {
                potentialTarget = true;
                if ((!active || !wearsDisguise(player)) && isLookingAtMe(mob, player)) {
                    if (active) return false;
                    if (player.distanceToSqr(mob) < ACTIVATION_DISTANCE_SQR) {
                        mob.activate(player);
                        return false;
                    }
                }
            }
        }
        if (!potentialTarget && active) mob.deactivate();
        return true;
    }

    /** 26.4 LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM: head slot not in
     *  ItemTags.GAZE_DISGUISE_EQUIPMENT; non-players always true. */
    private static boolean wearsDisguise(Player player) {
        return player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                .is(PaleGardenTags.GAZE_DISGUISE_EQUIPMENT);
    }

    /** 26.4: isLookingAtMe(player, 0.5, false, true, getEyeY(),
     *  getY()+0.5*getScale(), (getEyeY()+getY())/2). 1.21.1 has no such
     *  overload; the three sample heights are preserved in the dot-product
     *  approximation, and the two booleans are recorded in known_diffs.md. */
    private static boolean isLookingAtMe(CreakingMob mob, Player player) {
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        double midY = mob.getY() + 0.5 * mob.getScale();
        double halfY = (mob.getEyeY() + mob.getY()) / 2.0;
        net.minecraft.world.phys.Vec3 look = player.getLookAngle();
        for (double sampleY : new double[]{mob.getEyeY(), midY, halfY}) {
            net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(
                    mob.getX() - eye.x, sampleY - eye.y, mob.getZ() - eye.z).normalize();
            if (look.dot(to) > LOOK_THRESHOLD) return true;
        }
        return false;
    }
}
