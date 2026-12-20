package vanillabackfill.mixin;

import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;

@Mixin(DrownedRenderer.class)
public class DrownedBabyTextureMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Zombie zombie, CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && zombie.isBaby()) cir.setReturnValue(BabyTextures.DROWNED);
    }
}
