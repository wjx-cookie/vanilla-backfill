package vanillabackfill.content.frost;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** Card ice_ball: 26.4 IceBall extends ThrowableBallProjectile with
 *      getDefaultItem -> Items.ICE_BALL
 *      getDamage -> ceil(clamp(getDeltaMovement().length() * 1.3, 0, INT_MAX))
 *      getHitSound -> SoundEvents.ICE_BALL_BREAK
 *  1.21.1 HAS ThrowableItemProjectile (three ctors, setItem/getItem,
 *  getDefaultItem), Projectile.onHitEntity and DamageSources.thrown:
 *  Snowball.onHitEntity uses exactly that chain with 0.0F damage. The 26.4
 *  speed-scaled 1.3 formula is carried here on the native projectile chain,
 *  with 1.21.1's hurt() float damage (ceil+clamp preserved). */
public final class IceBall extends ThrowableItemProjectile {
    public static final double BASE_DAMAGE = 1.3;

    public IceBall(EntityType<? extends IceBall> type, Level level) {
        super(type, level);
    }

    public IceBall(Level level, LivingEntity owner, ItemStack stack) {
        super(FrostEntityTypes.ICE_BALL, owner, level);
        setItem(stack);
    }

    public IceBall(Level level, double x, double y, double z, ItemStack stack) {
        super(FrostEntityTypes.ICE_BALL, x, y, z, level);
        setItem(stack);
    }

    @Override
    protected Item getDefaultItem() {
        return FrostItems.get("ice_ball");
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        float damage = (float) Math.ceil(Math.min(Math.max(
                this.getDeltaMovement().length() * BASE_DAMAGE, 0.0), Integer.MAX_VALUE));
        result.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), damage);
        this.playSound(FrostSounds.get("entity.ice_ball.break"), 1.0F, 1.0F);
    }
}
