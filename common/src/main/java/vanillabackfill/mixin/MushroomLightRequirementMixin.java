package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;

/** MC-311773, fixed in 26.4: "Red and brown mushrooms cannot be placed at
 *  any light level, unlike in Bedrock Edition".
 *
 *  1.21.1 MushroomBlock.canSurvive:
 *      below.is(MUSHROOM_GROW_BLOCK) ? true
 *          : level.getRawBrightness(pos, 0) < 13 && mayPlaceOn(below)
 *  26.4 MushroomBlock.canSurvive: canSupportCenter(level, pos) with NO
 *  brightness check; the light requirement now lives only in the spread path
 *  (canSpreadTo), with an OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT tag escape.
 *
 *  HEAD injection reproduces the 26.4 placement rule: no brightness check,
 *  centre support on the block below, and the 1.21.1 MUSHROOM_GROW_BLOCK
 *  short circuit kept as the native equivalent of 26.4's override tag (the
 *  1.21.1 A is borrowed, not deleted). Spread still goes through 1.21.1's
 *  own canSurvive call inside randomTick, so a mushroom will also spread in
 *  bright light; 26.4 separates spread into canSpreadTo, documented in
 *  docs/known_diffs.md as an approximation. */
@Mixin(MushroomBlock.class)
public class MushroomLightRequirementMixin {
    @Inject(method = "canSurvive(Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z",
            at = @At("HEAD"), cancellable = true)
    private void backfill$anyLightMushroomPlacement(BlockState state, LevelReader level,
                                                    BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!BackfillGuards.active()) return;
        BlockPos below = pos.below();
        if (level.getBlockState(below).is(BlockTags.MUSHROOM_GROW_BLOCK)) {
            cir.setReturnValue(true);
            return;
        }
        cir.setReturnValue(Block.canSupportCenter(level, below, Direction.UP));
    }
}
