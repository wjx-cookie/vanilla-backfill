package vanillabackfill.content.mounts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound ids this four-card batch lands on 1.21.1's native
 *  SOUND_EVENT registry (same shape as FrostSounds). */
public final class MountSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private MountSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : MountIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Mounts.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown mount sound: " + path);
        return event;
    }
}
