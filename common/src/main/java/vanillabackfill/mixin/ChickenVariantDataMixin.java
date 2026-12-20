package vanillabackfill.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.Chicken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** Guarded native INT accessor for the chicken's temperate/warm/cold variant. */
@Mixin(Chicken.class)
public class ChickenVariantDataMixin {
    @Inject(method = "defineSynchedData", at = @At("RETURN"))
    private void backfill$chickenVariantData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if (BackfillGuards.active()) builder.define(TemperatureVariants.DATA_CHICKEN, TemperatureVariants.TEMPERATE);
    }
}
