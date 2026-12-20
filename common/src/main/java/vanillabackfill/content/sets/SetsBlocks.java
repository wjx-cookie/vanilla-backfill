package vanillabackfill.content.sets;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import vanillabackfill.content.palegarden.NativeBlocks;

/** Cards sulfur_block_set / cinnabar_block_set / wool_stairs_slabs /
 *  concrete_stairs_slabs: 90 blocks landed on 1.21.1 natives.
 *
 *  Verified against 26.4 Blocks.java:991-1007 (WOOL + stairs/slabs),
 *  3791-3806 (CONCRETE + stairs/slabs), 4955-5001 (SULFUR/CINNABAR sets),
 *  5750-5758 (registerStair/registerSlab). Every numeric property and the
 *  ofFullCopy vs ofLegacyCopy choice is the exact 26.4 one.
 *
 *  26.4 BlockSoundSets.SULFUR / CINNABAR and the near-plane / bounding-box
 *  isViewBlocking predicates have no 1.21.1 counterpart: the nearest native
 *  SoundType is used and the predicates are left at the 1.21.1 defaults,
 *  both recorded in docs/known_diffs.md. The 1.21.1 <color>_wool and
 *  <color>_concrete blocks are borrowed, never replaced (SPEC.md). */
public final class SetsBlocks {
    private static final String[] COLORS = {
        "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private SetsBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        create(BLOCKS);
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.ContentSets.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    private static void create(Map<String, Block> out) {
        // ---- sulfur_block_set (26.4 Blocks.java:4955-4980) ----------------
        BlockBehaviour.Properties sulfurProps = BlockBehaviour.Properties.of()
                .sound(SoundType.STONE).mapColor(MapColor.COLOR_YELLOW)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(1.5F, 6.0F);
        Block sulfur = new Block(sulfurProps);
        out.put("sulfur", sulfur);
        out.put("sulfur_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(sulfur)));
        out.put("sulfur_stairs", new NativeBlocks.Stairs(sulfur.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(sulfur)));
        out.put("sulfur_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(sulfur).forceSolidOn()));

        Block polishedSulfur = new Block(BlockBehaviour.Properties.ofLegacyCopy(sulfur));
        out.put("polished_sulfur", polishedSulfur);
        out.put("polished_sulfur_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedSulfur)));
        out.put("polished_sulfur_stairs", new NativeBlocks.Stairs(polishedSulfur.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(polishedSulfur)));
        out.put("polished_sulfur_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedSulfur).forceSolidOn()));

        Block sulfurBricks = new Block(BlockBehaviour.Properties.ofLegacyCopy(sulfur));
        out.put("sulfur_bricks", sulfurBricks);
        out.put("sulfur_brick_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(sulfurBricks)));
        out.put("sulfur_brick_stairs", new NativeBlocks.Stairs(sulfurBricks.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(sulfurBricks)));
        out.put("sulfur_brick_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(sulfurBricks).forceSolidOn()));
        out.put("chiseled_sulfur", new Block(BlockBehaviour.Properties.ofLegacyCopy(sulfur)));

        // ---- cinnabar_block_set (26.4 Blocks.java:4981-5001) --------------
        BlockBehaviour.Properties cinnabarProps = BlockBehaviour.Properties.of()
                .sound(SoundType.STONE).mapColor(MapColor.COLOR_RED)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(1.5F, 6.0F);
        Block cinnabar = new Block(cinnabarProps);
        out.put("cinnabar", cinnabar);
        out.put("cinnabar_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(cinnabar)));
        out.put("cinnabar_stairs", new NativeBlocks.Stairs(cinnabar.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(cinnabar)));
        out.put("cinnabar_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(cinnabar).forceSolidOn()));

        Block polishedCinnabar = new Block(BlockBehaviour.Properties.ofLegacyCopy(cinnabar));
        out.put("polished_cinnabar", polishedCinnabar);
        out.put("polished_cinnabar_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCinnabar)));
        out.put("polished_cinnabar_stairs", new NativeBlocks.Stairs(polishedCinnabar.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(polishedCinnabar)));
        out.put("polished_cinnabar_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCinnabar).forceSolidOn()));

        Block cinnabarBricks = new Block(BlockBehaviour.Properties.ofLegacyCopy(cinnabar));
        out.put("cinnabar_bricks", cinnabarBricks);
        out.put("cinnabar_brick_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(cinnabarBricks)));
        out.put("cinnabar_brick_stairs", new NativeBlocks.Stairs(cinnabarBricks.defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(cinnabarBricks)));
        out.put("cinnabar_brick_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(cinnabarBricks).forceSolidOn()));
        out.put("chiseled_cinnabar", new Block(BlockBehaviour.Properties.ofLegacyCopy(cinnabar)));

        // ---- wool_stairs_slabs / concrete_stairs_slabs (26.4 :1002-1007,
        //      :3801-3806). Base blocks are 1.21.1 natives, borrowed. ------
        for (String color : COLORS) {
            Block wool = BuiltInRegistries.BLOCK.get(
                    vanillabackfill.content.ContentSets.vanilla(color + "_wool"));
            out.put(color + "_wool_stairs", new NativeBlocks.Stairs(wool.defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(wool)));
            out.put(color + "_wool_slab", new SlabBlock(
                    BlockBehaviour.Properties.ofLegacyCopy(wool)));

            Block concrete = BuiltInRegistries.BLOCK.get(
                    vanillabackfill.content.ContentSets.vanilla(color + "_concrete"));
            out.put(color + "_concrete_stairs", new NativeBlocks.Stairs(concrete.defaultBlockState(),
                    BlockBehaviour.Properties.ofFullCopy(concrete)));
            out.put(color + "_concrete_slab", new SlabBlock(
                    BlockBehaviour.Properties.ofLegacyCopy(concrete)));
        }
    }

    /** BlockItems for all 90 landed blocks, registered in the ITEM window. */
    public static synchronized void registerItems() {
        register();
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            if (BuiltInRegistries.ITEM.containsKey(
                    vanillabackfill.content.ContentSets.vanilla(e.getKey()))) continue;
            Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.ContentSets.vanilla(e.getKey()),
                    new BlockItem(e.getValue(), new Item.Properties()));
        }
    }

    public static Block get(String id) {
        register();
        Block b = BLOCKS.get(id);
        if (b == null) throw new IllegalArgumentException("unknown sets block: " + id);
        return b;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
