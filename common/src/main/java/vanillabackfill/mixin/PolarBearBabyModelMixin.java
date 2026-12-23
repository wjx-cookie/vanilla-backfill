package vanillabackfill.mixin;

import net.minecraft.world.entity.animal.PolarBear;
import net.minecraft.client.renderer.entity.PolarBearRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.client.BabyModelTextures;

/** Card baby_mob_models: 26.4 PolarBearRenderer uses a dedicated baby texture;
 *  1.21.1's PolarBearRenderer.getTextureLocation is the native carrier for the
 *  guarded switch (model geometry / collision / drops stay 1.21.1). */
@Mixin(PolarBearRenderer.class)
public class PolarBearBabyModelMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(PolarBear entity,
                                      CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && entity.isBaby()) {
            cir.setReturnValue(BabyModelTextures.of("textures/entity/bear/polarbear_baby.png"));
        }
    }
}
