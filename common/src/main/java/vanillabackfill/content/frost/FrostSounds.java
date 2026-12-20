package vanillabackfill.content.frost;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound ids this batch lands; guarded by the injector's
 *  exact-audio hard gate, never substituted with a 1.21.1 lookalike. */
public final class FrostSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private FrostSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : FrostIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Frost.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown frost sound: " + path);
        return event;
    }
}
