package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;

/** MC-311195, fixed in 26.4: "Placed armor stands are rotated incorrectly
 *  for one tick".
 *
 *  26.4 ArmorStand.recreateFromPacket calls snapToYRot(getYRot()), and
 *  ArmorStand.snapToYRot(f) assigns exactly four fields:
 *      yBodyRot = yBodyRotO = f;  yHeadRot = yHeadRotO = f;
 *  (verified against the pinned 26.4 client.jar bytecode). This syncs the
 *  previous-frame body/head rotations so the client's first interpolation
 *  frame starts from the placed rotation.
 *
 *  The earlier version of this mixin called setOldPosAndRot() instead, which
 *  touches xo/yo/zo/yRotO/xRotO and does NOT set the four body/head fields:
 *  it was a guessed, behaviourally different substitute, now removed.
 *
 *  A->B on the 1.21.1 carrier: the same four assignments after the native
 *  NBT read. Injection TIMING still differs: 26.4 fixes it in the client
 *  recreateFromPacket path, while 1.21.1's nearest native carrier is
 *  readAdditionalSaveData. That carrier difference is an explicit boundary
 *  in docs/known_diffs.md, not a claim of identical timing. */
@Mixin(ArmorStand.class)
public class ArmorStandPlacementRotationMixin {
    @Shadow private float yBodyRot;
    @Shadow private float yBodyRotO;
    @Shadow private float yHeadRot;
    @Shadow private float yHeadRotO;

    /** 26.4 ArmorStand.snapToYRot(float), field for field. */
    private void backfill$snapToYRot(float yRot) {
        this.yBodyRot = yRot;
        this.yBodyRotO = yRot;
        this.yHeadRot = yRot;
        this.yHeadRotO = yRot;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void backfill$snapPlacementRotation(CompoundTag tag, CallbackInfo ci) {
        if (BackfillGuards.active()) {
            backfill$snapToYRot(((ArmorStand) (Object) this).getYRot());
        }
    }
}
