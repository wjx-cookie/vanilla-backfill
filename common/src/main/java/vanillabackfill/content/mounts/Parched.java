package vanillabackfill.content.mounts;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Card parched: 26.4 Parched.java (decompiled) overrides
 *  getArrow(ItemStack, float, @Nullable ItemStack):
 *      arrow = super.getArrow(...); if (arrow instanceof Arrow)
 *          arrow.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600));
 *  createAttributes() adds MAX_HEALTH 16.0; getHardAttackInterval() 50 /
 *  getAttackInterval() 70; PARCHED_* sound family.
 *  1.21.1 HAS AbstractSkeleton(EntityType<? extends AbstractSkeleton>, Level),
 *  protected getArrow(ItemStack, float, ItemStack), Arrow.addEffect and
 *  MobEffectInstance(Holder<MobEffect>, int) and the abstract
 *  AbstractSkeleton.getStepSound(): exact native carriers for the weakness-
 *  arrow chain and the parched step-sound family. Attribute supplier / attack-interval hooks are
 *  explicit gaps. */
public final class Parched extends AbstractSkeleton {
    public static final int WEAKNESS_DURATION = 600;

    public Parched(EntityType<? extends AbstractSkeleton> type, Level level) {
        super(type, level);
    }

    /** 26.4 Parched.getStepSound() -> SoundEvents.PARCHED_STEP, whose exact
     *  26.4 sound id is entity.parched.step (SoundEvents constant pool). */
    @Override
    protected SoundEvent getStepSound() {
        return MountSounds.get("entity.parched.step");
    }

    @Override
    protected AbstractArrow getArrow(ItemStack projectile, float power, ItemStack firingWeapon) {
        AbstractArrow arrow = super.getArrow(projectile, power, firingWeapon);
        if (arrow instanceof Arrow arrow2) {
            arrow2.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, WEAKNESS_DURATION));
        }
        return arrow;
    }
}
