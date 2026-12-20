package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.AxolotlRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

/** 26.4 has axolotl_<variant>_baby.png per colour; 1.21.1 selects the adult
 *  texture by Axolotl.Variant, so the baby switch keeps the variant index. */
@Mixin(AxolotlRenderer.class)
public class AxolotlBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Axolotl axolotl, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && axolotl.isBaby()) {
            cir.setReturnValue(BabyTextures.axolotl(axolotl.getVariant().getId()));
        }
    }
}
