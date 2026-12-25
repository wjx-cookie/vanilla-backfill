package vanillabackfill.content.spearrider;

import java.util.Map;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** 26.4 SpearAttack.java, method for method, on 1.21.1's Behavior
 *  <PathfinderMob>. 26.4 LandRandomPos.getPosAway(mob, double, double,
 *  int, Vec3) is a 5-arg overload 1.21.1 lacks: the native 4-arg
 *  getPosAway(PathfinderMob, int, int, Vec3) is used with the exact 26.4
 *  distance expressions rounded to int (explicit documented reduction). */
public final class SpearAttackBehavior extends Behavior<PathfinderMob> {
    public static final int MIN_REPOSITION_DISTANCE = 6;
    public static final int MAX_REPOSITION_DISTANCE = 7;
    private final double speedModifierWhenCharging;
    private final double speedModifierWhenRepositioning;
    private final float targetInRangeRadiusSq;

    public SpearAttackBehavior(double speedModifierWhenCharging,
            double speedModifierWhenRepositioning, float targetInRangeRadius) {
        super(Map.of(SpearRiderMemories.SPEAR_STATUS, MemoryStatus.VALUE_PRESENT));
        this.speedModifierWhenCharging = speedModifierWhenCharging;
        this.speedModifierWhenRepositioning = speedModifierWhenRepositioning;
        this.targetInRangeRadiusSq = targetInRangeRadius * targetInRangeRadius;
    }

    private @Nullable LivingEntity getTarget(PathfinderMob mob) {
        return mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
    }

    private boolean ableToAttack(PathfinderMob mob) {
        return this.getTarget(mob) != null && mob.getMainHandItem().has(SpearRiderMemories.KINETIC_WEAPON);
    }

    private int getKineticWeaponUseDuration(PathfinderMob mob) {
        return Optional.ofNullable(mob.getMainHandItem().get(SpearRiderMemories.KINETIC_WEAPON)).orElse(0);
    }

    @Override protected boolean checkExtraStartConditions(ServerLevel level, PathfinderMob body, long timestamp) {
        return body.getBrain().getMemory(SpearRiderMemories.SPEAR_STATUS).orElse(SpearStatus.APPROACH)
                == SpearStatus.CHARGING && this.ableToAttack(body) && !body.isUsingItem();
    }

    @Override protected void start(ServerLevel level, PathfinderMob body, long timestamp) {
        body.setAggressive(true);
        body.getBrain().setMemory(SpearRiderMemories.SPEAR_ENGAGE_TIME,
                this.getKineticWeaponUseDuration(body));
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_CHARGE_POSITION);
        body.startUsingItem(InteractionHand.MAIN_HAND);
        super.start(level, body, timestamp);
    }

    @Override protected boolean canStillUse(ServerLevel level, PathfinderMob body, long timestamp) {
        return body.getBrain().getMemory(SpearRiderMemories.SPEAR_ENGAGE_TIME).orElse(0) > 0
                && this.ableToAttack(body);
    }

    @Override protected void tick(ServerLevel level, PathfinderMob mob, long timestamp) {
        LivingEntity target = this.getTarget(mob);
        double targetDistSqr = mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
        Entity mount = mob.getRootVehicle();
        float speedModifier = 1.0F;
        if (mount instanceof Mob) speedModifier = 1.0F; // 26.4 chargeSpeedModifier()
        int mountDistance = mob.isPassenger() ? 2 : 0;
        mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
        mob.getBrain().setMemory(SpearRiderMemories.SPEAR_ENGAGE_TIME,
                mob.getBrain().getMemory(SpearRiderMemories.SPEAR_ENGAGE_TIME).orElse(0) - 1);
        Vec3 awayPos = mob.getBrain().getMemory(SpearRiderMemories.SPEAR_CHARGE_POSITION).orElse(null);
        if (awayPos != null) {
            mob.getNavigation().moveTo(awayPos.x, awayPos.y, awayPos.z,
                    speedModifier * this.speedModifierWhenRepositioning);
            if (mob.getNavigation().isDone()) {
                mob.getBrain().eraseMemory(SpearRiderMemories.SPEAR_CHARGE_POSITION);
            }
        } else {
            mob.getNavigation().moveTo(target, speedModifier * this.speedModifierWhenCharging);
            if (targetDistSqr < this.targetInRangeRadiusSq || mob.getNavigation().isDone()) {
                double distance = Math.sqrt(targetDistSqr);
                // 26.4: getPosAway(mob, 6 + mountDistance - distance,
                // 7 + mountDistance - distance, 7, target.position()).
                Vec3 newAwayPos = LandRandomPos.getPosAway(mob,
                        (int) (MIN_REPOSITION_DISTANCE + mountDistance - distance),
                        7, target.position());
                mob.getBrain().setMemory(SpearRiderMemories.SPEAR_CHARGE_POSITION, newAwayPos);
            }
        }
    }

    @Override protected void stop(ServerLevel level, PathfinderMob body, long timestamp) {
        body.getNavigation().stop();
        body.stopUsingItem();
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_CHARGE_POSITION);
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_ENGAGE_TIME);
        body.getBrain().setMemory(SpearRiderMemories.SPEAR_STATUS, SpearStatus.RETREAT);
    }

    @Override protected boolean timedOut(long timestamp) {
        return false;
    }

    public enum SpearStatus {
        APPROACH, CHARGING, RETREAT
    }
}
