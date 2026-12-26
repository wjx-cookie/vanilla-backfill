package vanillabackfill.content.spearrider;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import java.util.List;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.entity.schedule.Activity;

/** Card zombie_horseman: the three 26.4 spear Behaviors, wired into
 *  1.21.1's EXACT native Brain chain (the same Brain.provider /
 *  setCoreActivities / addActivity / useDefaultActivity pattern already
 *  used by CopperGolemAi in this project). No AI system is replaced:
 *  ZombieHorseBrainMixin overrides brainProvider()/makeBrain() only.
 *
 *  Priority order and constants follow 26.4's SpearApproach / SpearAttack /
 *  SpearRetreat sources; the five spear memories plus ATTACK_TARGET /
 *  LOOK_TARGET / WALK_TARGET are the memory set of the provider. */
public final class SpearRiderBrain {
    private SpearRiderBrain() {}

    @SuppressWarnings("rawtypes")
    public static final ImmutableList<MemoryModuleType<?>> MEMORY_TYPES = ImmutableList.of(
            SpearRiderMemories.SPEAR_STATUS,
            SpearRiderMemories.SPEAR_ENGAGE_TIME,
            SpearRiderMemories.SPEAR_FLEEING_TIME,
            SpearRiderMemories.SPEAR_FLEEING_POSITION,
            SpearRiderMemories.SPEAR_CHARGE_POSITION,
            MemoryModuleType.ATTACK_TARGET,
            MemoryModuleType.LOOK_TARGET,
            MemoryModuleType.WALK_TARGET,
            MemoryModuleType.NEAREST_LIVING_ENTITIES,
            MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES,
            MemoryModuleType.HURT_BY,
            MemoryModuleType.HURT_BY_ENTITY);

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static final ImmutableList<SensorType> SENSOR_TYPES = ImmutableList.of(
            SensorType.NEAREST_LIVING_ENTITIES, SensorType.HURT_BY);

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Brain.Provider<?> provider() {
        SpearRiderMemories.register();
        return Brain.provider((List) MEMORY_TYPES, (List) SENSOR_TYPES);
    }

    /** 26.4's activity layout: CORE priority 0 (look/move sinks), then
     *  FIGHT with approach -> attack -> retreat in that priority order. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static Brain<?> makeBrain(Brain<?> raw) {
        Brain brain = raw;
        brain.setCoreActivities(ImmutableSet.of(Activity.CORE));
        brain.setDefaultActivity(Activity.FIGHT);
        brain.useDefaultActivity();
        ImmutableList core = ImmutableList.of(
                new net.minecraft.world.entity.ai.behavior.LookAtTargetSink(45, 90),
                new net.minecraft.world.entity.ai.behavior.MoveToTargetSink());
        brain.addActivity(Activity.CORE, 0, core);
        ImmutableList<BehaviorControl> fight = ImmutableList.of(
                new SpearApproachBehavior(1.0D, 6.0F),
                new SpearAttackBehavior(1.0D, 1.0D, 2.0F),
                new SpearRetreatBehavior(1.0D));
        brain.addActivity(Activity.FIGHT, 0, fight);
        return brain;
    }
}
