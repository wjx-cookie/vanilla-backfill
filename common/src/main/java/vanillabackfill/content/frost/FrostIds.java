package vanillabackfill.content.frost;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id the 26.4 ice batch owns, in the vanilla namespace. The injector
 *  reads blockIds() to select 26.4 assets/data for landed cards only, and
 *  soundIds() for the exact-audio hard gate.
 *
 *  Landed: brittle_ice, ice_crystal, packed_ice_bricks, snow_bricks,
 *  calcite_set, chiseled_soulshale. The icicle card is NOT landed yet
 *  (26.4 SpeleothemBlock / EnvironmentAttributes have no 1.21.1 carrier).
 *
 *  minecraft:calcite itself already exists in 1.21.1 and is deliberately
 *  NOT re-registered or re-injected: SPEC.md keeps the 1.21.1 layer. Only
 *  the 12 new ids of the calcite set are listed here. */
public final class FrostIds {
    private FrostIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "brittle_ice", "ice_crystal",
            // card packed_ice_bricks (26.4 Blocks.java:3097-3110)
            "packed_ice_bricks", "packed_ice_brick_slab", "packed_ice_brick_stairs",
            "packed_ice_brick_wall", "chiseled_packed_ice",
            // card snow_bricks (Blocks.java:2009-2015)
            "snow_bricks", "snow_brick_slab", "snow_brick_stairs", "snow_brick_wall",
            // card chiseled_soulshale (Blocks.java:5081-5083)
            "chiseled_soulshale",
            // card calcite_set (Blocks.java:5002-5022), minus existing calcite
            "calcite_pillar", "calcite_slab", "calcite_stairs", "calcite_wall",
            "polished_calcite", "polished_calcite_slab", "polished_calcite_stairs",
            "polished_calcite_wall", "polished_calcite_bricks",
            "polished_calcite_brick_slab", "polished_calcite_brick_stairs",
            "polished_calcite_brick_wall"
        ));
    }

    /** Cards freezing / ice_ball / frostbite: effect, particle, entity and
     *  potion ids on 1.21.1's native registries. */
    public static Set<String> mobEffectIds() {
        return new LinkedHashSet<>(java.util.List.of("freezing"));
    }

    public static Set<String> particleIds() {
        return new LinkedHashSet<>(java.util.List.of("freezing"));
    }

    public static Set<String> entityIds() {
        return new LinkedHashSet<>(java.util.List.of("ice_ball", "frostbite"));
    }

    public static Set<String> potionIds() {
        return new LinkedHashSet<>(java.util.List.of("freezing", "long_freezing"));
    }

    /** Cards music_disc_flurry (26.4 Items.java:2564-2566) and
     *  music_disc_bounce (26.4 Items.java:2549-2551): both register a
     *  stack-to-1 UNCOMMON disc with jukeboxPlayable(JukeboxSongs.X). */
    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "music_disc_flurry", "music_disc_bounce",
            // card ice_ball (26.4 Items.java ICE_BALL, stacksTo(16))
            "ice_ball",
            // card frostbite (26.4 Items.java FROSTBITE_SPAWN_EGG)
            "frostbite_spawn_egg"));
    }

    /** 26.4 SoundEvents.java:1361 BRITTLE_ICE_CRACK, :1357
     *  ICE_CRYSTAL_AMBIENT, plus music_disc.flurry (jukebox_song/flurry.json
     *  sound_event). All are absent from 1.21.1 and gated on exact 26.4
     *  audio; no lookalike is substituted. block.icicle.land is NOT
     *  registered here because the icicle behaviour card has not landed. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.brittle_ice.crack", "block.ice_crystal.ambient",
            "music_disc.flurry", "music_disc.bounce",
            // card ice_ball: throw / break (26.4 SoundEvents constant pool)
            "entity.ice_ball.throw", "entity.ice_ball.break",
            // card freezing: APPLY_EFFECT_FREEZING = event.mob_effect.freezing
            "event.mob_effect.freezing",
            // card frostbite: 26.4 SoundEvents FROSTBITE_* / throw
            "entity.frostbite.throw"
        ));
    }
}
