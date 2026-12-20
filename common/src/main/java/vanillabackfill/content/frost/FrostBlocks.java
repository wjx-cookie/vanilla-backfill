package vanillabackfill.content.frost;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import vanillabackfill.content.palegarden.NativeBlocks;

/** The 26.4 ice batch's block layer, landed on 1.21.1 natives.
 *
 *  Verified against 26.4 Blocks.java:2009-2015 (snow bricks), 3097-3110
 *  (packed ice bricks), 3709-3722 (brittle ice), 4880-4891 (ice crystal),
 *  5002-5022 (calcite set), 5081-5083 (chiseled soulshale). Every numeric
 *  property (friction, strength, light level, map color, instrument) is the
 *  exact 26.4 value.
 *
 *  26.4 BlockSoundSets.* and PushReaction.POPPED have no 1.21.1
 *  counterpart: the nearest native SoundType and PushReaction.DESTROY are
 *  used and recorded in docs/known_diffs.md. minecraft:calcite itself is
 *  borrowed from 1.21.1 (SPEC.md), never re-registered. */
public final class FrostBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private FrostBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        create(BLOCKS);
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.Frost.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    private static void create(Map<String, Block> out) {
        // ---- brittle_ice ---------------------------------------------------
        out.put("brittle_ice", new BrittleIceBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE).friction(0.98F).strength(0.5F)
                .sound(SoundType.GLASS).noOcclusion()
                .instrument(NoteBlockInstrument.CHIME)
                .isValidSpawn((state, getter, pos, type) -> type == EntityType.POLAR_BEAR)
                .isRedstoneConductor((state, getter, pos) -> false)
                .pushReaction(PushReaction.DESTROY)));

        // ---- ice_crystal ---------------------------------------------------
        out.put("ice_crystal", new IceCrystalBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE).sound(SoundType.AMETHYST_CLUSTER)
                .instrument(NoteBlockInstrument.CHIME).strength(1.5F, 1.5F)
                .lightLevel(state -> 4).pushReaction(PushReaction.DESTROY)
                .isRedstoneConductor((state, getter, pos) -> false).noOcclusion()));

        // ---- packed_ice_bricks --------------------------------------------
        BlockBehaviour.Properties packed = BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE).instrument(NoteBlockInstrument.CHIME)
                .requiresCorrectToolForDrops().friction(0.6F).strength(0.5F)
                .sound(SoundType.GLASS);
        Block packedBricks = new Block(packed);
        out.put("packed_ice_bricks", packedBricks);
        out.put("packed_ice_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(packedBricks)));
        out.put("packed_ice_brick_stairs", new NativeBlocks.Stairs(packedBricks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(packedBricks)));
        out.put("packed_ice_brick_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(packedBricks).forceSolidOn()));
        out.put("chiseled_packed_ice", new Block(BlockBehaviour.Properties.ofFullCopy(packedBricks)));

        // ---- snow_bricks ---------------------------------------------------
        Block snowBricks = new Block(BlockBehaviour.Properties.of()
                .mapColor(MapColor.SNOW).friction(0.6F)
                .requiresCorrectToolForDrops().strength(0.6F).sound(SoundType.SNOW));
        out.put("snow_bricks", snowBricks);
        out.put("snow_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(snowBricks)));
        out.put("snow_brick_stairs", new NativeBlocks.Stairs(snowBricks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(snowBricks)));
        out.put("snow_brick_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(snowBricks).forceSolidOn()));

        // ---- calcite_set (1.21.1's own calcite is borrowed, not replaced) --
        BlockBehaviour.Properties calciteProps = BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_WHITE)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .sound(SoundType.CALCITE).requiresCorrectToolForDrops().strength(0.75F);
        // The 26.4 CALCITE block's ofFullCopy chain starts at the vanilla
        // calcite properties; 1.21.1's SoundType.CALCITE is the same set.
        Block calcite = BuiltInRegistries.BLOCK.get(
                vanillabackfill.content.Frost.vanilla("calcite"));
        out.put("calcite_pillar", new RotatedPillarBlock(
                BlockBehaviour.Properties.ofFullCopy(calcite)));
        out.put("calcite_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(calcite)));
        out.put("calcite_stairs", new NativeBlocks.Stairs(calcite.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(calcite)));
        out.put("calcite_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(calcite).forceSolidOn()));

        Block polishedCalcite = new Block(calciteProps);
        out.put("polished_calcite", polishedCalcite);
        out.put("polished_calcite_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalcite)));
        out.put("polished_calcite_stairs", new NativeBlocks.Stairs(polishedCalcite.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalcite)));
        out.put("polished_calcite_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalcite).forceSolidOn()));

        Block polishedCalciteBricks = new Block(
                BlockBehaviour.Properties.ofFullCopy(polishedCalcite));
        out.put("polished_calcite_bricks", polishedCalciteBricks);
        out.put("polished_calcite_brick_slab", new SlabBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalciteBricks)));
        out.put("polished_calcite_brick_stairs", new NativeBlocks.Stairs(
                polishedCalciteBricks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalciteBricks)));
        out.put("polished_calcite_brick_wall", new WallBlock(
                BlockBehaviour.Properties.ofLegacyCopy(polishedCalciteBricks).forceSolidOn()));

        // ---- chiseled_soulshale --------------------------------------------
        out.put("chiseled_soulshale", new Block(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WARPED_STEM).strength(2.0F, 6.0F)
                .sound(SoundType.STONE)));
    }

    /** BlockItems for all 24 landed blocks, registered in the ITEM window. */
    public static synchronized void registerItems() {
        register();
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            if (BuiltInRegistries.ITEM.containsKey(
                    vanillabackfill.content.Frost.vanilla(e.getKey()))) continue;
            Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Frost.vanilla(e.getKey()),
                    new BlockItem(e.getValue(), new Item.Properties()));
        }
    }

    public static Block get(String id) {
        register();
        Block b = BLOCKS.get(id);
        if (b == null) throw new IllegalArgumentException("unknown frost block: " + id);
        return b;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
