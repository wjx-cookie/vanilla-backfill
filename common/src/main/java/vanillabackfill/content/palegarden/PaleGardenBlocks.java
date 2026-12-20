package vanillabackfill.content.palegarden;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Block registry for the pale garden group, in card order. */
public final class PaleGardenBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private PaleGardenBlocks() {}

    /** Explicit registration at the loader's registry lifecycle, never as a
     *  side effect of static field initialisation. */
    public static void register() {
        if (registered) return;
        PaleOakSet.create(BLOCKS);          // card 1 (dependency base)
        PaleMossBlocks.create(BLOCKS);      // card 2
        ResinBlocks.create(BLOCKS);         // card 3
        Eyeblossom.create(BLOCKS);          // card 4
        // card 5 (creaking_heart) lands next, in card order; its state
        // properties are already defined in CreakingHeart.java.
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.PaleGarden.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    public static Block get(String path) {
        register();
        Block block = BLOCKS.get(path);
        if (block == null) throw new IllegalArgumentException("unknown pale garden block: " + path);
        return block;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
