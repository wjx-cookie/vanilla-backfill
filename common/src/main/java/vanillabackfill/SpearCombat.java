package vanillabackfill;

import java.util.List;

/**
 * Spear service-side combat, from KineticWeapon.txt, PiercingWeapon.txt,
 * AttackRange.txt and ProjectileUtil.txt. All values come from the extracted
 * logic; the class is plain Java so the guarded hooks on 1.21.1 entities can
 * call it without extending or overwriting any vanilla class.
 */
public final class SpearCombat {

    /** KineticWeapon.txt configuration defaults. */
    public static final int CONTACT_COOLDOWN_TICKS = 10;
    public static final int DELAY_TICKS = 0;
    public static final float FORWARD_IMPULSE = 0.0F;
    public static final float DAMAGE_MULTIPLIER = 1.0F;
    public static final int HIT_FEEDBACK_TICKS = 10;
    public static final float SPEED_CONVERSION = 20.0F;
    public static final float PLAYER_ACTION_COEFFICIENT = 1.0F;
    public static final float NON_PLAYER_ACTION_COEFFICIENT = 0.2F;

    /**
     * AttackRange.txt / Weapon.txt / SwingAnimation.txt defaults are owned by
     * ItemComponents (the component descriptor table). Aliases below delegate
     * there so a value changed in one place changes both consumers.
     */
    public static final float MIN_REACH = ItemComponents.MIN_REACH;
    public static final float MAX_REACH = ItemComponents.MAX_REACH;
    public static final float CREATIVE_MIN_REACH = ItemComponents.CREATIVE_MIN_REACH;
    public static final float CREATIVE_MAX_REACH = ItemComponents.CREATIVE_MAX_REACH;
    public static final float HITBOX_MARGIN = ItemComponents.HITBOX_MARGIN;
    public static final float MOB_COEFFICIENT = ItemComponents.MOB_COEFFICIENT;
    public static final int ITEM_DURABILITY_PER_ATTACK = ItemComponents.ITEM_DURABILITY_PER_ATTACK;
    public static final float AXE_BLOCK_DISABLE_SECONDS = ItemComponents.AXE_BLOCK_DISABLE_SECONDS;
    public static final int SWING_DURATION_TICKS = ItemComponents.DEFAULT_SWING_DURATION;

    private SpearCombat() {}

    /** 条件.测试: used ticks, attack speed, relative speed, action coefficient. */
    public record Condition(int maxTicks, float minAttackSpeed, float minRelativeSpeed) {
        public boolean test(int usedTicks, float attackSpeed, float relativeSpeed, float coefficient) {
            return usedTicks <= maxTicks
                    && attackSpeed >= minAttackSpeed * coefficient
                    && relativeSpeed >= minRelativeSpeed * coefficient;
        }
    }

    public static Condition byAttackSpeed(int maxTicks, float minAttackSpeed) {
        return new Condition(maxTicks, minAttackSpeed, 0.0F);
    }

    public static Condition byRelativeSpeed(int maxTicks, float minRelativeSpeed) {
        return new Condition(maxTicks, 0.0F, minRelativeSpeed);
    }

    public static int damageUseDuration(Condition damage) {
        return DELAY_TICKS + (damage == null ? 0 : damage.maxTicks());
    }

    /** 取运动量: non-player passengers use the root vehicle's known speed. */
    public static float motion(float knownSpeed, float rootVehicleKnownSpeed,
            boolean player, boolean passenger) {
        float speed = !player && passenger ? rootVehicleKnownSpeed : knownSpeed;
        return speed * SPEED_CONVERSION;
    }

    public static float actionCoefficient(boolean player) {
        return player ? PLAYER_ACTION_COEFFICIENT : NON_PLAYER_ACTION_COEFFICIENT;
    }

