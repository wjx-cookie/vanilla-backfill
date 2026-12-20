package vanillabackfill.content.vegetation;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Block registry for the vegetation group, in card order. */
public final class VegetationBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private VegetationBlocks() {}

    /** Explicit registration at the loader's registry lifecycle, never as a
     *  side effect of static field initialisation. */
    public static void register() {
        if (registered) return;
        register("bush", Bush.create());                    // card 1 (dependency base)
        register("leaf_litter", LeafLitter.create());      // card 2
        register("wildflowers", FlowerBed.create());       // card 2
        register("short_dry_grass", new DryGrass.Short(DryGrass.properties()));  // card 2
        register("tall_dry_grass", new DryGrass.Tall(DryGrass.properties()));    // card 2
        register("cactus_flower", CactusFlower.create());   // card 3
        register("firefly_bush", FireflyBush.create());     // card 3
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.Vegetation.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    private static void register(String id, Block block) {
        BLOCKS.put(id, block);
    }

    public static Block get(String path) {
        register();
        Block block = BLOCKS.get(path);
        if (block == null) throw new IllegalArgumentException("unknown vegetation block: " + path);
        return block;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
