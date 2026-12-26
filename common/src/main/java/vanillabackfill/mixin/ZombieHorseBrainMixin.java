package vanillabackfill.mixin;

import com.mojang.serialization.Dynamic;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.content.spearrider.SpearRiderBrain;

/** Card zombie_horseman: 1.21.1's ZombieHorse DOES have the native
 *  brainProvider()/makeBrain(Dynamic) hooks (inherited from Mob); the
 *  three 26.4 Behaviors are attached here through Brain.addActivity, the
 *  same native chain CopperGolemAi uses. No vanilla class is replaced. */
@Mixin(ZombieHorse.class)
public class ZombieHorseBrainMixin {
    @Inject(method = "brainProvider", at = @At("HEAD"), cancellable = true)
    private void backfill$spearRiderProvider(CallbackInfoReturnable<Brain.Provider<?>> ci) {
        ci.setReturnValue(SpearRiderBrain.provider());
    }

    @Inject(method = "makeBrain", at = @At("HEAD"), cancellable = true)
    private void backfill$spearRiderBrain(Dynamic<?> dynamic,
            CallbackInfoReturnable<Brain<?>> ci) {
        ci.setReturnValue(SpearRiderBrain.makeBrain(
                SpearRiderBrain.provider().makeBrain(dynamic)));
    }
}
