package vanillabackfill.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.vegetation.WolfSoundSets;

/**
 * 26.4 Wolf reads getSoundSet() (adult or baby sounds of its
 * WOLF_SOUND_VARIANT) in getAmbientSound / getHurtSound / getDeathSound /
 * playStepSound. 1.21.1 has hard-coded SoundEvents constants there.
 *
 * These are guarded HEAD/RETURN injections on 1.21.1's own overridable
 * methods; no @Overwrite, no global redirect, guard miss is byte-for-byte
 * vanilla. The 26.4 branch logic is reproduced in WolfSoundSets.
 * canArmorAbsorb is private in 1.21.1, so the hurt injection sits at RETURN
 * and keeps the vanilla armour-absorb result instead of exposing it.
 */
@Mixin(Wolf.class)
public class WolfSoundVariantMixin {
    @Inject(method = "getAmbientSound", at = @At("HEAD"), cancellable = true)
    private void backfill$wolfAmbient(CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        cir.setReturnValue(WolfSoundSets.ambient((Wolf) (Object) this));
    }

    @Inject(method = "getHurtSound", at = @At("RETURN"), cancellable = true)
    private void backfill$wolfHurt(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        if (cir.getReturnValue() == SoundEvents.WOLF_ARMOR_DAMAGE) return;
        cir.setReturnValue(WolfSoundSets.hurt((Wolf) (Object) this));
    }

    @Inject(method = "getDeathSound", at = @At("HEAD"), cancellable = true)
    private void backfill$wolfDeath(CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        cir.setReturnValue(WolfSoundSets.death((Wolf) (Object) this));
    }

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void backfill$wolfStep(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        Wolf wolf = (Wolf) (Object) this;
        wolf.playSound(WolfSoundSets.step(wolf), 0.15F, 1.0F);
        ci.cancel();
    }
}
