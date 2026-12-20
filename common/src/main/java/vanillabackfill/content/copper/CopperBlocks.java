package vanillabackfill.content.copper;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Card weathering_copper_blocks: the 26.4 copper block sets landed on
 *  1.21.1 natives. 26.4 Blocks.java:2387-2405 / 4383-4395 registers
 *  COPPER_BARS / COPPER_CHAIN / COPPER_LANTERN as
 *  WeatheringCopperCollection<Block> using prefixWithState: 4 weathering
 *  (WeatheringCopper*Block) + 4 waxed (the plain 1.21.1 block classes).
 *  26.4's BlockSoundSets.COPPER / CHAIN / LANTERN have no 1.21.1
 *  counterpart; the nearest 1.21.1 SoundType is used and documented. */
public final class CopperBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private CopperBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        for (String set : CopperWeathering.SETS) {
            if (set.equals("copper_chest") || set.equals("copper_golem_statue")) continue;  // built below
            for (int i = 0; i < 4; i++) {
                String id = CopperWeathering.W_PREFIX[i] + set;
                BLOCKS.put(id, weathering(set, CopperWeathering.age(i)));
            }
            for (int i = 0; i < 4; i++) {
                String id = CopperWeathering.X_PREFIX[i] + set;
                BLOCKS.put(id, waxed(set));
            }
        }
        CopperChestBlocks.create(BLOCKS);
        CopperGolemStatueBlocks.create(BLOCKS);
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.CopperAge.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    private static BlockBehaviour.Properties properties(String set) {
        if (set.equals("copper_bars")) {
            return BlockBehaviour.Properties.of().requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F).sound(SoundType.COPPER).noOcclusion();
        }
        if (set.equals("copper_chain")) {
            return BlockBehaviour.Properties.of().forceSolidOn().requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F).sound(SoundType.CHAIN).noOcclusion();
        }
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn()
                .strength(3.5F).sound(SoundType.LANTERN).lightLevel(state -> 15)
                .noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static Block weathering(String set, net.minecraft.world.level.block.WeatheringCopper.WeatherState age) {
        BlockBehaviour.Properties p = properties(set);
        if (set.equals("copper_bars")) return new CopperWeathering.Bars(age, p);
        if (set.equals("copper_chain")) return new CopperWeathering.Chain(age, p);
        return new CopperWeathering.Lantern(age, p);
    }

    private static Block waxed(String set) {
        BlockBehaviour.Properties p = properties(set);
        if (set.equals("copper_bars")) return new CopperWeathering.WaxedBars(p);
        if (set.equals("copper_chain")) return new ChainBlock(p);
        return new LanternBlock(p);
    }

    /** BlockItems for the 24 landed blocks, registered in the ITEM window. */
    public static synchronized void registerItems() {
        register();
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            if (BuiltInRegistries.ITEM.containsKey(
                    vanillabackfill.content.CopperAge.vanilla(e.getKey()))) continue;
            Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.CopperAge.vanilla(e.getKey()),
                    new BlockItem(e.getValue(), new Item.Properties()));
        }
    }

    public static Block getOrNull(String id) {
        return id == null ? null : BLOCKS.get(id);
    }

    public static Block get(String id) {
        register();
        Block b = BLOCKS.get(id);
        if (b == null) throw new IllegalArgumentException("unknown copper block: " + id);
        return b;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
    public static java.util.Set<String> ids() { return BLOCKS.keySet(); }
}
