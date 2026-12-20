package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.SquidRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Squid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

/** Client-only: 26.4 SquidRenderer.getTextureLocation(state) picks the baby
 *  texture when state.isBaby; 1.21.1 passes the entity, so the same switch is
 *  a guarded HEAD injection. */
@Mixin(SquidRenderer.class)
public class SquidBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Squid squid, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && squid.isBaby()) cir.setReturnValue(BabyTextures.SQUID);
    }
}
