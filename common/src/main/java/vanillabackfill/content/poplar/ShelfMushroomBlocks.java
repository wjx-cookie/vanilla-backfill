package vanillabackfill.content.poplar;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Registration for card shelf_mushroom. The behaviour lives in
 *  ShelfMushroomBlock; the exact sound event in PoplarSounds. */
public final class ShelfMushroomBlocks {
    private static Block block;
    private static boolean registered;
    private ShelfMushroomBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        vanillabackfill.content.poplar.PoplarSounds.register();
        block = ShelfMushroomBlock.create();
        Registry.register(BuiltInRegistries.BLOCK,
                vanillabackfill.content.ContentSets.vanilla("shelf_mushroom"), block);
        if (!BuiltInRegistries.ITEM.containsKey(
                vanillabackfill.content.ContentSets.vanilla("shelf_mushroom"))) {
            Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.ContentSets.vanilla("shelf_mushroom"),
                    new BlockItem(block, new Item.Properties()));
        }
        registered = true;
    }

    public static Block get() {
        register();
        return block;
    }
}
