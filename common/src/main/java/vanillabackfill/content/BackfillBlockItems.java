package vanillabackfill.content;

import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Block items for every backfilled block. Kept separate from BackfillBlocks so
 * each loader can trigger block and item registration at its own registry
 * lifecycle point (Fabric: onInitialize, NeoForge: RegisterEvent per registry).
 */
public final class BackfillBlockItems {

    private BackfillBlockItems() {}

    public static void bootstrap() {
        BackfillBlocks.bootstrap();
        for (Map.Entry<String, Block> entry : Registration.BLOCKS.entrySet()) {
            String path = entry.getKey();
            if (!Registration.ITEMS.containsKey(path)) {
                Item item = Registry.register(BuiltInRegistries.ITEM, Registration.vanilla(path),
                        new BlockItem(entry.getValue(), new Item.Properties()));
                Registration.put(Registration.ITEMS, path, item);
            }
        }
    }
}
