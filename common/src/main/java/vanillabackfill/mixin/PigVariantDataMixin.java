package vanillabackfill.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** Guarded native INT accessor for the pig's temperate/warm/cold variant. */
@Mixin(Pig.class)
public class PigVariantDataMixin {
    @Inject(method = "defineSynchedData", at = @At("RETURN"))
    private void backfill$pigVariantData(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if (BackfillGuards.active()) builder.define(TemperatureVariants.DATA_PIG, TemperatureVariants.TEMPERATE);
    }
}
