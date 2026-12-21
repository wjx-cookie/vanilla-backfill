package vanillabackfill.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;

/** MC-8959 / MC-44560 / MC-50749 / MC-135211 / MC-135212 (the 26.4
 *  "entities auto-jump in water / against walls" group).
 *
 *  26.4 LocalPlayer.aiStep changed the auto-jump space-correction block to
 *      if (!this.noPhysics && !this.isPassenger()) { moveTowardsClosestSpace(...); }
 *  where 1.21.1 has only
 *      if (!this.noPhysics) { moveTowardsClosestSpace(...); }
 *  The four moveTowardsClosestSpace calls push a riding player out of a
 *  block/water edge and feed the auto-jump chain.
 *
 *  A->B on 1.21.1 natives: cancel moveTowardsClosestSpace for a passenger
 *  Player, reproducing the 26.4 condition without replacing LocalPlayer's
 *  entire rewritten input/auto-jump system (KeyPresses, sprint window,
 *  client-controlled movement) which would be a giant incompatibility.
 *  The rest of the group's fixes live in 26.4's rewritten Entity.move and
 *  fluid interaction, see docs/bugfix_status.md. */
@Mixin(Entity.class)
public class PassengerAutoJumpMixin {
    @Inject(method = "moveTowardsClosestSpace", at = @At("HEAD"), cancellable = true)
    private void backfill$noPassengerAutoJumpPush(double x, double z, CallbackInfo ci) {
        if (BackfillGuards.active()
                && (Object) this instanceof Player player
                && player.isPassenger()) {
            ci.cancel();
        }
    }
}
