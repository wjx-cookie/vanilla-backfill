package vanillabackfill.mixin;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.middle.MiddleLayerPackResources;

/** The "insert a step before all packs load" point, on 1.21.1's native
 *  PackRepository.openAllSelected() -> List<PackResources>. Every selected
 *  pack (including a player-installed 26.4 pack) is wrapped in the middle
 *  layer before MultiPackResourceManager builds the stack; our own additive
 *  backfill namespace then acts on top via normal stack order.
 *  No vanilla class or method is replaced. */
@Mixin(PackRepository.class)
public class PackRepositoryMixin {
    @Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
    private void backfill$middleLayer(CallbackInfoReturnable<List<PackResources>> ci) {
        List<PackResources> original = ci.getReturnValue();
        List<PackResources> wrapped = new ArrayList<>(original.size());
        for (PackResources p : original) {
            wrapped.add(new MiddleLayerPackResources(p));
        }
        ci.setReturnValue(wrapped);
    }
}
