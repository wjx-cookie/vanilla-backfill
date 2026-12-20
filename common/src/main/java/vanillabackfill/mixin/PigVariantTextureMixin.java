package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** Client-only: 26.4 pig_variant's asset_id / baby_asset_id. */
@Mixin(PigRenderer.class)
public class PigVariantTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$pigVariantTexture(Pig pig, CallbackInfoReturnable<ResourceLocation> cir) {
        if (!BabyTextures.active()) return;
        cir.setReturnValue(TemperatureVariants.texture("pig",
                pig.getEntityData().get(TemperatureVariants.DATA_PIG), pig.isBaby()));
    }
}
