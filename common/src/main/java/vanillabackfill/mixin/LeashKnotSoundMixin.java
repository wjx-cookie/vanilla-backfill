package vanillabackfill.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.ghasts.GhastsSounds;

/**
 * Card leash_knot_break_sound. 26.4 changed the lead sound ids:
 *   LeashFenceKnotEntity.dropItem plays SoundEvents.LEAD_UNTIED
 *     ("item.lead.untied") instead of 1.21.1's LEASH_KNOT_BREAK;
 *   playPlacementSound / on-place plays LEAD_TIED ("item.lead.tied")
 *     instead of LEASH_KNOT_PLACE;
 *   Leashable.tickLeash plays LEAD_BREAK ("item.lead.break") at the
 *     leash holder when the lead snaps (26.4 Leashable.java:161).
 *
 * Guard HEAD injections on 1.21.1's own methods: guard miss is byte-for-byte
 * vanilla. Every id is registered by GhastsSounds and gated on the exact
 * 26.4 audio channel; no 1.21.1 lookalike is substituted.
 */
@Mixin(LeashFenceKnotEntity.class)
public class LeashKnotSoundMixin {
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void backfill$leadUntied(Entity causedBy, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        LeashFenceKnotEntity knot = (LeashFenceKnotEntity) (Object) this;
        knot.playSound(GhastsSounds.get("item.lead.untied"), 1.0F, 1.0F);
        ci.cancel();
    }

    @Inject(method = "playPlacementSound", at = @At("HEAD"), cancellable = true)
    private void backfill$leadTied(CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        LeashFenceKnotEntity knot = (LeashFenceKnotEntity) (Object) this;
        knot.playSound(GhastsSounds.get("item.lead.tied"), 1.0F, 1.0F);
        ci.cancel();
    }
}
