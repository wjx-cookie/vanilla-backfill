package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;

/** MC-311773, fixed in 26.4: "Red and brown mushrooms cannot be placed at
 *  any light level, unlike in Bedrock Edition".
 *
 *  26.4 splits the two rules (verified against the pinned client.jar):
 *    MushroomBlock.canSurvive -> canSupportCenter(level, pos), NO light check
 *    MushroomBlock.canSpreadTo -> getRawBrightness(pos, 0) < 13
 *                                || below.is(OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)
 *  1.21.1 has one combined canSurvive with the light check inside; randomTick's
 *  spread path calls canSurvive too. Earlier this mixin only replaced the
 *  placement rule and left mushrooms spreading in bright light, which is NOT
 *  the 26.4 behaviour. Now both rules are carried explicitly:
 *
 *  - HEAD of canSurvive: the 26.4 placement rule (no brightness check,
 *    centre support), with 1.21.1's MUSHROOM_GROW_BLOCK as the native
 *    equivalent of 26.4's override tag (the 1.21.1 A is borrowed, not deleted).
 *  - HEAD of randomTick: cancel the spread when brightness >= 13 and the
 *    block below is not the override tag, i.e. the exact negation of 26.4's
 *    canSpreadTo. 1.21.1's randomTick only performs the spread, so gating it
 *    is equivalent to gating canSpreadTo.
 *
 *  Constant 13 and the getRawBrightness(pos, 0) call are the 26.4 values. */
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

    /** 26.4 canSpreadTo: spread only below brightness 13 or on the override tag.
     *  Negated here as the cancel condition of 1.21.1's spread carrier. */
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void backfill$mushroomSpreadLightGate(BlockState state, ServerLevel level,
                                                  BlockPos pos, RandomSource random, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        if (level.getRawBrightness(pos, 0) >= 13
                && !level.getBlockState(pos.below()).is(BlockTags.MUSHROOM_GROW_BLOCK)) {
            ci.cancel();
        }
    }
}
