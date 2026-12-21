package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;

/** MC-311788, fixed in 26.4: "Teleporting item frames moves them further
 *  than it should visually".
 *
 *  1.21.1 Entity.trackingPosition() returns this.position() (the entity's
 *  visual centre), so a teleported hanging entity is tracked from a point
 *  offset from its attached block. 26.4 HangingEntity overrides
 *      public Vec3 trackingPosition() { return Vec3.atLowerCornerOf(this.pos); }
 *  with pos being the attached block position.
 *
 *  A->B on the 1.21.1 carrier: inject into the inherited trackingPosition
 *  for HangingEntity and return the attached-block corner, exactly the 26.4
 *  value. Only hanging entities are affected. */
@Mixin(HangingEntity.class)
public class HangingEntityTrackingFixMixin {
    @Shadow protected BlockPos pos;

    @Inject(method = "trackingPosition()Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"), cancellable = true)
    private void backfill$hangingTrackingPosition(CallbackInfoReturnable<Vec3> cir) {
        if (BackfillGuards.active()) {
            cir.setReturnValue(Vec3.atLowerCornerOf(this.pos));
        }
    }
}
