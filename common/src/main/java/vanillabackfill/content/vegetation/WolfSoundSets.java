package vanillabackfill.content.vegetation;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.animal.Wolf;

/**
 * Card wolf_sound_variants, behaviour half.
 *
 * 26.4 SoundEvents.registerWolfSoundVariants() builds 7 adult WolfSoundSet
 * values (WolfSoundVariants.SoundSet: classic→"wolf", puglin→"wolf_puglin",
 * sad→"wolf_sad", angry→"wolf_angry", grumpy→"wolf_grumpy", big→"wolf_big",
 * cute→"wolf_cute"), each with ambient/death/growl/hurt/pant/whine and the
 * shared WOLF_STEP; plus BABY_WOLF_SOUND_SET's 7 baby_wolf sounds.
 * 26.4 Wolf.getSoundSet() picks babySounds for a baby, adultSounds otherwise,
 * and getAmbientSound / getHurtSound / getDeathSound / playStepSound read
 * from that set (verified in 26.4 Wolf.java:171-301).
 *
 * 1.21.1 has no WOLF_SOUND_VARIANT registry or WolfSoundVariant type, so the
 * selection is carried by a UUID-stable mapping instead of a synced Holder:
 * every wolf keeps one set for its whole life, on both sides and across saves,
 * with no new EntityDataAccessor and no registry to freeze. See
 * known_diffs.md: 26.4 draws level.getRandom() once per spawn, so the same
 * seed's random stream differs. The 7 sets and their sound ids are exact.
 */
public final class WolfSoundSets {
    private WolfSoundSets() {}

    private static final String[] ADULTS = {
        "wolf", "wolf_puglin", "wolf_sad", "wolf_angry",
        "wolf_grumpy", "wolf_big", "wolf_cute"};

    private static final String[] SUFFIXES = {"ambient", "death", "growl", "hurt", "pant", "whine"};

    /** 1.21.1-native classic set; the other six come from the exact 26.4 ids
     *  registered by VegetationSounds. */
    private static final SoundEvent[] CLASSIC = {
        SoundEvents.WOLF_AMBIENT, SoundEvents.WOLF_DEATH, SoundEvents.WOLF_GROWL,
        SoundEvents.WOLF_HURT, SoundEvents.WOLF_PANT, SoundEvents.WOLF_WHINE};

    private static SoundEvent adult(int set, int slot) {
        if (set == 0) return CLASSIC[slot];
        return VegetationSounds.get("entity." + ADULTS[set] + "." + SUFFIXES[slot]);
    }

    private static SoundEvent baby(int slot) {
        return VegetationSounds.get("entity.baby_wolf." + SUFFIXES[slot]);
    }

    /** 26.4 pickRandomSoundVariant uses registry.getRandom(random) (uniform
     *  over 7 entries); UUID-derived is uniform in practice and needs no
     *  server->client sync. */
    public static int pick(Wolf wolf) {
        long bits = wolf.getUUID().getMostSignificantBits() ^ wolf.getUUID().getLeastSignificantBits();
        return (int) Math.floorMod(bits, ADULTS.length);
    }

    /** 26.4 Wolf.getAmbientSound (lines 281-291), line for line. */
    public static SoundEvent ambient(Wolf wolf) {
        int set = pick(wolf);
        boolean isBaby = wolf.isBaby();
        if (wolf.isAngry()) return isBaby ? baby(2) : adult(set, 2);
        if (wolf.getRandom().nextInt(3) == 0) {
            boolean whine = wolf.isTame() && wolf.getHealth() < 20.0F;
            return isBaby ? baby(whine ? 5 : 4) : adult(set, whine ? 5 : 4);
        }
        return isBaby ? baby(0) : adult(set, 0);
    }

    /** 26.4 Wolf.getHurtSound (294-296). The canArmorAbsorb branch stays in
     *  the vanilla method; the mixin keeps its result at RETURN. */
    public static SoundEvent hurt(Wolf wolf) {
        return wolf.isBaby() ? baby(3) : adult(pick(wolf), 3);
    }

    /** 26.4 Wolf.getDeathSound (299-301). */
    public static SoundEvent death(Wolf wolf) {
        return wolf.isBaby() ? baby(1) : adult(pick(wolf), 1);
    }

    /** 26.4 Wolf.playStepSound (234-236): baby set has its own step sound,
     *  all adult sets share WOLF_STEP. */
    public static SoundEvent step(Wolf wolf) {
        return wolf.isBaby() ? VegetationSounds.get("entity.baby_wolf.step") : SoundEvents.WOLF_STEP;
    }
}
