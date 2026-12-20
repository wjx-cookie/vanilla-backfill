package vanillabackfill.content.copper;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound ids this group lands; guarded by the injector's
 *  exact-audio hard gate, never substituted with a 1.21.1 lookalike. */
public final class CopperSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private CopperSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : CopperIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.CopperAge.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown copper sound: " + path);
        return event;
    }
}
