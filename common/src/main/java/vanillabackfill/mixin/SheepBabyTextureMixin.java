package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Sheep;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

/** Client-only: 26.4 SheepRenderer.getTextureLocation(state) returns
 *  sheep_baby.png for a baby; 1.21.1 always returns sheep.png. Guarded HEAD
 *  injection, same carrier as the aquatic baby-texture mixins. Model geometry
 *  stays 1.21.1's, so behaviour and drops are unchanged. */
@Mixin(SheepRenderer.class)
public class SheepBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Sheep sheep, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && sheep.isBaby()) cir.setReturnValue(BabyTextures.SHEEP_BABY);
    }
}
