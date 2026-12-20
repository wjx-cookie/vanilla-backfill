package vanillabackfill.mixin;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.storage.StorageComponents.ConsumableValue;
import vanillabackfill.content.storage.StorageConsumableLogic;

/**
 * Guarded carrier for 26.4 Item.use / finishUsingItem / getUseAnimation /
 * getUseDuration CONSUMABLE branches (verified against 26.4 Item.java lines
 * 204-232, 263-270). A guard miss leaves the 1.21.1 method body untouched.
 */
@Mixin(Item.class)
public class ItemConsumableMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void backfill$consumableUse(Level level, Player player, InteractionHand hand,
                                        CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        if (!BackfillGuards.active()) return;
        ItemStack stack = player.getItemInHand(hand);
        if (StorageConsumableLogic.component(stack) == null) return;
        cir.setReturnValue(StorageConsumableLogic.startConsuming(player, stack, hand));
    }

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void backfill$consumableFinish(ItemStack stack, Level level, LivingEntity entity,
                                           CallbackInfoReturnable<ItemStack> cir) {
        if (!BackfillGuards.active()) return;
        ConsumableValue value = StorageConsumableLogic.component(stack);
        if (value == null) return;
        cir.setReturnValue(StorageConsumableLogic.onConsume(value, level, entity, stack));
    }

    @Inject(method = "getUseAnimation", at = @At("HEAD"), cancellable = true)
    private void backfill$consumableAnimation(ItemStack stack, CallbackInfoReturnable<UseAnim> cir) {
        if (!BackfillGuards.active()) return;
        ConsumableValue value = StorageConsumableLogic.component(stack);
        if (value != null) cir.setReturnValue(value.animation());
    }

    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void backfill$consumableDuration(ItemStack stack, LivingEntity entity,
                                             CallbackInfoReturnable<Integer> cir) {
        if (!BackfillGuards.active()) return;
        ConsumableValue value = StorageConsumableLogic.component(stack);
        if (value != null) cir.setReturnValue(value.consumeTicks());
    }
}
