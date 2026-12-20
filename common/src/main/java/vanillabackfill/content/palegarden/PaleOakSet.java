package vanillabackfill.content.palegarden;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Card pale_oak_set. Properties are read field-by-field from the 26.4
 * registration lines Blocks.txt [50]-[67], [105], [123]-[124].
 * 26.4 POPPED maps to 1.21.1 DESTROY; the two occlusion predicates
 * (near-plane / bounding-box intersect) have no 1.21.1 counterpart and are
 * recorded in docs/known_diffs.md rather than invented.
 */
public final class PaleOakSet {
    private PaleOakSet() {}

    private static final BlockSetType SET = PaleOakWood.PALE_OAK_SET;
    private static final WoodType WOOD = PaleOakWood.PALE_OAK;

    private static BlockBehaviour.Properties planks() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F)
                .sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties log(MapColor top, MapColor side) {
        return BlockBehaviour.Properties.of()
                .mapColor(state -> state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y ? top : side)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F)
                .sound(SoundType.WOOD).ignitedByLava();
    }

    private static BlockBehaviour.Properties potted() {
        return BlockBehaviour.Properties.of().instabreak().noOcclusion().noCollission()
                .pushReaction(PushReaction.DESTROY);
    }

    public static void create(Map<String, Block> out) {
        Block planks = new Block(planks());
        Block log = new RotatedPillarBlock(log(MapColor.QUARTZ, MapColor.STONE));
        Block wood = new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava());
        Block strippedLog = new RotatedPillarBlock(log(MapColor.QUARTZ, MapColor.QUARTZ));
        Block strippedWood = new RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F).sound(SoundType.WOOD).ignitedByLava());
        NativeBlocks.Stairs stairs = new NativeBlocks.Stairs(planks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(planks));
        Block slab = new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(planks));
        NativeBlocks.Button button = new NativeBlocks.Button(SET, 30,
                BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY));
        NativeBlocks.Door door = new NativeBlocks.Door(SET, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().ignitedByLava()
                .pushReaction(PushReaction.DESTROY));
        Block fence = new FenceBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava().sound(SoundType.WOOD));
        Block fenceGate = new FenceGateBlock(WOOD, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .forceSolidOn().instrument(NoteBlockInstrument.BASS).strength(2.0F, 3.0F).ignitedByLava());
        NativeBlocks.PressurePlate pressurePlate = new NativeBlocks.PressurePlate(SET,
                BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn()
                        .instrument(NoteBlockInstrument.BASS).noCollission().strength(0.5F)
                        .ignitedByLava().pushReaction(PushReaction.DESTROY));
        NativeBlocks.TrapDoor trapdoor = new NativeBlocks.TrapDoor(SET,
                BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).instrument(NoteBlockInstrument.BASS)
                        .strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false)
                        .ignitedByLava());
        Block sign = new StandingSignBlock(WOOD, BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ)
                .forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava());
        Block wallSign = new WallSignBlock(WOOD,
                BlockBehaviour.Properties.ofFullCopy(sign).noLootTable());
        Block hangingSign = new CeilingHangingSignBlock(WOOD,
                BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).forceSolidOn()
                        .instrument(NoteBlockInstrument.BASS).noCollission().strength(1.0F).ignitedByLava());
        Block wallHangingSign = new WallHangingSignBlock(WOOD,
                BlockBehaviour.Properties.ofFullCopy(hangingSign).noLootTable());
        // UntintedParticleLeavesBlock(0.02, pale_oak_leaves particle, no ambient sound)
        NativeBlocks.ParticleLeaves leaves = new NativeBlocks.ParticleLeaves(0.02F, Particles.get("pale_oak_leaves"),
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.2F).randomTicks()
                        .sound(SoundType.GRASS).noOcclusion()
                        .isValidSpawn((state, level, pos, type) -> type == EntityType.OCELOT || type == EntityType.PARROT)
                        .isSuffocating((state, level, pos) -> false).ignitedByLava()
                        .pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false));
        NativeBlocks.Sapling sapling = new NativeBlocks.Sapling(
                new TreeGrower("pale_oak", Optional.empty(), Optional.of(TreeFeatures.OAK), Optional.empty()),
                BlockBehaviour.Properties.of().mapColor(MapColor.METAL).noCollission().randomTicks()
                        .instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY));
        // ShelfBlock (26.4) has no 1.21.1 class; the id/attributes are landed
        // here as part of pale_oak_set, and the shelf card replaces the
        // placeholder with the real 3-slot/redstone/connection block.
        Block shelf = new vanillabackfill.content.copper.ShelfBlock(
                vanillabackfill.content.copper.ShelfBlock.properties(MapColor.QUARTZ, true));
        Block pottedSapling = new FlowerPotBlock(sapling, potted());

        out.put("pale_oak_log", log);
        out.put("pale_oak_wood", wood);
        out.put("stripped_pale_oak_log", strippedLog);
        out.put("stripped_pale_oak_wood", strippedWood);
        out.put("pale_oak_planks", planks);
        out.put("pale_oak_stairs", stairs);
        out.put("pale_oak_slab", slab);
        out.put("pale_oak_door", door);
        out.put("pale_oak_trapdoor", trapdoor);
        out.put("pale_oak_fence", fence);
        out.put("pale_oak_fence_gate", fenceGate);
        out.put("pale_oak_button", button);
        out.put("pale_oak_pressure_plate", pressurePlate);
        out.put("pale_oak_sign", sign);
        out.put("pale_oak_wall_sign", wallSign);
        out.put("pale_oak_hanging_sign", hangingSign);
        out.put("pale_oak_wall_hanging_sign", wallHangingSign);
        out.put("pale_oak_sapling", sapling);
        out.put("pale_oak_leaves", leaves);
        out.put("pale_oak_shelf", shelf);
        out.put("potted_pale_oak_sapling", pottedSapling);
    }
}
