package vanillabackfill.content.mayhem;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/** Card breath_of_the_nautilus, exact 26.4 registration.
 *
 *  26.4 MobEffects.<clinit> (pinned client.jar bytecode, offset 1100):
 *      BREATH_OF_THE_NAUTILUS = register(MobEffectIds.BREATH_OF_THE_NAUTILUS,
 *          new MobEffect(MobEffectCategory.BENEFICIAL, 65518));
 *  A plain MobEffect: no custom effect class, no tick callback, no attribute
 *  modifier. 1.21.1 has BuiltInRegistries.MOB_EFFECT, MobEffectCategory and
 *  the (category, color) constructor, so this is an exact native carrier.
 *  The icon sprite assets/minecraft/textures/mob_effect/
 *  breath_of_the_nautilus.png and the additive lang key
 *  effect.minecraft.breath_of_the_nautilus are injected verbatim. */
public final class MayhemEffects {
    private static boolean registered;
    private MayhemEffects() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : MayhemIds.mobEffectIds()) {
            Registry.register(BuiltInRegistries.MOB_EFFECT,
                    vanillabackfill.content.Mayhem.vanilla(id),
                    new MobEffect(MobEffectCategory.BENEFICIAL, 65518));
        }
        registered = true;
    }
}
