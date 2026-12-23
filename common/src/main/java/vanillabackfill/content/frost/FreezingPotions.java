package vanillabackfill.content.frost;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;

/** Card freezing_potions: 26.4 Potions.<clinit> registers
 *  FREEZING = register(PotionIds.FREEZING, new Potion("freezing",
 *      new MobEffectInstance(MobEffects.FREEZING, <duration>))),
 *  LONG_FREEZING = register(PotionIds.LONG_FREEZING, new Potion("freezing",
 *      new MobEffectInstance(MobEffects.FREEZING, <longer duration>))).
 *  1.21.1 HAS BuiltInRegistries.POTION, Potion(String, MobEffectInstance...)
 *  and Registry.registerForHolder, so the two potions are exact native
 *  carriers. The brewing chain is attached by PotionBrewingFreezingMixin to
 *  1.21.1's public static PotionBrewing.addVanillaMixes(Builder).
 *
 *  Durations are the 26.4 bytecode sipush values (3000 / 8000 ticks); those
 *  are the only numbers that differ from the 26.4 source shape. */
public final class FreezingPotions {
    public static final int FREEZING_DURATION = 3000;
    public static final int LONG_FREEZING_DURATION = 8000;
    private static boolean registered;
    private static Holder<Potion> freezing;
    private static Holder<Potion> longFreezing;
    private FreezingPotions() {}

    public static synchronized void register() {
        if (registered) return;
        FrostEffects.register();
        Holder<net.minecraft.world.effect.MobEffect> effect =
                BuiltInRegistries.MOB_EFFECT.wrapAsHolder(FrostEffects.get("freezing"));
        freezing = Registry.registerForHolder(BuiltInRegistries.POTION,
                vanillabackfill.content.Frost.vanilla("freezing"),
                new Potion("freezing", new MobEffectInstance(effect, FREEZING_DURATION)));
        longFreezing = Registry.registerForHolder(BuiltInRegistries.POTION,
                vanillabackfill.content.Frost.vanilla("long_freezing"),
                new Potion("freezing", new MobEffectInstance(effect, LONG_FREEZING_DURATION)));
        registered = true;
    }

    public static Holder<Potion> freezing() { register(); return freezing; }
    public static Holder<Potion> longFreezing() { register(); return longFreezing; }
}
