package vanillabackfill.content.frost;

import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

/** Card ice_ball: 26.4 IceBallItem.use (decompiled logic txt):
 *  play ICE_BALL_THROW at volume 0.5, pitch 0.4/(random.nextFloat()*0.4+0.8);
 *  on server spawn projectile from rotation with 0.0 divergence, 1.5 force,
 *  1.0 inaccuracy; award USED stat; consume 1; return success.
 *  1.21.1's SnowballItem.use is the same shape (Level/Player/InteractionHand,
 *  playSound, shootFromRotation, awardStat, shrink) - a real native carrier. */
public final class IceBallItem extends Item {
    public static final float PROJECTILE_FORCE = 1.5F;
    public static final float DIVERGENCE = 0.0F;
    public static final float INACCURACY = 1.0F;

    public IceBallItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                FrostSounds.get("entity.ice_ball.throw"), SoundSource.NEUTRAL, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (level instanceof ServerLevel serverLevel) {
            IceBall ball = new IceBall(level, player, stack);
            ball.shootFromRotation(player, player.getXRot(), player.getYRot(),
                    DIVERGENCE, PROJECTILE_FORCE, INACCURACY);
            serverLevel.addFreshEntity(ball);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
