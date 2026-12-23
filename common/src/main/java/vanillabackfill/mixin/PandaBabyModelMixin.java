package vanillabackfill.mixin;

import net.minecraft.world.entity.animal.Panda;
import net.minecraft.client.renderer.entity.PandaRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.client.BabyModelTextures;

/** Card baby_mob_models: 26.4 PandaRenderer uses a dedicated baby texture;
 *  1.21.1's PandaRenderer.getTextureLocation is the native carrier for the
 *  guarded switch (model geometry / collision / drops stay 1.21.1). */
@Mixin(PandaRenderer.class)
public class PandaBabyModelMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Panda entity,
                                      CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && entity.isBaby()) {
            cir.setReturnValue(BabyModelTextures.of("textures/entity/panda/panda_baby.png"));
        }
    }
}
