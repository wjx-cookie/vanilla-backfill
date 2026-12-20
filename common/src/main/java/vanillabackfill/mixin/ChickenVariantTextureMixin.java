package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** Client-only: 26.4 chicken_variant's asset_id / baby_asset_id
 *  (chicken_temperate / warm / cold, and their _baby counterparts). */
@Mixin(ChickenRenderer.class)
public class ChickenVariantTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$chickenVariantTexture(Chicken chicken, CallbackInfoReturnable<ResourceLocation> cir) {
        if (!BabyTextures.active()) return;
        cir.setReturnValue(TemperatureVariants.texture("chicken",
                chicken.getEntityData().get(TemperatureVariants.DATA_CHICKEN), chicken.isBaby()));
    }
}
