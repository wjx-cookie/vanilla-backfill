package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.copper.CopperWeathering;

/** Card weathering_copper_blocks, axe transformer.
 *  26.4 block_transformer/axe.json has three copper groups: previous
 *  weathering stage (scrape, consume=false), wax-off (consume=false) and
 *  stripping. 1.21.1 AxeItem.evaluateNewBlockState hard-codes the same
 *  branch order (strip -> WeatheringCopper.getPrevious -> WAX_OFF_BY_BLOCK)
 *  with the exact sounds AXE_SCRAPE / AXE_WAX_OFF and levelEvents 3005/3004.
 *  Guarded HEAD injection only adds the mod-owned copper chains; when no
 *  mod block matches, the vanilla method runs untouched. */
@Mixin(AxeItem.class)
public class AxeCopperTransformMixin {
    @Inject(method = "evaluateNewBlockState", at = @At("HEAD"), cancellable = true)
    private void backfill$copperTransform(Level level, BlockPos pos, Player player,
                                          BlockState state, CallbackInfoReturnable<java.util.Optional<BlockState>> cir) {
        if (!BackfillGuards.active()) return;
        // 26.4 axe.json strip rules also contain pale_oak_log/wood ->
        // stripped_pale_oak_log/wood (the other 3 new rules are poplar_*,
        // whose group has not landed). 1.21.1 AxeItem.STRIPPABLES has 21
        // vanilla entries only; strip comes first in the 26.4 branch order.
        String name = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        if (name.equals("pale_oak_log") || name.equals("pale_oak_wood")) {
            net.minecraft.world.level.block.Block stripped =
                    vanillabackfill.content.palegarden.PaleGardenBlocks.get("stripped_" + name);
            level.playSound(player, pos, SoundEvents.AXE_STRIP, SoundSource.BLOCKS, 1.0F, 1.0F);
            cir.setReturnValue(java.util.Optional.of(stripped.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS,
                            state.getValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS))));
            return;
        }
        java.util.Optional<BlockState> previous = CopperWeathering.previous(state);
        if (previous.isPresent()) {
            level.playSound(player, pos, SoundEvents.AXE_SCRAPE, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.levelEvent(player, 3005, pos, 0);
            cir.setReturnValue(previous);
            return;
        }
        java.util.Optional<BlockState> waxOff = CopperWeathering.waxOff(state);
        if (waxOff.isPresent()) {
            level.playSound(player, pos, SoundEvents.AXE_WAX_OFF, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.levelEvent(player, 3004, pos, 0);
            cir.setReturnValue(waxOff);
        }
    }
}
