package vanillabackfill.mixin;

import net.minecraft.nbt.CompoundTag;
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
 *  A->B on 1.21.1 natives: after the NBT read, re-apply the direction and
 *  reset old position/rotation so the client-side interpolation starts from
 *  the new facing. This reproduces the 26.4 recreateFromPacket behaviour on
 *  the 1.21.1 HangingEntity carrier; 1.21.1 has no getAddEntityPacket
 *  direction field, documented as the remaining difference. */
@Mixin(ItemFrame.class)
public class ItemFrameFacingSyncMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void backfill$resyncFacing(CompoundTag tag, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        ItemFrame self = (ItemFrame) (Object) this;
        self.setDirection(self.getDirection());
        self.setOldPosAndRot();
    }
}
