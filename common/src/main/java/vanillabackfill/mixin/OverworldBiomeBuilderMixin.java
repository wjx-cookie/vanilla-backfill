package vanillabackfill.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Card pale_garden, biome placement. Verified against 26.4
 * OverworldBiomeBuilder.java (PLATEAU_BIOMES table, line 98) and 1.21.1's
 * same table (line 90): the ONLY changed cell is [2][4], where 26.4 has
 * Biomes.PALE_GARDEN and 1.21.1 has Biomes.DARK_FOREST. Every other climate
 * cell and addBiomes() logic is identical between the two versions, so one
 * constructor-tail assignment reproduces the 26.4 parameter point exactly.
 * The biome content itself comes from the injected data/minecraft/worldgen/
 * biome/pale_garden.json. See docs/known_diffs.md.
 */
@Mixin(OverworldBiomeBuilder.class)
public class OverworldBiomeBuilderMixin {
    @Shadow
    private ResourceKey<Biome>[][] PLATEAU_BIOMES;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void backfill$usePaleGarden(CallbackInfo ci) {
        this.PLATEAU_BIOMES[2][4] = ResourceKey.create(
                Registries.BIOME, ResourceLocation.withDefaultNamespace("pale_garden"));
    }
}
