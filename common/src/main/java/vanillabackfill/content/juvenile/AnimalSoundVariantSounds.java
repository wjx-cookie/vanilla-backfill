package vanillabackfill.content.juvenile;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** 26.4-only sound events referenced by the animal sound-variant tables.
 *  Exact 26.4 ids, gated on exact 26.4 audio; the 1.21.1-native ids
 *  (classic adult sets) are read straight from BuiltInRegistries instead. */
public final class AnimalSoundVariantSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private static boolean registered;
    private AnimalSoundVariantSounds() {}

    public static synchronized void register() {
        if (registered) return;
        for (String path : AnimalSoundVariantIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Juvenile.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
        registered = true;
    }

    /** Resolve any id in AnimalSoundVariantTable.SOUND_IDS. */
    public static SoundEvent get(String path) {
        register();
        SoundEvent exact = REGISTERED.get(path);
        if (exact != null) return exact;
        return BuiltInRegistries.SOUND_EVENT.get(
                ResourceLocation.withDefaultNamespace(path));
    }
}
