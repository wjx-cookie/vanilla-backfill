package vanillabackfill.content.frost;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

/** Card freezing: exact 26.4 MobEffects.<clinit> registration
 *  (FREEZING = register(MobEffectIds.FREEZING, new FreezingMobEffect(HARMFUL,
 *  10415854).withSoundOnAdded(SoundEvents.APPLY_EFFECT_FREEZING))) lowered to
 *  1.21.1's native MOB_EFFECT registry. The withSoundOnAdded decoration has
 *  no 1.21.1 method; the sound event itself is registered by FrostSounds. */
public final class FrostEffects {
    private static final Map<String, MobEffect> EFFECTS = new LinkedHashMap<>();
    private static boolean registered;
    private FrostEffects() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : FrostIds.mobEffectIds()) {
            EFFECTS.put(id, Registry.register(BuiltInRegistries.MOB_EFFECT,
                    vanillabackfill.content.Frost.vanilla(id), new FreezingMobEffect()));
        }
        registered = true;
    }

    public static MobEffect get(String id) {
        register();
        return EFFECTS.get(id);
    }
}
