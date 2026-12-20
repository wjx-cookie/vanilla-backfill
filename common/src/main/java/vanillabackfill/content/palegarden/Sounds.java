package vanillabackfill.content.palegarden;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Sound ids from the 26.4 snapshot that 1.21.1 lacks. */
public final class Sounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private Sounds() {}

    public static void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : PaleGardenIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.PaleGarden.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown pale garden sound: " + path);
        return event;
    }
}
