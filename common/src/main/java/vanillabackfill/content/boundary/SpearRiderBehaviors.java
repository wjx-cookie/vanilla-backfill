package vanillabackfill.content.boundary;

import java.util.List;

/** Card zombie_horseman: 26.4 SpearApproach / SpearAttack / SpearRetreat
 *  (decompiled) are three Behavior<PathfinderMob> subclasses driving the
 *  charge / reposition / retreat loop.
 *  1.21.1 HAS the native carriers net.minecraft.world.entity.ai.behavior
 *  .Behavior<PathfinderMob>, BehaviorControl, Brain, MemoryModuleType,
 *  MemoryStatus, EntityTracker, PathfinderMob.getNavigation() and
 *  LandRandomPos.getPosAway. What it does NOT have: the 26.4 memory modules
 *  SPEAR_STATUS / SPEAR_ENGAGE_TIME / SPEAR_FLEEING_TIME /
 *  SPEAR_FLEEING_POSITION / SPEAR_CHARGE_POSITION, DataComponents
 *  .KINETIC_WEAPON (and KineticWeapon.computeDamageUseDuration),
 *  Mob.chargeSpeedModifier() and the spear-status enum. Rebuilding those
 *  as self-invented equivalents would violate the "no invented equivalents"
 *  rule, so the exact 26.4 constants and carrier names are pinned here. */
public final class SpearRiderBehaviors {
    private SpearRiderBehaviors() {}

    public static final List<String> BEHAVIOR_CLASSES = List.of(
        "SpearApproach", "SpearAttack", "SpearRetreat");
    public static final String CARRIER = "Behavior<PathfinderMob>";
    public static final List<String> NATIVE_CARRIERS = List.of(
        "net.minecraft.world.entity.ai.behavior.Behavior",
        "net.minecraft.world.entity.ai.Brain",
        "net.minecraft.world.entity.ai.memory.MemoryModuleType",
        "net.minecraft.world.entity.ai.memory.MemoryStatus",
        "net.minecraft.world.entity.ai.behavior.EntityTracker",
        "net.minecraft.world.entity.PathfinderMob",
        "net.minecraft.world.entity.ai.behavior.BehaviorUtils");

    /** 26.4 SpearAttack.java:20-21. */
    public static final int MIN_REPOSITION_DISTANCE = 6;
    public static final int MAX_REPOSITION_DISTANCE = 7;
    /** 26.4 SpearRetreat.java:16-18. */
    public static final int MIN_COOLDOWN_DISTANCE = 9;
    public static final int MAX_COOLDOWN_DISTANCE = 11;
    public static final int MAX_FLEEING_TIME = 100;
    /** SpearRetreat constructor: Behavior(..., 100). */
    public static final int RETREAT_BEHAVIOR_DURATION = 100;
    /** SpearRetreat.checkExtraStartConditions: LandRandomPos.getPosAway(...7...). */
    public static final int FLEE_TARGET_SEARCH_DEPTH = 7;
    public static final int MOUNT_DISTANCE_BONUS = 2;
    /** SpearApproach.tick / SpearRetreat.tick: default speed modifier. */
    public static final float DEFAULT_SPEED_MODIFIER = 1.0F;

    public static final List<String> ABSENT_26_4_MODULES = List.of(
        "SPEAR_STATUS", "SPEAR_ENGAGE_TIME", "SPEAR_FLEEING_TIME",
        "SPEAR_FLEEING_POSITION", "SPEAR_CHARGE_POSITION",
        "KINETIC_WEAPON", "chargeSpeedModifier");
}
