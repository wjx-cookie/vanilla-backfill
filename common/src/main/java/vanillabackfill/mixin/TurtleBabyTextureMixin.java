package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.TurtleRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Turtle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

@Mixin(TurtleRenderer.class)
public class TurtleBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Turtle turtle, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && turtle.isBaby()) cir.setReturnValue(BabyTextures.TURTLE);
    }
}
