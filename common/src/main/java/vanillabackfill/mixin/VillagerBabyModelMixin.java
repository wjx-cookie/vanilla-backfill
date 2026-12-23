package vanillabackfill.mixin;

import net.minecraft.world.entity.npc.Villager;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.client.BabyTextures;
import vanillabackfill.client.BabyModelTextures;

/** Card baby_mob_models: 26.4 VillagerRenderer uses a dedicated baby texture;
 *  1.21.1's VillagerRenderer.getTextureLocation is the native carrier for the
 *  guarded switch (model geometry / collision / drops stay 1.21.1). */
@Mixin(VillagerRenderer.class)
public class VillagerBabyModelMixin {
    @Inject(method = "getTextureLocation", at = @At("HEAD"), cancellable = true)
    private void backfill$babyTexture(Villager entity,
                                      CallbackInfoReturnable<ResourceLocation> cir) {
        if (BabyTextures.active() && entity.isBaby()) {
            cir.setReturnValue(BabyModelTextures.of("textures/entity/villager/villager_baby.png"));
        }
    }
}
