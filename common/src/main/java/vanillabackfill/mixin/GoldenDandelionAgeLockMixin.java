package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.juvenile.AgeLockData;
import vanillabackfill.content.juvenile.JuvenileRegistries;

/** Card golden_dandelion, behaviour layer: the 26.4 AgeableMob age lock.
 *
 *  26.4 (pinned client.jar, AgeableMob.class) uses a synched AGE_LOCKED
 *  boolean, NBT "AgeLocked", canAgeUp() = isBaby() && !isAgeLocked(),
 *  setAgeLockedData() and an ageLockParticleTimer feeding
 *  makeAgeLockedParticle(). Right-clicking a baby mob with the flower
 *  toggles the lock (mobInteract -> canUseGoldenDandelion -> setAgeLocked).
 *
 *  1.21.1 has AgeableMob.mobInteract / aiStep / defineSynchedData /
 *  addAdditionalSaveData / readAdditionalSaveData as native hooks, but no
 *  AGE_LOCKED accessor or particle timer: @Unique field + @Inject give the
 *  26.4 behaviour on those exact carriers. 26.4's aiStep does
 *  "if (canAgeUp()) i++ else i--" for a living mob with getAge() != 0;
 *  1.21.1's aiStep already does ++i for i<0 and --i for i>0, so the TAIL
 *  injection only needs to subtract 2 for a locked baby (net i-1, the
 *  26.4 !canAgeUp() branch) and run the particle timer every step.
 *
 *  The card's "staying near the flower pauses growth" snapshot is a loose
 *  paraphrase; the source-checked behaviour is the right-click toggle.
 *  Tadpole overrides getBabyStartAge() in 26.4 (Tadpole.class), so its
 *  -24000 start differs; documented in docs/known_diffs.md. */
@Mixin(AgeableMob.class)
public class GoldenDandelionAgeLockMixin {
    @Unique private int backfill$ageLockParticleTimer;

    @Inject(method = "defineSynchedData", at = @At("RETURN"))
    private void backfill$defineAgeLocked(SynchedEntityData.Builder builder, CallbackInfo ci) {
        if (BackfillGuards.active()) builder.define(AgeLockData.AGE_LOCKED, false);
    }

    /** 26.4 AgeableMob.mobInteract + canUseGoldenDandelion +
     *  setAgeLocked(Mob,Supplier,Player,ItemStack,Consumer). */
    @Inject(method = "mobInteract", at = @At("HEAD"), cancellable = true)
    private void backfill$goldenDandelionInteract(Player player, InteractionHand hand,
                                                  CallbackInfoReturnable<InteractionResult> cir) {
        if (!BackfillGuards.active()) return;
        AgeableMob mob = (AgeableMob) (Object) this;
        ItemStack stack = player.getItemInHand(hand);
        if (!AgeLockData.canUse(stack, mob.isBaby(), this.backfill$ageLockParticleTimer, mob)) {
            return;
        }
        this.backfill$ageLockParticleTimer = AgeLockData.setAgeLockedData(mob, mob.getEntityData());
        // 26.4 ItemStack.consume(1, player) does not consume in creative.
        if (!player.isCreative()) stack.shrink(1);
        boolean locked = mob.getEntityData().get(AgeLockData.AGE_LOCKED);
        if (!locked) mob.setPersistenceRequired();
        if (!mob.isSilent()) {
            mob.level().playSound(null, mob.blockPosition(),
                    locked ? JuvenileRegistries.sound("item.golden_dandelion.use")
                           : JuvenileRegistries.sound("item.golden_dandelion.unuse"),
                    SoundSource.PLAYERS);
        }
        cir.setReturnValue(InteractionResult.SUCCESS);
    }

    /** 26.4 aiStep's !canAgeUp() branch + makeAgeLockedParticle(). */
    @Inject(method = "aiStep", at = @At("TAIL"))
    private void backfill$ageLockStep(CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        AgeableMob mob = (AgeableMob) (Object) this;
        boolean locked = mob.getEntityData().get(AgeLockData.AGE_LOCKED);
        if (locked && mob.isBaby() && mob.getAge() < 0) {
            // 1.21.1's aiStep just did ++i; 26.4 does i-- (canAgeUp false).
            mob.setAge(mob.getAge() - 2);
        }
        this.backfill$ageLockParticleTimer = AgeLockData.makeParticle(
                mob.level(), mob, this.backfill$ageLockParticleTimer, locked);
    }

    /** 26.4 "AgeLocked" NBT bool, on 1.21.1's CompoundTag carriers. */
    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void backfill$saveAgeLocked(CompoundTag tag, CallbackInfo ci) {
        if (BackfillGuards.active()) {
            tag.putBoolean("AgeLocked",
                    ((AgeableMob) (Object) this).getEntityData().get(AgeLockData.AGE_LOCKED));
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void backfill$readAgeLocked(CompoundTag tag, CallbackInfo ci) {
        if (BackfillGuards.active()) {
            ((AgeableMob) (Object) this).getEntityData().set(
                    AgeLockData.AGE_LOCKED, tag.getBoolean("AgeLocked"));
        }
    }
}
