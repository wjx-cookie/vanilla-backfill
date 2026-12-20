package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** Client-only: 26.4 cow_variant's asset_id / baby_asset_id. */
@Mixin(CowRenderer.class)
public class CowVariantTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$cowVariantTexture(Cow cow, CallbackInfoReturnable<ResourceLocation> cir) {
        if (!BabyTextures.active()) return;
        cir.setReturnValue(TemperatureVariants.texture("cow",
                cow.getEntityData().get(TemperatureVariants.DATA_COW), cow.isBaby()));
    }
}
