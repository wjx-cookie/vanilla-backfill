package vanillabackfill.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;

/** MC-296053 ("Item frames don't update properly when modifying their Facing
 *  NBT tag") + MC-299060 ("Setting item frames' direction with commands can
 *  cause desyncs"), both fixed in 26.4.
 *
 *  1.21.1 ItemFrame.readAdditionalSaveData ends with
 *      this.setDirection(Direction.from3DDataValue(tag.getByte("Facing")));
 *  and setDirection updates yRot/yRotO/recalculateBoundingBox, but the
 *  client's spawn packet still carries the OLD direction, so an entity
 *  reloaded from NBT or changed by /data merge renders with the old facing.
 *  26.4 HangingEntity replaced this with setDirectionRaw + getAddEntityPacket
 *  (packet carries direction.get3DDataValue()) + recreateFromPacket (client
 *  calls setDirection and setOldPosAndRot).
 *
 *  A->B on 1.21.1 natives: inject at the TAIL of the native protected
 *  setDirection (the single funnel for NBT reads, placement and commands)
 *  and reset old position/rotation, reproducing 26.4 recreateFromPacket's
 *  setOldPosAndRot() on the 1.21.1 carrier. Remaining difference: 1.21.1's
 *  HangingEntity has no getAddEntityPacket direction field; replacing that
 *  would change the entity spawn protocol, documented in bugfix_status.md. */
@Mixin(ItemFrame.class)
public class ItemFrameFacingSyncMixin {
    @Inject(method = "setDirection", at = @At("TAIL"))
    private void backfill$resyncFacing(Direction direction, CallbackInfo ci) {
        if (BackfillGuards.active()) {
            ((ItemFrame) (Object) this).setOldPosAndRot();
        }
    }
}
