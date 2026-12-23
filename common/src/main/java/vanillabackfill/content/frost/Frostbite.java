package vanillabackfill.content.frost;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/** Card frostbite: 26.4 Frostbite extends RangedZombie (decompiled 26.4
 *  source) with FREEZING_TICKS_ON_MELEE = 60, MELEE_ATTACK_TICKS = 30,
 *  MAX_RANGED_ATTACK_DISTANCE = 16.0F and createAttributes() adding
 *  MAX_HEALTH 24.0 / MOVEMENT_SPEED 0.21. Its melee hit does
 *      livingEntity.addEffect(new MobEffectInstance(MobEffects.FREEZING, 60), this)
 *  1.21.1 HAS Zombie (extends Monster), MobEffectInstance and
 *  LivingEntity.addEffect(MobEffectInstance, Entity) - the native carriers for
 *  the melee freezing effect and the zombie AI. The 26.4 RangedZombie goal
 *  hierarchy is not present in 1.21.1; that ranged-attack behaviour is an
 *  explicit gap, the melee freezing chain is not. */
public final class Frostbite extends Zombie {
    public static final int FREEZING_TICKS_ON_MELEE = 60;
    public static final int MELEE_ATTACK_TICKS = 30;
    public static final float MAX_RANGED_ATTACK_DISTANCE = 16.0F;

    public Frostbite(EntityType<? extends Frostbite> type, Level level) {
        super(type, level);
    }

    /** 26.4 Frostbite.doHurtTarget: apply freezing for 60 ticks. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(
                    BuiltInRegistries.MOB_EFFECT.wrapAsHolder(FrostEffects.get("freezing")),
                    FREEZING_TICKS_ON_MELEE), this);
        }
        return hit;
    }
}
