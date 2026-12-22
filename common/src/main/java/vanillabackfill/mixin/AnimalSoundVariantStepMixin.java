package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.juvenile.AnimalSoundSets;

/** 26.4 playStepSound reads the variant sound set's step_sound slot.
 *  1.21.1 declares playStepSound(BlockPos, BlockState) on Mob; a multi-class
 *  mixin cannot determine that descriptor (CI build error), so the step hook
 *  sits on Mob itself and only acts for the four landed animal kinds. */
@Mixin(Mob.class)
public class AnimalSoundVariantStepMixin {
    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void backfill$animalStep(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        Mob mob = (Mob) (Object) this;
        if (AnimalSoundSets.kind(mob).isEmpty()) return;
        net.minecraft.sounds.SoundEvent e = AnimalSoundSets.step(mob);
        if (e != null) {
            mob.playSound(e, 0.15F, 1.0F);
            ci.cancel();
        }
    }
}
