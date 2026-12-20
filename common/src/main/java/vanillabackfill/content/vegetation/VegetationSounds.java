package vanillabackfill.content.vegetation;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Sound ids from the 26.4 snapshot that 1.21.1 lacks. Exact ids only: the
 *  injected 26.4 audio channel is checked against the same list, no
 *  1.21.1 lookalike is ever used. */
public final class VegetationSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private VegetationSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : VegetationIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Vegetation.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown vegetation sound: " + path);
        return event;
    }
}
