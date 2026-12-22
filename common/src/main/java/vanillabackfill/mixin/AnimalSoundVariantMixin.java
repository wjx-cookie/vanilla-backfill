package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.juvenile.AnimalSoundSets;

/** Card animal_sound_variants: 26.4 cat/chicken/cow/pig read the exact
 *  sound-id slots of their data-driven *_sound_variant set in
 *  getAmbientSound / getHurtSound / getDeathSound / playStepSound; 1.21.1
 *  hard-codes SoundEvents constants there. Guarded HEAD injections on those
 *  same overridable methods, no @Overwrite / global redirect; guard miss is
 *  byte-for-byte vanilla. Selection and slot values live in AnimalSoundSets
 *  (same UUID-stable approach as the landed wolf_sound_variants card).
 *
 *  Cat's isTame/isInLove/purreow branch is reproduced from the pinned 26.4
 *  Cat.getAmbientSound bytecode (nextInt(4), purr, purreow, ambient). */
@Mixin({Cat.class, Chicken.class, Cow.class, Pig.class})
public class AnimalSoundVariantMixin {
    @Inject(method = "getAmbientSound", at = @At("HEAD"), cancellable = true)
    private void backfill$animalAmbient(CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        Mob mob = (Mob) (Object) this;
        SoundEvent e = mob instanceof Cat cat
                ? AnimalSoundSets.ambient(cat) : AnimalSoundSets.ambient(mob);
        if (e != null) cir.setReturnValue(e);
    }

    @Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
    private void backfill$animalHurt(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        SoundEvent e = AnimalSoundSets.hurt((Mob) (Object) this);
        if (e != null) cir.setReturnValue(e);
    }

    @Inject(method = "getDeathSound", at = @At("HEAD"), cancellable = true)
    private void backfill$animalDeath(CallbackInfoReturnable<SoundEvent> cir) {
        if (!BackfillGuards.active()) return;
        SoundEvent e = AnimalSoundSets.death((Mob) (Object) this);
        if (e != null) cir.setReturnValue(e);
    }

    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void backfill$animalStep(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        Mob mob = (Mob) (Object) this;
        SoundEvent e = AnimalSoundSets.step(mob);
        if (e != null) {
            mob.playSound(e, 0.15F, 1.0F);
            ci.cancel();
        }
    }
}
