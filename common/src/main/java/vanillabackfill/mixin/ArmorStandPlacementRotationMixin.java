package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;

/** MC-311195, fixed in 26.4: "Placed armor stands are rotated incorrectly
 *  for one tick".
 *
 *  26.4 HangingEntity.recreateFromPacket calls setOldPosAndRot() right after
 *  setDirection(...) so the client's first interpolation frame starts from
 *  the placed rotation, not from the pre-placement packet rotation. 1.21.1
 *  has no recreateFromPacket; its ArmorStand takes the rotation from NBT in
 *  readAdditionalSaveData without resetting old rotation.
 *
 *  A->B on the 1.21.1 carrier: reset old position/rotation after the NBT
 *  read, the same call 26.4 uses, on the native ArmorStand. Remaining
 *  difference (documented): 1.21.1's spawn packet has no direction field, so
 *  the pure client-side spawn path is not covered by this injection. */
@Mixin(ArmorStand.class)
public class ArmorStandPlacementRotationMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void backfill$resetOldRotation(CompoundTag tag, CallbackInfo ci) {
        if (BackfillGuards.active()) {
            ((ArmorStand) (Object) this).setOldPosAndRot();
        }
    }
}
