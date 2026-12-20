package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.storage.SalmonVariants;

/** 26.4 Salmon.saveToBucketTag's SALMON_SIZE copy, guarded, plus the native
 *  bucket-data channel that 1.21.1 MobBucketItem actually reads back. */
@Mixin(AbstractFish.class)
public class SalmonBucketMixin {
    @Inject(method = "saveToBucketTag", at = @At("TAIL"))
    private void backfill$saveVariant(ItemStack stack, CallbackInfo ci) {
        if (!SalmonVariants.isSalmon(this)) return;
        SalmonVariants.saveToBucket((Salmon) (Object) this, stack);
    }

    @Inject(method = "loadFromBucketTag", at = @At("TAIL"))
    private void backfill$loadVariant(CompoundTag tag, CallbackInfo ci) {
        if (!SalmonVariants.isSalmon(this)) return;
        SalmonVariants.loadFromBucket((Salmon) (Object) this, tag);
    }
}
