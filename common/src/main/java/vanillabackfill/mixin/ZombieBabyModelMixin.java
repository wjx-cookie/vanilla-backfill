package vanillabackfill.mixin;

import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.client.BabyModelTextures;

/** Card baby_mob_models: 26.4 ZombieRenderer uses a dedicated baby texture;
 *  1.21.1's ZombieRenderer.getTextureLocation is the native carrier for the
 *  guarded switch (model geometry / collision / drops stay 1.21.1). */
@Mixin(ZombieRenderer.class)
public class ZombieBabyModelMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Zombie entity,
                                      CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && entity.isBaby()) {
            cir.setReturnValue(BabyModelTextures.of("textures/entity/zombie/zombie_baby.png"));
        }
    }
}
