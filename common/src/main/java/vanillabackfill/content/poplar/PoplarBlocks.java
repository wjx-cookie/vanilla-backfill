package vanillabackfill.content.poplar;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import vanillabackfill.content.palegarden.NativeBlocks;

/** Card poplar_set, building subset: 12 blocks on 1.21.1 natives.
 *
 *  Properties are read field-by-field from the pinned 26.4 Blocks.java:
 *  206 (planks), 485/538 (log/stripped log via logProperties), 606 (wood),
 *  674 (stripped wood), 3001/3223 (registerLegacyStair/registerSlab),
 *  3443 (fence), 3343 (fence gate), 2818 (buttonProperties),
 *  1932 (pressure plate), 2294 (trapdoor).
 *
 *  1.21.1 spellings (noCollission, DESTROY for POPPED, SoundType.WOOD for
 *  BlockSoundSets.WOOD) are the native equivalents; the self-built
 *  PoplarWood set/wood types stand in for BlockSetType.DEFAULT_WOOD and
 *  WoodType.POPLAR. All of these are recorded in docs/known_diffs.md. */
public final class PoplarBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private PoplarBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        create(BLOCKS);
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.ContentSets.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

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

    private static BlockBehaviour.Properties log(MapColor top, MapColor side) {
        return BlockBehaviour.Properties.of()
                .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? top : side)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F)
                .sound(SoundType.WOOD).ignitedByLava();
    }

    /** 26.4 leavesProperties(BlockSoundSets.POPLAR_LEAVES).mapColor(color),
     *  carried by 1.21.1 natives (same shape as PaleOakSet's leaves). */
    private static BlockBehaviour.Properties leaves(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.2F)
                .randomTicks().sound(SoundType.GRASS).noOcclusion()
                .isValidSpawn((state, level, pos, type) ->
                        type == net.minecraft.world.entity.EntityType.OCELOT
                                || type == net.minecraft.world.entity.EntityType.PARROT)
                .isSuffocating((state, level, pos) -> false).ignitedByLava()
                .pushReaction(PushReaction.DESTROY)
                .isRedstoneConductor((state, level, pos) -> false);
    }

    private static void create(Map<String, Block> out) {
        Block planks = new Block(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GRAY)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F)
                .sound(SoundType.WOOD).ignitedByLava());
        out.put("poplar_planks", planks);
        // card red_shrub: 26.4 Blocks.java:924, native BushBlock carrier
        out.put("red_shrub", RedShrub.create());
        // card poplar_trees: 26.4 Blocks.java:333-342 uses
        // SaplingBlock(TreeGrower.POPLAR, ...); :2754 FlowerPotBlock of it.
        // 26.4 TreeGrower.POPLAR is a WeightedList of RED/ORANGE/YELLOW_POPLAR
        // (each weight 1) plus RED_POPLAR for bonemeal. 1.21.1's
        // TreeGrower(String, Optional<ResourceKey<ConfiguredFeature>>, ...)
        // has no WeightedList carrier, so the native single-regular-variant
        // shape carries RED_POPLAR and the other two are injected as
        // configured/placed features for worldgen to read (known_diffs.md).
        Block sapling = new vanillabackfill.content.palegarden.NativeBlocks.Sapling(
                new TreeGrower("poplar", Optional.empty(), Optional.of(
                        ResourceKey.create(Registries.CONFIGURED_FEATURE,
                                vanillabackfill.content.ContentSets.vanilla("red_poplar"))),
                        Optional.empty()),
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).noCollission()
                        .randomTicks().instabreak().sound(SoundType.GRASS)
                        .pushReaction(PushReaction.DESTROY));
        out.put("poplar_sapling", sapling);
        out.put("potted_poplar_sapling", new FlowerPotBlock(sapling,
                BlockBehaviour.Properties.of().instabreak().noOcclusion()
                        .pushReaction(PushReaction.DESTROY)));
        // card poplar_leaf_particles: 26.4 Blocks.java:735-764, three
        // UntintedParticleLeavesBlock(0.01F, particle, ambientSoundPlayer).
        // 1.21.1 has no BlockSoundSets.POPLAR_LEAVES / ambient sound player:
        // SoundType.GRASS + no ambient sound, documented in known_diffs.md.
        out.put("red_poplar_leaves", new PoplarLeavesBlock(0.01F,
                PoplarParticles.get("red_poplar_leaves"), leaves(MapColor.COLOR_RED)));
        out.put("orange_poplar_leaves", new PoplarLeavesBlock(0.01F,
                PoplarParticles.get("orange_poplar_leaves"), leaves(MapColor.COLOR_ORANGE)));
        out.put("yellow_poplar_leaves", new PoplarLeavesBlock(0.01F,
                PoplarParticles.get("yellow_poplar_leaves"), leaves(MapColor.COLOR_YELLOW)));
        out.put("poplar_log", new RotatedPillarBlock(
                log(MapColor.COLOR_LIGHT_GRAY, MapColor.PODZOL)));
        out.put("stripped_poplar_log", new RotatedPillarBlock(
                log(MapColor.COLOR_LIGHT_GRAY, MapColor.COLOR_LIGHT_GRAY)));
        out.put("poplar_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.PODZOL).instrument(NoteBlockInstrument.BASS)
                .strength(2.0F).sound(SoundType.WOOD).ignitedByLava()));
        out.put("stripped_poplar_wood", new RotatedPillarBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GRAY).instrument(NoteBlockInstrument.BASS)
                .strength(2.0F).sound(SoundType.WOOD).ignitedByLava()
                .pushReaction(PushReaction.DESTROY)));

        out.put("poplar_stairs", new NativeBlocks.Stairs(planks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(planks)));
        out.put("poplar_slab", new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(planks)));
        out.put("poplar_fence", new FenceBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GRAY)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F)
                .ignitedByLava().sound(SoundType.WOOD)));
        out.put("poplar_fence_gate", new FenceGateBlock(PoplarWood.POPLAR,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY)
                        .forceSolidOn().instrument(NoteBlockInstrument.BASS)
                        .sound(SoundType.WOOD)));
        out.put("poplar_button", new NativeBlocks.Button(PoplarWood.POPLAR_SET, 30,
                BlockBehaviour.Properties.of().noCollission().strength(0.5F)
                        .pushReaction(PushReaction.DESTROY)));
        out.put("poplar_pressure_plate", new NativeBlocks.PressurePlate(PoplarWood.POPLAR_SET,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY)
                        .forceSolidOn().instrument(NoteBlockInstrument.BASS)
                        .noCollission().ignitedByLava()));
        out.put("poplar_trapdoor", new NativeBlocks.TrapDoor(PoplarWood.POPLAR_SET,
                BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY)
                        .instrument(NoteBlockInstrument.BASS).strength(3.0F)
                        .noOcclusion().isValidSpawn((state, level, pos, type) -> false)
                        .ignitedByLava()));
    }

    public static Block get(String id) {
        register();
        Block b = BLOCKS.get(id);
        if (b == null) throw new IllegalArgumentException("unknown poplar block: " + id);
        return b;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
