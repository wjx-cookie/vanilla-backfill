package vanillabackfill.content.juvenile;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;

/** Card note_block_trumpet, source-checked against the pinned 26.4 jar.
 *
 *  26.4 NoteBlockInstrument.<clinit> adds four BASE_BLOCK enum values:
 *      TRUMPET / TRUMPET_EXPOSED / TRUMPET_OXIDIZED / TRUMPET_WEATHERED
 *  (serialized trumpet / trumpet_exposed / trumpet_oxidized /
 *  trumpet_weathered), each bound to SoundEvents.NOTE_BLOCK_TRUMPET*.
 *  26.4 SoundEvents.class: block.note_block.trumpet,
 *  block.note_block.trumpet_exposed, block.note_block.trumpet_oxidized,
 *  block.note_block.trumpet_weathered.
 *
 *  26.4 Blocks.java:5085-5101 gives the COPPER_BLOCK
 *  WeatheringCopperCollection an instrument switch:
 *      UNAFFECTED -> TRUMPET, EXPOSED -> TRUMPET_EXPOSED,
 *      WEATHERED -> TRUMPET_WEATHERED, OXIDIZED -> TRUMPET_OXIDIZED.
 *  CUT_COPPER / CHISELED_COPPER (5113/5119), CUT_COPPER_STAIRS (5126)
 *  and CUT_COPPER_SLAB (5132) inherit it through
 *  Properties.ofFullCopy(...). All other copper blocks (door, trapdoor,
 *  grate, bulb, chest, golem statue, bars, chain, lantern, lightning rod)
 *  build fresh Properties and keep the default HARP instrument.
 *  WeatheringCopperCollection also registers the waxed variant of each
 *  state, so the exact family is 5 collections x 4 states x 2 (waxed) =
 *  40 block ids; every one of them exists in 1.21.1.
 *
 *  1.21.1's NoteBlockInstrument enum has NO trumpet values, and
 *  BlockBehaviour.BlockStateBase.instrument is a final field. The carrier
 *  is therefore the native NoteBlock.triggerEvent hook (see the mixin),
 *  with these exact SoundEvents registered in the vanilla namespace. */
public final class TrumpetInstruments {
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
    private static boolean registered;

    /** Exact 26.4 SoundEvents ids; gated on exact 26.4 audio. */
    public static final String[] SOUND_IDS = {
        "block.note_block.trumpet",
        "block.note_block.trumpet_exposed",
        "block.note_block.trumpet_oxidized",
        "block.note_block.trumpet_weathered",
    };

    /** 26.4 collections whose Properties inherit the trumpet instrument. */
    private static final String[] BASES = {
        "copper_block", "cut_copper", "chiseled_copper",
        "cut_copper_stairs", "cut_copper_slab",
    };
    /** 26.4 WeatheringCopperCollection state -> id prefix / instrument. */
    private static final String[] STATES = { "", "exposed_", "weathered_", "oxidized_" };

    private TrumpetInstruments() {}

    public static synchronized void registerSounds() {
        if (registered) return;
        for (String path : SOUND_IDS) {
            ResourceLocation id = ResourceLocation.withDefaultNamespace(path);
            SOUNDS.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
        registered = true;
    }

    public static SoundEvent sound(String path) {
        registerSounds();
        SoundEvent e = SOUNDS.get(path);
        if (e == null) throw new IllegalArgumentException("unknown trumpet sound: " + path);
        return e;
    }

    /** The exact 40 26.4 block ids carrying a trumpet instrument. */
    public static Set<String> blockIds() {
        Set<String> out = new LinkedHashSet<>();
        for (String base : BASES) {
            for (String state : STATES) {
                // COPPER_BLOCK's weathering ids are copper_block /
                // exposed_copper / ..., not exposed_copper_block.
                String weathering = "copper_block".equals(base) && !state.isEmpty()
                        ? state + "copper" : state + base;
                out.add(weathering);
                out.add("waxed_" + weathering);
            }
        }
        return out;
    }

    /** 26.4 Blocks.java switch, applied to the waxed variants too (the
     *  waxed collection keeps the same weather state and the copied
     *  instrument). Returns null when the block is not in the family. */
    public static SoundEvent forBlock(Block block) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        String id = key.getPath();
        if (!blockIds().contains(id)) return null;
        String s = id.startsWith("waxed_") ? id.substring("waxed_".length()) : id;
        if (s.startsWith("exposed_")) return sound("block.note_block.trumpet_exposed");
        if (s.startsWith("weathered_")) return sound("block.note_block.trumpet_weathered");
        if (s.startsWith("oxidized_")) return sound("block.note_block.trumpet_oxidized");
        return sound("block.note_block.trumpet");
    }
}
