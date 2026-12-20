package vanillabackfill.mixin;

import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.copper.CopperWeathering;

/** Card weathering_copper_blocks, honeycomb transformer.
 *  26.4 block_transformer/honeycomb.json maps every unwaxed copper block to
 *  its same-stage waxed block with property copying; 1.21.1's
 *  HoneycombItem.getWaxed reads the immutable WAXABLES BiMap instead.
 *  Guarded HEAD injection: only the mod-owned copper chains are added,
 *  guard miss is byte-for-byte vanilla. The consume-1, sound (wax_on),
 *  levelEvent 3003 and game event all stay in 1.21.1's own useOn path. */
@Mixin(HoneycombItem.class)
public class HoneycombWaxMixin {
    @Inject(method = "getWaxed", at = @At("HEAD"), cancellable = true)
    private static void backfill$copperWax(BlockState state, CallbackInfoReturnable<java.util.Optional<BlockState>> cir) {
        if (!BackfillGuards.active()) return;
        java.util.Optional<BlockState> waxed = CopperWeathering.waxed(state);
        if (waxed.isPresent()) cir.setReturnValue(waxed);
    }
}
