package vanillabackfill.content.vegetation;

import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.biome.Biome;

/**
 * Card cold_warm_mob_variants. 26.4 gives cow / pig / chicken data-driven
 * variant registries (cow_variant, pig_variant, chicken_variant) with three
 * entries each (temperate / warm / cold); the warm and cold ones carry
 * spawn_conditions with #minecraft:spawns_warm_variant_farm_animals and
 * #minecraft:spawns_cold_variant_farm_animals, priority 1, temperate is the
 * fallback (verified in the 26.4 data files).
 *
 * 1.21.1 has no such registries, so each of the three animals gets one
 * native INT EntityDataAccessor (0=temperate, 1=warm, 2=cold), defined in a
 * guarded defineSynchedData injection and set once at finalizeSpawn from the
 * spawn biome. That keeps the variant fixed for the entity's whole life and
 * synced to the client, which is the card's observable expectation.
 * See known_diffs.md for what this does NOT reproduce (registries,
 * components, NBT variant keys, model variants).
 *
 * The 18 textures below are 26.4-only assets injected by the asset layer;
 * they are written only because these three client mixins consume them.
 */
public final class TemperatureVariants {
    private TemperatureVariants() {}

    public static final int TEMPERATE = 0;
    public static final int WARM = 1;
    public static final int COLD = 2;

    public static final EntityDataAccessor<Integer> DATA_COW =
            SynchedEntityData.defineId(Cow.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_PIG =
            SynchedEntityData.defineId(Pig.class, EntityDataSerializers.INT);
    public static final EntityDataAccessor<Integer> DATA_CHICKEN =
            SynchedEntityData.defineId(Chicken.class, EntityDataSerializers.INT);

    /** 26.4 spawn_conditions: warm tag -> WARM, else cold tag -> COLD,
     *  otherwise the temperate fallback. Same tags SheepColorSpawnRules uses. */
    public static int pick(Holder<Biome> biome) {
        if (biome.is(SheepColorSpawnRules.SPAWNS_WARM_VARIANT_FARM_ANIMALS)) return WARM;
        return biome.is(SheepColorSpawnRules.SPAWNS_COLD_VARIANT_FARM_ANIMALS) ? COLD : TEMPERATE;
    }

    private static final String[] NAMES = {"temperate", "warm", "cold"};

    /** 26.4 asset_id / baby_asset_id paths, in the vanilla namespace. */
    public static ResourceLocation texture(String animal, int variant, boolean baby) {
        int v = variant < 0 || variant > 2 ? TEMPERATE : variant;
        String name = animal + "_" + NAMES[v] + (baby ? "_baby" : "");
        return ResourceLocation.withDefaultNamespace("textures/entity/" + animal + "/" + name + ".png");
    }
}
