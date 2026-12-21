package vanillabackfill.content.poplar;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound event ids the landed poplar-group cards need. The
 *  exact-audio hard gate in sound_gate.py asserts both the key set and the
 *  ogg set: no similar sound is ever substituted. */
public final class PoplarSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private PoplarSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : PoplarIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.ContentSets.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown poplar sound: " + path);
        return event;
    }
}
