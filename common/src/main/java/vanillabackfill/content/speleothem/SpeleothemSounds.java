package vanillabackfill.content.speleothem;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 landing sound ids the two speleothem cards need; guarded by
 *  the injector's exact-audio hard gate, never substituted. */
public final class SpeleothemSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private SpeleothemSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : SpeleothemIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Speleothems.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown speleothem sound: " + path);
        return event;
    }
}
