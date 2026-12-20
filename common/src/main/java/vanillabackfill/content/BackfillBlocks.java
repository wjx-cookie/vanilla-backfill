package vanillabackfill.content;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import vanillabackfill.content.block.BackfillBushBlock;
import vanillabackfill.content.block.BackfillCactusFlowerBlock;
import vanillabackfill.content.block.BackfillFireflyBushBlock;
import vanillabackfill.content.block.BackfillFlowerBedBlock;
import vanillabackfill.content.block.BackfillLeafLitterBlock;
import vanillabackfill.content.block.BackfillShortDryGrassBlock;
import vanillabackfill.content.block.BackfillTallDryGrassBlock;

/**
 * B-group content registered the normal 1.21.1 mod way: Registry.register on
 * the built-in registries, with the vanilla namespace so 26.4 commands, loot
 * tables, tags and world saves keep addressing the same ids.
 * Only ids absent from 1.21.1 appear here (141/141 verified new).
 */
public final class BackfillBlocks {

    public static final Block BUSH = register("bush", new BackfillBushBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).replaceable().noCollission().instabreak()
                    .sound(SoundType.GRASS).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block CACTUS_FLOWER = register("cactus_flower", new BackfillCactusFlowerBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).noCollission().instabreak()
                    .ignitedByLava().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    public static final Block FIREFLY_BUSH = register("firefly_bush", new BackfillFireflyBushBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).ignitedByLava()
                    .lightLevel(state -> 2).noCollission().instabreak()
                    .sound(SoundType.SWEET_BERRY_BUSH).pushReaction(PushReaction.DESTROY)));

    public static final Block LEAF_LITTER = register("leaf_litter", new BackfillLeafLitterBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).replaceable().noCollission()
                    .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    public static final Block WILDFLOWERS = register("wildflowers", new BackfillFlowerBedBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission()
                    .sound(SoundType.PINK_PETALS).pushReaction(PushReaction.DESTROY)));

    public static final Block SHORT_DRY_GRASS = register("short_dry_grass", new BackfillShortDryGrassBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).replaceable().noCollission().instabreak()
                    .sound(SoundType.GRASS).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block TALL_DRY_GRASS = register("tall_dry_grass", new BackfillTallDryGrassBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).replaceable().noCollission().instabreak()
                    .sound(SoundType.GRASS).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    // A-group plain blocks: properties read field-by-field off the 26.4
    // registration lines (Blocks.txt [17],[127],[109],[43],[117],[14],[110],[15]).
    public static final Block CINNABAR = register("cinnabar", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).instrument(NoteBlockInstrument.BASEDRUM)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops().strength(1.5F, 6.0F)));

    public static final Block SULFUR = register("sulfur", new Block(
            BlockBehaviour.Properties.of().sound(SoundType.STONE).mapColor(MapColor.COLOR_YELLOW)
                    .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops().strength(1.5F, 6.0F)));

    public static final Block RESIN_BLOCK = register("resin_block", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE)));

    public static final Block PACKED_ICE_BRICKS = register("packed_ice_bricks", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.ICE).instrument(NoteBlockInstrument.CHIME)
                    .requiresCorrectToolForDrops().friction(0.6F).strength(0.5F).sound(SoundType.GLASS)));

    public static final Block SNOW_BRICKS = register("snow_bricks", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).friction(0.6F).requiresCorrectToolForDrops()
                    .strength(0.6F).sound(SoundType.SNOW)));

    public static final Block CHISELED_RESIN_BRICKS = register("chiseled_resin_bricks", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops().strength(1.5F, 6.0F)));

    public static final Block RESIN_BRICKS = register("resin_bricks", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE).strength(1.5F, 6.0F)));

    public static final Block CHISELED_SOULSHALE = register("chiseled_soulshale", new Block(
            BlockBehaviour.Properties.of().mapColor(MapColor.WARPED_STEM).strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)));

    private BackfillBlocks() {}

    public static void bootstrap() {}

    private static <T extends Block> T register(String path, T block) {
        T registered = Registry.register(BuiltInRegistries.BLOCK, Registration.vanilla(path), block);
        Registration.put(Registration.BLOCKS, path, registered);
        return registered;
    }
}
