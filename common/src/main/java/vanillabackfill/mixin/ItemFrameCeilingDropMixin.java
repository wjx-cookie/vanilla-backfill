package vanillabackfill.mixin;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vanillabackfill.BackfillGuards;

/** MC-123848, fixed in 26.4: "Item frames (and items within) drop atop the
 *  block they're attached to instead of under it when removed from a ceiling".
 *
 *  26.4 ItemFrame.dropItem computes
 *      float yItemOffset = this.getDirection() == Direction.DOWN ? -0.25F : 0.0F;
 *  and passes it to both spawnAtLocation calls. 1.21.1's ItemFrame calls
 *  spawnAtLocation(stack) with no offset (Entity.spawnAtLocation(ItemStack)
 *  delegates to spawnAtLocation(stack, 0.0F)).
 *
 *  Modify the y-offset argument on 1.21.1's native
 *  Entity.spawnAtLocation(ItemStack, float) for DOWN-facing item frames: the
 *  same -0.25F value, applied by the same native carrier 26.4 uses, with no
 *  replacement of any 1.21.1 layer. Only item frames with direction DOWN are
 *  affected; everything else keeps yOffset untouched. */
@Mixin(Entity.class)
public class ItemFrameCeilingDropMixin {
    @ModifyVariable(
        method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
        at = @At("HEAD"), argsOnly = true)
    private float backfill$ceilingFrameDropOffset(float yOffset) {
        if (BackfillGuards.active()
                && (Object) this instanceof ItemFrame
                && ((HangingEntity) (Object) this).getDirection() == Direction.DOWN) {
            return yOffset - 0.25F;
        }
        return yOffset;
    }
}
