package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Salmon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.content.storage.SalmonVariants;

/**
 * Card salmon_size_variants: 26.4 Salmon.defineSynchedData /
 * getDefaultDimensions / addAdditionalSaveData / readAdditionalSaveData,
 * reached through guarded injections on the 1.21.1 superclass. A guard miss
 * leaves every 1.21.1 method body untouched.
 *
 * onSyncedDataUpdated is NOT injected: 1.21.1 Entity.onSyncedDataUpdated(
 * EntityDataAccessor) already calls refreshDimensions(), exactly what 26.4
 * Salmon's override does.
 */
@Mixin(LivingEntity.class)
public class SalmonDimensionsMixin {

    private boolean backfill$isSalmon() {
        return SalmonVariants.isSalmon(this);
    }

    @Inject(method = "defineSynchedData", at = @At("TAIL"))
    private void backfill$defineVariant(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if (!backfill$isSalmon()) return;
        SalmonVariants.define(builder);
    }

    @Inject(method = "getDefaultDimensions", at = @At("RETURN"), cancellable = true)
    private void backfill$scaleDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (!backfill$isSalmon()) return;
        cir.setReturnValue(cir.getReturnValue().scale(SalmonVariants.scale((Salmon) (Object) this)));
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void backfill$saveVariant(CompoundTag tag, CallbackInfo ci) {
        if (!backfill$isSalmon()) return;
        SalmonVariants.save((Salmon) (Object) this, tag);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void backfill$loadVariant(CompoundTag tag, CallbackInfo ci) {
        if (!backfill$isSalmon()) return;
        SalmonVariants.load((Salmon) (Object) this, tag);
    }
}
