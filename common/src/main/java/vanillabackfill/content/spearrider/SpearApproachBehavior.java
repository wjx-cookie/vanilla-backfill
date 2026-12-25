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
import org.jetbrains.annotations.Nullable;

/** 26.4 SpearApproach.java, method for method, on 1.21.1's Behavior
 *  <PathfinderMob>. 1.21.1 differences (documented): the hooks take an
 *  extra long timestamp; Mob.chargeSpeedModifier() does not exist so the
 *  native default 1.0F is used; KINETIC_WEAPON is a DataComponentType
 *  <Integer> carrying the use duration. */
public final class SpearApproachBehavior extends Behavior<PathfinderMob> {
    private final double speedModifierWhenRepositioning;
    private final float approachDistanceSq;

    public SpearApproachBehavior(double speedModifierWhenRepositioning, float approachDistance) {
        super(Map.of(SpearRiderMemories.SPEAR_STATUS, MemoryStatus.VALUE_ABSENT));
        this.speedModifierWhenRepositioning = speedModifierWhenRepositioning;
        this.approachDistanceSq = approachDistance * approachDistance;
    }

    private boolean ableToAttack(PathfinderMob mob) {
        return this.getTarget(mob) != null && mob.getMainHandItem().has(SpearRiderMemories.KINETIC_WEAPON);
    }

    @Override protected boolean checkExtraStartConditions(ServerLevel level, PathfinderMob body, long timestamp) {
        return this.ableToAttack(body) && !body.isUsingItem();
    }

    @Override protected void start(ServerLevel level, PathfinderMob body, long timestamp) {
        body.setAggressive(true);
        body.getBrain().setMemory(SpearRiderMemories.SPEAR_STATUS,
                SpearAttackBehavior.SpearStatus.APPROACH);
        super.start(level, body, timestamp);
    }

    private @Nullable LivingEntity getTarget(PathfinderMob mob) {
        return mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
    }

    @Override protected boolean canStillUse(ServerLevel level, PathfinderMob body, long timestamp) {
        return this.ableToAttack(body) && this.farEnough(body);
    }

    private boolean farEnough(PathfinderMob mob) {
        LivingEntity target = this.getTarget(mob);
        double targetDistSqr = mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
        return targetDistSqr > this.approachDistanceSq;
    }

    @Override protected void tick(ServerLevel level, PathfinderMob mob, long timestamp) {
        LivingEntity target = this.getTarget(mob);
        net.minecraft.world.entity.Entity mount = mob.getRootVehicle();
        float speedModifier = 1.0F;
        if (mount instanceof Mob) speedModifier = 1.0F; // 26.4 chargeSpeedModifier()
        mob.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));
        mob.getNavigation().moveTo(target, speedModifier * this.speedModifierWhenRepositioning);
    }

    @Override protected void stop(ServerLevel level, PathfinderMob body, long timestamp) {
        body.getNavigation().stop();
        body.getBrain().setMemory(SpearRiderMemories.SPEAR_STATUS,
                SpearAttackBehavior.SpearStatus.CHARGING);
    }

    @Override protected boolean timedOut(long timestamp) {
        return false;
    }
}
