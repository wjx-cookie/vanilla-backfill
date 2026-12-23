package vanillabackfill.content.frost;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Card freezing: 26.4 FreezingMobEffect (decompiled 26.4 source and pinned
 *  client.jar bytecode):
 *      super(HARMFUL, 10415854, ParticleTypes.FREEZING)
 *      applyEffectTick: living.freezeForTicks(1); return true
 *      shouldApplyEffectTickThisTick: return true
 *  A grep of the pinned 1.21.1 Entity mapping (mappings.mcio.dev 1.21.1
 *  net.minecraft.world.entity.Entity) shows getTicksFrozen()/setTicksFrozen(int)
 *  ARE present: 1.21.1's powdered-snow freezing chain is a real carrier for
 *  freezeForTicks(1), not "no carrier". 1.21.1's MobEffect also has the same
 *  applyEffectTick(LivingEntity,int) / shouldApplyEffectTickThisTick(int,int)
 *  hooks. The 26.4 particle is registered separately by FrostParticles. */
public final class FreezingMobEffect extends MobEffect {
    public FreezingMobEffect() {
        super(MobEffectCategory.HARMFUL, 10415854);
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        entity.setTicksFrozen(entity.getTicksFrozen() + 1);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }
}
