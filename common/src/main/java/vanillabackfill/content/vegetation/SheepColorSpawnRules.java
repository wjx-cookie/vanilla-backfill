package vanillabackfill.content.vegetation;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.biome.Biome;

/**
 * 26.4 SheepColorSpawnRules.java (85 lines), line-for-line on 1.21.1 natives.
 *
 * Three configs (26.4 source values):
 *   TEMPERATE: BLACK 5 / GRAY 5 / LIGHT_GRAY 5 / BROWN 3 / common(WHITE) 82
 *   WARM:      GRAY 5 / LIGHT_GRAY 5 / WHITE 5 / BLACK 3 / common(BROWN) 82
 *   COLD:      LIGHT_GRAY 5 / GRAY 5 / WHITE 5 / BROWN 3 / common(BLACK) 82
 *   common(X) = X 499 : PINK 1 (total 500).
 *
 * 26.4 WeightedList.getRandomOrThrow uses random.nextInt(totalWeight) and a
 * flat cumulative selector; the tables below reproduce that exact draw order
 * (one nextInt(100), then one nextInt(500) only when common(X) is hit), which
 * is also 1.21.1 Sheep.getRandomSheepColor's own consumption order for the
 * temperate case. 1.21.1 has no WeightedList class; no new registry needed.
 *
 * The two biome tags are 26.4-only. The injector writes them into
 * data/minecraft/tags/worldgen/biome/ after filtering ids that 1.21.1 lacks.
 */
public final class SheepColorSpawnRules {
    private SheepColorSpawnRules() {}

    public static final TagKey<Biome> SPAWNS_WARM_VARIANT_FARM_ANIMALS =
            TagKey.create(Registries.BIOME,
                    vanillabackfill.content.Vegetation.vanilla("spawns_warm_variant_farm_animals"));
    public static final TagKey<Biome> SPAWNS_COLD_VARIANT_FARM_ANIMALS =
            TagKey.create(Registries.BIOME,
                    vanillabackfill.content.Vegetation.vanilla("spawns_cold_variant_farm_animals"));

    private static final DyeColor[] BASE = {
            DyeColor.BLACK, DyeColor.GRAY, DyeColor.LIGHT_GRAY, DyeColor.BROWN, null};
    private static final int[] BASE_WEIGHTS = {5, 5, 5, 3, 82};
    private static final int TOTAL_WEIGHT = 100;
    private static final int COMMON_WEIGHT = 500;

    private static DyeColor[] baseColors(BiomeConfig config) {
        switch (config) {
            case WARM: return new DyeColor[]{DyeColor.GRAY, DyeColor.LIGHT_GRAY, DyeColor.WHITE, DyeColor.BLACK, null};
            case COLD: return new DyeColor[]{DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.WHITE, DyeColor.BROWN, null};
            default: return BASE;
        }
    }

    private static DyeColor commonColor(BiomeConfig config) {
        switch (config) {
            case WARM: return DyeColor.BROWN;
            case COLD: return DyeColor.BLACK;
            default: return DyeColor.WHITE;
        }
    }

    private enum BiomeConfig { TEMPERATE, WARM, COLD }

    private static BiomeConfig configFor(Holder<Biome> biome) {
        if (biome.is(SPAWNS_WARM_VARIANT_FARM_ANIMALS)) return BiomeConfig.WARM;
        return biome.is(SPAWNS_COLD_VARIANT_FARM_ANIMALS) ? BiomeConfig.COLD : BiomeConfig.TEMPERATE;
    }

    public static DyeColor getSheepColor(Holder<Biome> biome, RandomSource random) {
        BiomeConfig config = configFor(biome);
        int selection = random.nextInt(TOTAL_WEIGHT);
        DyeColor[] colors = baseColors(config);
        int cumulative = 0;
        for (int i = 0; i < BASE_WEIGHTS.length; i++) {
            cumulative += BASE_WEIGHTS[i];
            if (selection < cumulative) {
                if (colors[i] != null) return colors[i];
                return random.nextInt(COMMON_WEIGHT) == 0 ? DyeColor.PINK : commonColor(config);
            }
        }
        return commonColor(config);
    }
}
