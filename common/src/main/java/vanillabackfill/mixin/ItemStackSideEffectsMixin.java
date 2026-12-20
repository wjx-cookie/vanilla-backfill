package vanillabackfill.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.storage.RarityRebalance;
import vanillabackfill.content.storage.StorageComponents;
import vanillabackfill.content.storage.StorageUseLogic;

/**
 * Two guarded ItemStack injections:
 *  - finishUsingItem: 26.4 applies USE_REMAINDER and USE_COOLDOWN right after
 *    Item.finishUsingItem (ItemStack.java 398-418); 1.21.1 has no such step.
 *  - getRarity: the 85-item rebalance. 26.4's method is byte-for-byte the same
 *    as 1.21.1's except for the base value, so the enchantment promotion switch
 *    is reproduced verbatim in RarityRebalance.rarity().
 */
@Mixin(ItemStack.class)
public class ItemStackSideEffectsMixin {

    @Inject(method = "finishUsingItem", at = @At("HEAD"), cancellable = true)
    private void backfill$afterUse(Level level, LivingEntity user, CallbackInfoReturnable<ItemStack> cir) {
        if (!BackfillGuards.active()) return;
        ItemStack self = (ItemStack) (Object) this;
        ItemStack before = self.copy();
        if (StorageComponents.USE_REMAINDER == null || StorageComponents.USE_COOLDOWN == null) return;
        if (!before.has(StorageComponents.USE_REMAINDER) && !before.has(StorageComponents.USE_COOLDOWN)) return;
        // Reproduce 1.21.1's one line, then 26.4's applyAfterUseComponentSideEffects.
        ItemStack result = self.getItem().finishUsingItem(self, level, user);
        cir.setReturnValue(StorageUseLogic.applyAfterUseComponentSideEffects(result, before, user));
    }

    @Inject(method = "getRarity", at = @At("HEAD"), cancellable = true)
    private void backfill$rarity(CallbackInfoReturnable<Rarity> cir) {
        if (!BackfillGuards.active()) return;
        ItemStack self = (ItemStack) (Object) this;
        Rarity base = RarityRebalance.baseRarity(self);
        if (base == null) return;
        cir.setReturnValue(RarityRebalance.rarity(self, base));
    }
}
