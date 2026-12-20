package vanillabackfill.content.ghasts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Registration for the dried_ghast card. 26.4 Blocks.java:3853-3857:
 *   DRIED_GHAST = register(BlockItemIds.DRIED_GHAST, DriedGhastBlock::new,
 *     Properties.of().mapColor(COLOR_GRAY).forceSolidOn().instabreak()
 *       .sound(BlockSoundSets.DRIED_GHAST).noOcclusion().randomTicks())
 * All properties except the 26.4-only sound set are 1.21.1-native and
 * reproduced exactly; the sound set is an explicit documented approximation,
 * never an invented id. */
public final class GhastsBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private GhastsBlocks() {}

    public static synchronized void registerBlocks() {
        if (BLOCKS.containsKey("dried_ghast")) return;
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY).forceSolidOn().instabreak()
                .sound(SoundType.STONE)
                .noOcclusion().randomTicks();
        BLOCKS.put("dried_ghast", Registry.register(BuiltInRegistries.BLOCK,
                vanillabackfill.content.Ghasts.vanilla("dried_ghast"), new DriedGhast(props)));
    }

    public static synchronized void registerItems() {
        if (ITEMS.containsKey("dried_ghast")) return;
        ITEMS.put("dried_ghast", Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Ghasts.vanilla("dried_ghast"),
                new BlockItem(get("dried_ghast"), new Item.Properties())));
    }

    public static Block get(String id) {
        registerBlocks();
        return BLOCKS.get(id);
    }
}
