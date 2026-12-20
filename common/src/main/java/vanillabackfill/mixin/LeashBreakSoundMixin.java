package vanillabackfill.mixin;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Leashable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.ghasts.GhastsSounds;

/**
 * Card leash_knot_break_sound, the snap path.
 * 26.4 Leashable.java:161 plays SoundEvents.LEAD_BREAK ("item.lead.break")
 * at the leash holder when the distance exceeds leashSnapDistance.
 * 1.21.1's Leashable.leashTooFarBehaviour() just drops the lead silently.
 * Guarded HEAD injection into the interface's default method; guard miss
 * leaves vanilla untouched. Exact 26.4 id, no lookalike substitution.
 */
@Mixin(Leashable.class)
public interface LeashBreakSoundMixin {
    @Inject(method = "leashTooFarBehaviour", at = @At("HEAD"))
    default void backfill$leadBreak(CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        Entity self = (Entity) (Object) this;
        Entity holder = ((Leashable) (Object) this).getLeashHolder();
        double x = holder != null ? holder.getX() : self.getX();
        double y = holder != null ? holder.getY() : self.getY();
        double z = holder != null ? holder.getZ() : self.getZ();
        self.level().playSound(null, x, y, z, GhastsSounds.get("item.lead.break"),
                SoundSource.NEUTRAL, 1.0F, 1.0F);
    }
}
