package vanillabackfill.mixin;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.frost.FreezingPotions;
import vanillabackfill.content.frost.FrostItems;

/** Card freezing_potions: 26.4 ships recipe/brewing/potion_awkward_ice_ball.json
 *  (AWKWARD + ice_ball -> FREEZING) and the *_freezing_redstone.json mixes
 *  (FREEZING + redstone -> LONG_FREEZING) for each potion container.
 *  1.21.1 HAS public static PotionBrewing.addVanillaMixes(Builder) and
 *  Builder.addMix(Holder<Potion>, Item, Holder<Potion>) - the exact native
 *  carrier for every one of those 26.4 brewing recipes. Container conversions
 *  (gunpowder / dragon_breath) are already generic in 1.21.1's
 *  addContainerRecipe, so no per-potion copy is needed. */
@Mixin(PotionBrewing.class)
public class PotionBrewingFreezingMixin {
    @Inject(method = "addVanillaMixes", at = @At("TAIL"))
    private static void backfill$freezingMixes(PotionBrewing.Builder builder, CallbackInfo ci) {
        builder.addMix(Potions.AWKWARD, FrostItems.get("ice_ball"), FreezingPotions.freezing());
        builder.addMix(FreezingPotions.freezing(), Items.REDSTONE,
                FreezingPotions.longFreezing());
    }
}
