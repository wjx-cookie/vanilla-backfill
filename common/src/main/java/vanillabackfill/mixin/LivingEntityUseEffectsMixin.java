package vanillabackfill.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.storage.StorageComponents.ConsumableValue;
import vanillabackfill.content.storage.StorageConsumableLogic;

/**
 * 26.4 Consumable.emitParticlesAndSounds is reached from two places:
 * ItemStack.onUseTick (5 particles, gated by the 4-tick/0.21875 predicate) and
 * Consumable.onConsume (16 particles at completion). 1.21.1 has the exact
 * same two call points in LivingEntity: updateUsingItem -> triggerItemUseEffects
 * (stack, 5), and completeUsingItem -> triggerItemUseEffects(stack, 16), with
 * the identical gating predicate in shouldTriggerItemUseEffects. So the old
 * method already does the scheduling; this guarded injection only replaces
 * what is emitted with the component's own values.
 */
@Mixin(LivingEntity.class)
public class LivingEntityUseEffectsMixin {

    @Inject(method = "triggerItemUseEffects", at = @At("HEAD"), cancellable = true)
    private void backfill$consumableEffects(ItemStack stack, int count, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        ConsumableValue value = StorageConsumableLogic.component(stack);
        if (value == null) return;
        LivingEntity self = (LivingEntity) (Object) this;
        StorageConsumableLogic.emitParticlesAndSounds(value, self.getRandom(), self, stack, count);
        ci.cancel();
    }
}
