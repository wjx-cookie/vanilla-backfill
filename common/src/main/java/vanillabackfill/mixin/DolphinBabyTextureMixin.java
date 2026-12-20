package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Dolphin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

@Mixin(DolphinRenderer.class)
public class DolphinBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Dolphin dolphin, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && dolphin.isBaby()) cir.setReturnValue(BabyTextures.DOLPHIN);
    }
}
