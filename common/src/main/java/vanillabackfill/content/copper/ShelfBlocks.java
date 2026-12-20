package vanillabackfill.content.copper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;

/** Card shelf, step 4 of the copper age group.
 *
 *  26.4 Blocks.java:1254-1373 registers 13 shelves (12 here + the
 *  pale_oak_shelf placeholder already owned by pale_oak_set), all ShelfBlock
 *  with BASS instrument, SHELF sound set, strength(2.0F, 3.0F) and
 *  ignitedByLava (except crimson/warped, which have no ignitedByLava).
 *  26.4 BlockEntityTypes.java:178-194 registers the SHELF block entity type
 *  against the same 13 blocks; BlockTags.WOODEN_SHELVES gates chain joining.
 *
 *  1.21.1 has no ShelfBlock, no SIDE_CHAIN_PART property and no SHELF sound
 *  set; all three are rebuilt with native primitives and documented. */
public final class ShelfBlocks {
    /** 26.4 BlockTags.WOODEN_SHELVES / BlockItemTags.WOODEN_SHELVES. */
    public static final TagKey<Block> WOODEN_SHELVES = TagKey.create(
            Registries.BLOCK, vanillabackfill.content.CopperAge.vanilla("wooden_shelves"));

    public static BlockEntityType<ShelfBlockEntity> SHELF_ENTITY;
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private ShelfBlocks() {}

    /** 26.4 shelf color per Blocks.java, with the 1.21.1 Block whose
     *  defaultMapColor() supplies it (or the exact MapColor literal for the
     *  two stems and the 26.4-only poplar planks). */
    private static MapColor color(String id) {
        return switch (id) {
            case "acacia_shelf" -> Blocks.ACACIA_PLANKS.defaultMapColor();
            case "bamboo_shelf" -> Blocks.BAMBOO_PLANKS.defaultMapColor();
            case "birch_shelf" -> Blocks.BIRCH_PLANKS.defaultMapColor();
            case "cherry_shelf" -> Blocks.CHERRY_PLANKS.defaultMapColor();
            case "crimson_shelf" -> MapColor.CRIMSON_STEM;
            case "dark_oak_shelf" -> Blocks.DARK_OAK_LOG.defaultMapColor();
            case "jungle_shelf" -> Blocks.JUNGLE_LOG.defaultMapColor();
            case "mangrove_shelf" -> Blocks.MANGROVE_LOG.defaultMapColor();
            case "oak_shelf" -> Blocks.OAK_PLANKS.defaultMapColor();
            case "pale_oak_shelf" -> MapColor.QUARTZ;
            case "poplar_shelf" -> MapColor.COLOR_LIGHT_GRAY; // 26.4 POPLAR_PLANKS
            case "spruce_shelf" -> Blocks.SPRUCE_LOG.defaultMapColor();
            case "warped_shelf" -> MapColor.WARPED_STEM;
            default -> throw new IllegalArgumentException("unknown shelf: " + id);
        };
    }

    /** 26.4 crimson/warped shelf lines have no .ignitedByLava(). */
    private static boolean ignitedByLava(String id) {
        return !id.equals("crimson_shelf") && !id.equals("warped_shelf");
    }

    /** The 12 shelves this card registers; pale_oak_shelf is created by
     *  PaleOakSet (pale_oak_set card) and folded into all() below. */
    public static synchronized void register() {
        if (registered) return;
        for (String id : CopperIds.shelfBlockIds()) {
            if (id.equals("pale_oak_shelf")) continue;
            BLOCKS.put(id, new ShelfBlock(ShelfBlock.properties(color(id), ignitedByLava(id))));
        }
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.CopperAge.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    /** All 13 shelf blocks in 26.4 BlockEntityTypes.SHELF order. */
    public static Map<String, Block> all() {
        register();
        Map<String, Block> out = new LinkedHashMap<>();
        out.put("pale_oak_shelf", vanillabackfill.content.palegarden.PaleGardenBlocks.get("pale_oak_shelf"));
        out.putAll(BLOCKS);
        return out;
    }

    /** BLOCK_ENTITY_TYPE window; the 13 blocks must already be registered. */
    public static synchronized void registerEntityType() {
        if (SHELF_ENTITY != null) return;
        Map<String, Block> blocks = all();
        // 1.21.1's data fixer schema has no "shelf" choice type, so the
        // BlockEntityType is created with a null Type rather than logging a
        // missing-data-fixer error. 26.4 registers "shelf" normally.
        SHELF_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.CopperAge.vanilla("shelf"),
                net.minecraft.world.level.block.entity.BackfillBlockEntityBuilders.create(
                        (pos, state) -> new ShelfBlockEntity(pos, state),
                        Set.copyOf(blocks.values()), null));
    }

    /** ITEM window: BlockItems for the 12 shelves this card owns.
     *  pale_oak_shelf's BlockItem is registered by PaleGardenItems. */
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
}
