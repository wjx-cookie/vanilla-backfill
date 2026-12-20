package vanillabackfill.content.ghasts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** Exact 26.4 sound ids the dried_ghast card uses. 1.21.1 lacks all six;
 *  the injected 26.4 audio channel is checked against the same list, no
 *  1.21.1 lookalike is ever used. */
public final class GhastsSounds {
    private static final Map<String, SoundEvent> REGISTERED = new LinkedHashMap<>();
    private GhastsSounds() {}

    public static synchronized void register() {
        if (!REGISTERED.isEmpty()) return;
        for (String path : GhastsIds.soundIds()) {
            ResourceLocation id = vanillabackfill.content.Ghasts.vanilla(path);
            REGISTERED.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static SoundEvent get(String path) {
        register();
        SoundEvent event = REGISTERED.get(path);
        if (event == null) throw new IllegalArgumentException("unknown ghast sound: " + path);
        return event;
    }
}