    /** 造成伤害 = 基础伤害 + 下取整(相对速度 × 伤害倍率). */
    public static float stabDamage(float baseDamage, float relativeSpeed, float multiplier) {
        return baseDamage + (float) Math.floor(relativeSpeed * multiplier);
    }

    public static float relativeSpeed(float attackProjection, float targetProjection) {
        return Math.max(0.0F, attackProjection - targetProjection);
    }

    /** 有效最小/最大范围: creative players get the creative pair. */
    public static float effectiveMin(boolean player, boolean creative) {
        return player ? (creative ? CREATIVE_MIN_REACH : MIN_REACH) : MIN_REACH * MOB_COEFFICIENT;
    }

    public static float effectiveMax(boolean player, boolean creative) {
        return player ? (creative ? CREATIVE_MAX_REACH : MAX_REACH) : MAX_REACH * MOB_COEFFICIENT;
    }

    /** 通用版在范围内. */
    public static boolean inRange(double distance, float effectiveMin, float effectiveMax, float extraBuffer) {
        double lower = effectiveMin - HITBOX_MARGIN - extraBuffer;
        double upper = effectiveMax + HITBOX_MARGIN + extraBuffer;
        return distance >= lower && distance <= upper;
    }

    /**
     * ProjectileUtil.getHitEntitiesAlong: the end point is extended by the
     * projection of known movement onto the view vector (never shortened).
     * A block hit closer than the start point cancels the whole thrust.
     */
    public record Ray(double startDistance, double endDistance, double margin, boolean cancelledByBlock) {}

    public static Ray rayAlong(float effectiveMin, float effectiveMax, double movementProjection,
            double blockHitDistance) {
        double movement = Math.max(0.0D, movementProjection);
        double end = effectiveMax + movement;
        boolean cancelled = blockHitDistance >= 0.0D && blockHitDistance < effectiveMin;
        return new Ray(effectiveMin, end, HITBOX_MARGIN, cancelled);
    }

    /** 可命中实体 (PiercingWeapon). */
    public static boolean canHit(boolean invulnerableToPiercing, boolean alive, boolean interactionEntity,
            boolean projectileHittable, boolean attackerPlayer, boolean targetPlayer,
            boolean canHurtPlayer, boolean sameEntityGraph) {
        if (invulnerableToPiercing || !alive) {
            return false;
        }
        if (interactionEntity) {
            return true;
        }
        if (!projectileHittable) {
            return false;
        }
        if (attackerPlayer && targetPlayer && !canHurtPlayer) {
            return false;
        }
        return !sameEntityGraph;
    }

    /** Condition evaluation for one candidate target. */
    public record HitDecision(boolean dismount, boolean knockback, boolean damage) {}

    public static HitDecision decide(Condition dismount, Condition knockback, Condition damage,
            int usedTicks, float attackProjection, float relative, float coefficient) {
        boolean d = dismount != null && dismount.test(usedTicks, attackProjection, relative, coefficient);
        boolean k = knockback != null && knockback.test(usedTicks, attackProjection, relative, coefficient);
        boolean h = damage != null && damage.test(usedTicks, attackProjection, relative, coefficient);
        return new HitDecision(d, k, h);
    }

    public static boolean anyEffect(HitDecision decision) {
        return decision.dismount() || decision.knockback() || decision.damage();
    }

    /**
     * stabAttack damage chain order, transcribed as step names: the guarded
     * hook calls 1.21.1 damage / knockback / unmount / durability / post-attack
     * APIs in exactly this order.
     */
    public static final List<String> STAB_CHAIN = List.of(
            "enchantment_modified_damage",
            "knockback",
            "knockback_again",
            "unmount_vehicle",
            "item_durability",
            "post_attack_effects");

    /** PiercingWeapon.attack observable order after the hit loop. */
    public static final List<String> PIERCING_ORDER = List.of(
            "post_attack", "post_piercing_attack", "hit_sound_if_hit", "swing_sound",
            "swing_and_reset_attack_strength");
}
