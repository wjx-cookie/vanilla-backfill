package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.RabbitRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Rabbit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.client.RabbitModelTextures;

/** Card rabbit_model: 1.21.1 RabbitRenderer.getTextureLocation(Rabbit) is the
 *  native carrier for the guarded baby-texture switch (same pattern as the
 *  landed baby_mob_models mixins). Collision, behaviour and drops stay
 *  1.21.1; only the client texture changes. */
@Mixin(RabbitRenderer.class)
public class RabbitBabyModelMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Rabbit rabbit, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && rabbit.isBaby()) {
            cir.setReturnValue(RabbitModelTextures.baby(rabbit));
        }
    }
}
