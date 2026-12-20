package vanillabackfill.content;

import net.minecraft.core.Registry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.Direction;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import vanillabackfill.content.block.BackfillBushBlock;
import vanillabackfill.content.block.BackfillParticleLeavesBlock;
import vanillabackfill.content.block.BackfillStairBlock;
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

    // ---- 26.4 registration lines carried by 1.21.1 native block classes ----

    public static final Block CALCITE_PILLAR = register("calcite_pillar", new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)));

    public static final Block CALCITE_SLAB = register("calcite_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(Blocks.CALCITE)));

    public static final Block CALCITE_STAIRS = register("calcite_stairs", new BackfillStairBlock(Blocks.CALCITE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)));

    public static final Block CALCITE_WALL = register("calcite_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(Blocks.CALCITE).forceSolidOn()));

    public static final Block CHISELED_CINNABAR = register("chiseled_cinnabar", new Block(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR)));

    public static final Block CHISELED_PACKED_ICE = register("chiseled_packed_ice", new Block(BlockBehaviour.Properties.ofFullCopy(PACKED_ICE_BRICKS)));

    public static final Block CHISELED_SULFUR = register("chiseled_sulfur", new Block(BlockBehaviour.Properties.ofLegacyCopy(SULFUR)));

    public static final Block CINNABAR_BRICKS = register("cinnabar_bricks", new Block(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR)));

    public static final Block CINNABAR_BRICK_SLAB = register("cinnabar_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR_BRICKS)));

    public static final Block CINNABAR_BRICK_STAIRS = register("cinnabar_brick_stairs", new BackfillStairBlock(CINNABAR_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(CINNABAR_BRICKS)));

    public static final Block CINNABAR_BRICK_WALL = register("cinnabar_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR_BRICKS).forceSolidOn()));

    public static final Block CINNABAR_SLAB = register("cinnabar_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR)));

    public static final Block CINNABAR_STAIRS = register("cinnabar_stairs", new BackfillStairBlock(CINNABAR.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(CINNABAR)));

    public static final Block CINNABAR_WALL = register("cinnabar_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR).forceSolidOn()));

    public static final Block PACKED_ICE_BRICK_SLAB = register("packed_ice_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(PACKED_ICE_BRICKS)));

    public static final Block PACKED_ICE_BRICK_STAIRS = register("packed_ice_brick_stairs", new BackfillStairBlock(PACKED_ICE_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(PACKED_ICE_BRICKS)));

    public static final Block PACKED_ICE_BRICK_WALL = register("packed_ice_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(PACKED_ICE_BRICKS).forceSolidOn()));

    public static final Block PALE_OAK_LOG = register("pale_oak_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MapColor.QUARTZ : MapColor.STONE).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block PALE_OAK_PLANKS = register("pale_oak_planks", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block PALE_OAK_SLAB = register("pale_oak_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(PALE_OAK_PLANKS)));

    public static final Block PALE_OAK_STAIRS = register("pale_oak_stairs", new BackfillStairBlock(PALE_OAK_PLANKS.defaultBlockState(), BlockBehaviour.Properties.ofLegacyCopy(PALE_OAK_PLANKS)));

    public static final Block PALE_OAK_WOOD = register("pale_oak_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block POLISHED_CALCITE = register("polished_calcite", new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE)));

    public static final Block POLISHED_CALCITE_BRICKS = register("polished_calcite_bricks", new Block(BlockBehaviour.Properties.ofFullCopy(POLISHED_CALCITE)));

    public static final Block POLISHED_CALCITE_BRICK_SLAB = register("polished_calcite_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CALCITE_BRICKS)));

    public static final Block POLISHED_CALCITE_BRICK_STAIRS = register("polished_calcite_brick_stairs", new BackfillStairBlock(POLISHED_CALCITE_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_CALCITE_BRICKS)));

    public static final Block POLISHED_CALCITE_BRICK_WALL = register("polished_calcite_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CALCITE_BRICKS).forceSolidOn()));

    public static final Block POLISHED_CALCITE_SLAB = register("polished_calcite_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CALCITE)));

    public static final Block POLISHED_CALCITE_STAIRS = register("polished_calcite_stairs", new BackfillStairBlock(POLISHED_CALCITE.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_CALCITE)));

    public static final Block POLISHED_CALCITE_WALL = register("polished_calcite_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CALCITE).forceSolidOn()));

    public static final Block POLISHED_CINNABAR = register("polished_cinnabar", new Block(BlockBehaviour.Properties.ofLegacyCopy(CINNABAR)));

    public static final Block POLISHED_CINNABAR_SLAB = register("polished_cinnabar_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CINNABAR)));

    public static final Block POLISHED_CINNABAR_STAIRS = register("polished_cinnabar_stairs", new BackfillStairBlock(POLISHED_CINNABAR.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_CINNABAR)));

    public static final Block POLISHED_CINNABAR_WALL = register("polished_cinnabar_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_CINNABAR).forceSolidOn()));

    public static final Block POLISHED_SULFUR = register("polished_sulfur", new Block(BlockBehaviour.Properties.ofLegacyCopy(SULFUR)));

    public static final Block POLISHED_SULFUR_SLAB = register("polished_sulfur_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_SULFUR)));

    public static final Block POLISHED_SULFUR_STAIRS = register("polished_sulfur_stairs", new BackfillStairBlock(POLISHED_SULFUR.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(POLISHED_SULFUR)));

    public static final Block POLISHED_SULFUR_WALL = register("polished_sulfur_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(POLISHED_SULFUR).forceSolidOn()));

    public static final Block POPLAR_LOG = register("poplar_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MapColor.COLOR_LIGHT_GRAY : MapColor.PODZOL).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block POPLAR_PLANKS = register("poplar_planks", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block POPLAR_SLAB = register("poplar_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(POPLAR_PLANKS)));

    public static final Block POPLAR_STAIRS = register("poplar_stairs", new BackfillStairBlock(POPLAR_PLANKS.defaultBlockState(), BlockBehaviour.Properties.ofLegacyCopy(POPLAR_PLANKS)));

    public static final Block POPLAR_WOOD = register("poplar_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block RESIN_BRICK_SLAB = register("resin_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(RESIN_BRICKS)));

    public static final Block RESIN_BRICK_STAIRS = register("resin_brick_stairs", new BackfillStairBlock(RESIN_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofLegacyCopy(RESIN_BRICKS)));

    public static final Block RESIN_BRICK_WALL = register("resin_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(RESIN_BRICKS).forceSolidOn()));

    public static final Block SNOW_BRICK_SLAB = register("snow_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(SNOW_BRICKS)));

    public static final Block SNOW_BRICK_STAIRS = register("snow_brick_stairs", new BackfillStairBlock(SNOW_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(SNOW_BRICKS)));

    public static final Block SNOW_BRICK_WALL = register("snow_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(SNOW_BRICKS).forceSolidOn()));

    public static final Block STRIPPED_PALE_OAK_LOG = register("stripped_pale_oak_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MapColor.QUARTZ : MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block STRIPPED_PALE_OAK_WOOD = register("stripped_pale_oak_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block STRIPPED_POPLAR_LOG = register("stripped_poplar_log", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? MapColor.COLOR_LIGHT_GRAY : MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block STRIPPED_POPLAR_WOOD = register("stripped_poplar_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));

    public static final Block SULFUR_BRICKS = register("sulfur_bricks", new Block(BlockBehaviour.Properties.ofLegacyCopy(SULFUR)));

    public static final Block SULFUR_BRICK_SLAB = register("sulfur_brick_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(SULFUR_BRICKS)));

    public static final Block SULFUR_BRICK_STAIRS = register("sulfur_brick_stairs", new BackfillStairBlock(SULFUR_BRICKS.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(SULFUR_BRICKS)));

    public static final Block SULFUR_BRICK_WALL = register("sulfur_brick_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(SULFUR_BRICKS).forceSolidOn()));

    public static final Block SULFUR_SLAB = register("sulfur_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(SULFUR)));

    public static final Block SULFUR_STAIRS = register("sulfur_stairs", new BackfillStairBlock(SULFUR.defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(SULFUR)));

    public static final Block SULFUR_WALL = register("sulfur_wall", new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(SULFUR).forceSolidOn()));

    // ---- 26.4 registration lines carried by 1.21.1 native special blocks ----

    public static final Block COPPER_TORCH = register("copper_torch", new BackfillNativeBlocks.Torch(BackfillParticleTypes.COPPER_FIRE_FLAME, BlockBehaviour.Properties.of().noCollission().instabreak().lightLevel(state -> 14).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY)));

    public static final Block COPPER_WALL_TORCH = register("copper_wall_torch", new BackfillNativeBlocks.WallTorch(BackfillParticleTypes.COPPER_FIRE_FLAME, BlockBehaviour.Properties.ofFullCopy(COPPER_TORCH).noLootTable()));

    public static final Block GOLDEN_DANDELION = register("golden_dandelion", new FlowerBlock(MobEffects.SATURATION, 0.35F, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    public static final Block IRON_CHAIN = register("iron_chain", new ChainBlock(BlockBehaviour.Properties.of().forceSolidOn().requiresCorrectToolForDrops().strength(5.0F, 6.0F).sound(SoundType.CHAIN).noOcclusion()));

    public static final Block PALE_OAK_BUTTON = register("pale_oak_button", new BackfillNativeBlocks.Button(BackfillWoodTypes.PALE_OAK_SET, 30, BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY)));

    public static final Block PALE_OAK_DOOR = register("pale_oak_door", new BackfillNativeBlocks.Door(BackfillWoodTypes.PALE_OAK_SET, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block PALE_OAK_FENCE = register("pale_oak_fence", new FenceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava().sound(SoundType.WOOD)));

    public static final Block PALE_OAK_FENCE_GATE = register("pale_oak_fence_gate", new FenceGateBlock(BackfillWoodTypes.PALE_OAK, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava()));

    public static final Block PALE_OAK_HANGING_SIGN = register("pale_oak_hanging_sign", new CeilingHangingSignBlock(BackfillWoodTypes.PALE_OAK, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava()));

    public static final Block PALE_OAK_PRESSURE_PLATE = register("pale_oak_pressure_plate", new BackfillNativeBlocks.PressurePlate(BackfillWoodTypes.PALE_OAK_SET, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(0.5F).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block PALE_OAK_SIGN = register("pale_oak_sign", new StandingSignBlock(BackfillWoodTypes.PALE_OAK, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava()));

    public static final Block PALE_OAK_TRAPDOOR = register("pale_oak_trapdoor", new BackfillNativeBlocks.TrapDoor(BackfillWoodTypes.PALE_OAK_SET, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false).ignitedByLava()));

    public static final Block PALE_OAK_WALL_HANGING_SIGN = register("pale_oak_wall_hanging_sign", new WallHangingSignBlock(BackfillWoodTypes.PALE_OAK, BlockBehaviour.Properties.ofFullCopy(PALE_OAK_HANGING_SIGN).noLootTable()));

    public static final Block PALE_OAK_WALL_SIGN = register("pale_oak_wall_sign", new WallSignBlock(BackfillWoodTypes.PALE_OAK, BlockBehaviour.Properties.ofFullCopy(PALE_OAK_SIGN).noLootTable()));

    public static final Block POPLAR_BUTTON = register("poplar_button", new BackfillNativeBlocks.Button(BackfillWoodTypes.POPLAR_SET, 30, BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY)));

    public static final Block POPLAR_DOOR = register("poplar_door", new BackfillNativeBlocks.Door(BackfillWoodTypes.POPLAR_SET, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block POPLAR_FENCE = register("poplar_fence", new FenceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava().sound(SoundType.WOOD)));

    public static final Block POPLAR_FENCE_GATE = register("poplar_fence_gate", new FenceGateBlock(BackfillWoodTypes.POPLAR, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).forceSolidOn().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava()));

    public static final Block POPLAR_HANGING_SIGN = register("poplar_hanging_sign", new CeilingHangingSignBlock(BackfillWoodTypes.POPLAR, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava()));

    public static final Block POPLAR_PRESSURE_PLATE = register("poplar_pressure_plate", new BackfillNativeBlocks.PressurePlate(BackfillWoodTypes.POPLAR_SET, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(0.5F).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block POPLAR_SIGN = register("poplar_sign", new StandingSignBlock(BackfillWoodTypes.POPLAR, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava()));

    public static final Block POPLAR_TRAPDOOR = register("poplar_trapdoor", new BackfillNativeBlocks.TrapDoor(BackfillWoodTypes.POPLAR_SET, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false).ignitedByLava()));

    public static final Block POPLAR_WALL_HANGING_SIGN = register("poplar_wall_hanging_sign", new WallHangingSignBlock(BackfillWoodTypes.POPLAR, BlockBehaviour.Properties.ofFullCopy(POPLAR_HANGING_SIGN).noLootTable()));

    public static final Block POPLAR_WALL_SIGN = register("poplar_wall_sign", new WallSignBlock(BackfillWoodTypes.POPLAR, BlockBehaviour.Properties.ofFullCopy(POPLAR_SIGN).noLootTable()));

    public static final Block POTTED_CLOSED_EYEBLOSSOM = register("potted_closed_eyeblossom", new FlowerPotBlock(CLOSED_EYEBLOSSOM, BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY).randomTicks()));

    public static final Block POTTED_GOLDEN_DANDELION = register("potted_golden_dandelion", new FlowerPotBlock(GOLDEN_DANDELION, BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final Block POTTED_OPEN_EYEBLOSSOM = register("potted_open_eyeblossom", new FlowerPotBlock(OPEN_EYEBLOSSOM, BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY).randomTicks()));

    public static final Block POTTED_PALE_OAK_SAPLING = register("potted_pale_oak_sapling", new FlowerPotBlock(PALE_OAK_SAPLING, BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final Block POTTED_POPLAR_SAPLING = register("potted_poplar_sapling", new FlowerPotBlock(POPLAR_SAPLING, BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.DESTROY)));

    public static final Block RED_SHRUB = register("red_shrub", new BackfillBushBlock(BlockBehaviour.Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).replaceable().noCollission().instabreak().sound(SoundType.GRASS).ignitedByLava().pushReaction(PushReaction.DESTROY)));

    public static final Block RESIN_CLUMP = register("resin_clump", new MultifaceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).replaceable().noCollission().sound(SoundType.STONE).ignitedByLava().pushReaction(PushReaction.DESTROY)));



    // ---- 26.4 particle leaves carried by 1.21.1 LeavesBlock ----

    public static final Block ORANGE_POPLAR_LEAVES = register("orange_poplar_leaves", new BackfillParticleLeavesBlock(0.01F, BackfillParticleTypes.ORANGE_POPLAR_LEAVES, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT).isSuffocating((state, level, pos) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false).mapColor(MapColor.COLOR_ORANGE)));

    public static final Block RED_POPLAR_LEAVES = register("red_poplar_leaves", new BackfillParticleLeavesBlock(0.01F, BackfillParticleTypes.RED_POPLAR_LEAVES, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT).isSuffocating((state, level, pos) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false).mapColor(MapColor.COLOR_RED)));

    public static final Block YELLOW_POPLAR_LEAVES = register("yellow_poplar_leaves", new BackfillParticleLeavesBlock(0.01F, BackfillParticleTypes.YELLOW_POPLAR_LEAVES, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT).isSuffocating((state, level, pos) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false).mapColor(MapColor.COLOR_YELLOW)));

    public static final Block PALE_OAK_LEAVES = register("pale_oak_leaves", new BackfillParticleLeavesBlock(0.02F, BackfillParticleTypes.PALE_OAK_LEAVES, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion().isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT).isSuffocating((state, level, pos) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false)));

    private BackfillBlocks() {}

    public static void bootstrap() {}

    private static <T extends Block> T register(String path, T block) {
        T registered = Registry.register(BuiltInRegistries.BLOCK, Registration.vanilla(path), block);
        Registration.put(Registration.BLOCKS, path, registered);
        return registered;
    }
}
