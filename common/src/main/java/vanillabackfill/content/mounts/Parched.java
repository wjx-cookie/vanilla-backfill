package vanillabackfill.content.mounts;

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
 *  MobEffectInstance(Holder<MobEffect>, int): exact native carrier for the
 *  weakness-arrow chain. Attribute supplier / attack-interval hooks are
 *  explicit gaps. */
public final class Parched extends AbstractSkeleton {
    public static final int WEAKNESS_DURATION = 600;

    public Parched(EntityType<? extends AbstractSkeleton> type, Level level) {
        super(type, level);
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
