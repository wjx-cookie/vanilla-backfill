package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.GlowSquidRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.GlowSquid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

@Mixin(GlowSquidRenderer.class)
public class GlowSquidBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(GlowSquid squid, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && squid.isBaby()) cir.setReturnValue(BabyTextures.GLOW_SQUID);
    }
}
