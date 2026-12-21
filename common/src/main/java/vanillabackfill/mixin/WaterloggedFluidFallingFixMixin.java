package vanillabackfill.mixin;

import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;

/** MC-311726, fixed in 26.4: "The water inside waterlogged copper grates
 *  has the falling fluid state property set to true".
 *
 *  1.21.1 WaterloggedTransparentBlock.getFluidState:
 *      Fluids.WATER.getSource(true)   <- FALLING=true, the bug
 *  26.4 WaterloggedTransparentBlock.getFluidState:
 *      Fluids.WATER.getSource()       <- falling=false
 *
 *  Exact A->B on the same native method: HEAD injection returns the source
 *  fluid with falling=false, leaving every other fluid path untouched.
 *  Also applies to every other WaterloggedTransparentBlock (copper grates
 *  are the reported case), matching 26.4's shared base class fix. */
@Mixin(WaterloggedTransparentBlock.class)
public class WaterloggedFluidFallingFixMixin {
    @Inject(method = "getFluidState", at = @At("HEAD"), cancellable = true)
    private void backfill$nonFallingWaterloggedWater(BlockState state, CallbackInfoReturnable<FluidState> cir) {
        if (BackfillGuards.active() && state.getValue(WaterloggedTransparentBlock.WATERLOGGED)) {
            cir.setReturnValue(Fluids.WATER.getSource(false));
        }
    }
}
