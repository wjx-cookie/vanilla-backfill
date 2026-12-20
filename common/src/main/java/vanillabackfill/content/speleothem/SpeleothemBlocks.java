package vanillabackfill.content.speleothem;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** The two landed speleothem blocks, with the exact 26.4 Blocks.java
 *  properties (:5242-5256 ICICLE, :5275-5290 SULFUR_SPIKE).
 *
 *  26.4 PushReaction.POPPED and BlockSoundSets.ICICLE / SULFUR_SPIKE have
 *  no 1.21.1 counterpart: PushReaction.DESTROY and the nearest native
 *  SoundType are used and recorded in docs/known_diffs.md. ICICLE's
 *  blockToGrowOn is the 1.21.1 native packed_ice; SULFUR_SPIKE's is the
 *  landed sulfur block (SetsBlocks registered it in the same window). */
public final class SpeleothemBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static boolean registered;
    private SpeleothemBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        Block icicle = new IcicleBlock(Blocks.PACKED_ICE.defaultBlockState(),
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.ICE)
                        .forceSolidOn()
                        .instrument(NoteBlockInstrument.CHIME)
                        .noOcclusion()
                        .sound(SoundType.POINTED_DRIPSTONE)
                        .randomTicks()
                        .strength(0.5F, 0.5F)
                        .dynamicShape()
                        .pushReaction(PushReaction.DESTROY)
                        .isRedstoneConductor((state, getter, pos) -> false)
                        .noOcclusion());
        BLOCKS.put("icicle", icicle);

        Block sulfur = BuiltInRegistries.BLOCK.get(
                vanillabackfill.content.Speleothems.vanilla("sulfur"));
        Block sulfurSpike = new SulfurSpikeBlock(sulfur.defaultBlockState(),
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.COLOR_YELLOW)
                        .forceSolidOn()
                        .instrument(NoteBlockInstrument.BASEDRUM)
                        .noOcclusion()
                        .sound(SoundType.POINTED_DRIPSTONE)
                        .randomTicks()
                        .strength(1.5F, 3.0F)
                        .dynamicShape()
                        .offsetType(BlockBehaviour.OffsetType.XZ)
                        .pushReaction(PushReaction.DESTROY)
                        .isRedstoneConductor((state, getter, pos) -> false)
                        .noOcclusion());
        BLOCKS.put("sulfur_spike", sulfurSpike);

        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.Speleothems.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    public static synchronized void registerItems() {
        register();
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            if (BuiltInRegistries.ITEM.containsKey(
                    vanillabackfill.content.Speleothems.vanilla(e.getKey()))) continue;
            Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Speleothems.vanilla(e.getKey()),
                    new BlockItem(e.getValue(), new Item.Properties()));
        }
    }

    public static Block get(String id) {
        register();
        Block b = BLOCKS.get(id);
        if (b == null) throw new IllegalArgumentException("unknown speleothem block: " + id);
        return b;
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
