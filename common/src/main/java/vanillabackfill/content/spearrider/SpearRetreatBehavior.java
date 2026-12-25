package vanillabackfill.content.spearrider;

import java.util.Map;
import net.minecraft.server.level.ServerLevel;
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

/** 26.4 SpearRetreat.java, method for method, on 1.21.1's Behavior
 *  <PathfinderMob> (3-arg hooks, int-range getPosAway, default charge
 *  speed modifier - all documented reductions). */
public final class SpearRetreatBehavior extends Behavior<PathfinderMob> {
    public static final int MIN_COOLDOWN_DISTANCE = 9;
    public static final int MAX_COOLDOWN_DISTANCE = 11;
    public static final int MAX_FLEEING_TIME = 100;
    private final double speedModifierWhenRepositioning;

    public SpearRetreatBehavior(double speedModifierWhenRepositioning) {
        super(Map.of(SpearRiderMemories.SPEAR_STATUS, MemoryStatus.VALUE_PRESENT), MAX_FLEEING_TIME);
        this.speedModifierWhenRepositioning = speedModifierWhenRepositioning;
    }

    private @Nullable LivingEntity getTarget(PathfinderMob mob) {
        return mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
    }

    private boolean ableToAttack(PathfinderMob mob) {
        return this.getTarget(mob) != null && mob.getMainHandItem().has(SpearRiderMemories.KINETIC_WEAPON);
    }

    @Override protected boolean checkExtraStartConditions(ServerLevel level, PathfinderMob body, long timestamp) {
        if (this.ableToAttack(body) && !body.isUsingItem()) {
            if (body.getBrain().getMemory(SpearRiderMemories.SPEAR_STATUS)
                    .orElse(SpearAttackBehavior.SpearStatus.APPROACH)
                    != SpearAttackBehavior.SpearStatus.RETREAT) {
                return false;
            }
            LivingEntity target = this.getTarget(body);
            double targetDistSqr = body.distanceToSqr(target.getX(), target.getY(), target.getZ());
            int mountDistance = body.isPassenger() ? 2 : 0;
            double distance = Math.sqrt(targetDistSqr);
            // 26.4: getPosAway(body, max(0, 9 + mountDistance - distance),
            // max(1, 11 + mountDistance - distance), 7, target.position()).
            Vec3 awayPos = LandRandomPos.getPosAway(body,
                    (int) Math.max(0.0, MIN_COOLDOWN_DISTANCE + mountDistance - distance),
                    (int) Math.max(1.0, MAX_COOLDOWN_DISTANCE + mountDistance - distance),
                    target.position());
            if (awayPos == null) return false;
            body.getBrain().setMemory(SpearRiderMemories.SPEAR_FLEEING_POSITION, awayPos);
            return true;
        }
        return false;
    }

    @Override protected void start(ServerLevel level, PathfinderMob body, long timestamp) {
        body.setAggressive(true);
        body.getBrain().setMemory(SpearRiderMemories.SPEAR_FLEEING_TIME, 0);
        super.start(level, body, timestamp);
    }

    @Override protected boolean canStillUse(ServerLevel level, PathfinderMob body, long timestamp) {
        return body.getBrain().getMemory(SpearRiderMemories.SPEAR_FLEEING_TIME).orElse(MAX_FLEEING_TIME)
                < MAX_FLEEING_TIME
            && body.getBrain().getMemory(SpearRiderMemories.SPEAR_FLEEING_POSITION).isPresent()
            && !body.getNavigation().isDone()
            && this.ableToAttack(body);
    }

    @Override protected void tick(ServerLevel level, PathfinderMob mob, long timestamp) {
        LivingEntity target = this.getTarget(mob);
        float speedModifier = mob.getRootVehicle() instanceof Mob ? 1.0F : 1.0F;
        mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
        mob.getBrain().setMemory(SpearRiderMemories.SPEAR_FLEEING_TIME,
                mob.getBrain().getMemory(SpearRiderMemories.SPEAR_FLEEING_TIME).orElse(0) + 1);
        mob.getBrain().getMemory(SpearRiderMemories.SPEAR_FLEEING_POSITION)
            .ifPresent(fleePos -> mob.getNavigation().moveTo(fleePos.x, fleePos.y, fleePos.z,
                    speedModifier * this.speedModifierWhenRepositioning));
    }

    @Override protected void stop(ServerLevel level, PathfinderMob body, long timestamp) {
        body.getNavigation().stop();
        body.setAggressive(false);
        body.stopUsingItem();
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_FLEEING_TIME);
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_FLEEING_POSITION);
        body.getBrain().eraseMemory(SpearRiderMemories.SPEAR_STATUS);
    }
}
