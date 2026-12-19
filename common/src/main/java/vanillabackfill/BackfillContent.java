package vanillabackfill;

import java.util.function.BiConsumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The mod's actual content objects. Each field is a real 1.21.1 Block / Item
 * instance, held exactly like Blocks.PINK_PETALS in vanilla, and handed to a
 * loader registrar so both loaders register the same instance.
 *
 * No loader API is referenced here; the common sourceset stays vanilla-only.
 */
public final class BackfillContent {

    public static final Block LEAF_LITTER = new LeafLitterBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_BROWN)
        .replaceable()
        .noCollission()
        .sound(SoundType.PINK_PETALS)
        .pushReaction(PushReaction.DESTROY));

    public static final Block BUSH = new BackfillBushBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.PLANT)
        .replaceable()
        .noCollission()
        .instabreak()
        .sound(SoundType.GRASS)
        .ignitedByLava()
        .pushReaction(PushReaction.DESTROY));

    public static final Item LEAF_LITTER_ITEM = new BlockItem(LEAF_LITTER, new Item.Properties());
    public static final Item BUSH_ITEM = new BlockItem(BUSH, new Item.Properties());

    private BackfillContent() {}

    /** Registers every block through a loader-supplied vanilla registrar. */
    public static void registerBlocks(BiConsumer<String, Block> registrar) {
        registrar.accept("leaf_litter", LEAF_LITTER);
        registrar.accept("bush", BUSH);
    }

    /** Registers every item through a loader-supplied vanilla registrar. */
    public static void registerItems(BiConsumer<String, Item> registrar) {
        registrar.accept("leaf_litter", LEAF_LITTER_ITEM);
        registrar.accept("bush", BUSH_ITEM);
    }
}
