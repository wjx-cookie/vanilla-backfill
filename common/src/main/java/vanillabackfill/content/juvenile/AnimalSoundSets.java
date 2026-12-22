package vanillabackfill.content.juvenile;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.feline.Cat;

/** Card animal_sound_variants, behaviour half (cat / chicken / cow / pig).
 *
 *  26.4 gives each of these animals a data-driven *_sound_variant registry,
 *  picked at finalizeSpawn by pickRandomSoundVariant(registryAccess,
 *  level.getRandom()) and stored in a synced Holder; getSoundSet() picks
 *  babySounds / adultSounds (cow's variant has no age split) and
 *  getAmbientSound / getHurtSound / getDeathSound / playStepSound read the
 *  Optional slots of that set (verified against the pinned 26.4 bytecode).
 *
 *  1.21.1 has no *_SOUND_VARIANT registries, Holder network serializer or
 *  getSoundSet(). Same approach as the already-landed wolf_sound_variants
 *  card: UUID-stable uniform selection instead of a synced Holder, exact
 *  26.4 sound-id tables (AnimalSoundVariantTable), native EntityData hooks
 *  untouched. Docs/known_diffs.md records this as an explicit approximation:
 *  26.4 draws level.getRandom() once per spawn, so the same seed's random
 *  stream differs; sound sets and their ids are exact. */
public final class AnimalSoundSets {
    private AnimalSoundSets() {}

    /** 26.4 Registry.getRandom is uniform over the variant entries. */
    public static int pick(net.minecraft.world.entity.Mob mob, String kind) {
        String[] variants = AnimalSoundVariantTable.variants(kind);
        if (variants.length == 0) return 0;
        long bits = mob.getUUID().getMostSignificantBits() ^ mob.getUUID().getLeastSignificantBits();
        return (int) Math.floorMod(bits, variants.length);
    }

    public static String kind(net.minecraft.world.entity.Mob mob) {
        if (mob instanceof Cat) return "cat";
        if (mob instanceof Chicken) return "chicken";
        if (mob instanceof Cow) return "cow";
        if (mob instanceof Pig) return "pig";
        return "";
    }

    /** 26.4 getSoundSet(): baby set for a baby (cow has no baby group). */
    private static SoundEvent sound(net.minecraft.world.entity.Mob mob, String slot) {
        String kind = kind(mob);
        if (kind.isEmpty()) return null;
        String[] variants = AnimalSoundVariantTable.variants(kind);
        String variant = variants.length == 0 ? "classic" : variants[pick(mob, kind)];
        boolean baby = mob.isBaby() && !kind.equals("cow");
        String sid = AnimalSoundVariantTable.sound(kind, variant, baby, slot);
        return sid == null ? null : AnimalSoundVariantSounds.get(sid);
    }

    /** 26.4 Cat.getAmbientSound: isTame && isInLove -> purr;
     *  isTame && random.nextInt(4)==0 -> purreow; else ambient. */
    public static SoundEvent ambient(Cat cat) {
        if (cat.isTame()) {
            if (cat.isInLove()) return sound(cat, "purr");
            if (cat.getRandom().nextInt(4) == 0) return sound(cat, "purreow");
        }
        return sound(cat, "ambient");
    }

    public static SoundEvent ambient(net.minecraft.world.entity.Mob mob) {
        return sound(mob, "ambient");
    }

    public static SoundEvent hurt(net.minecraft.world.entity.Mob mob) {
        return sound(mob, "hurt");
    }

    public static SoundEvent death(net.minecraft.world.entity.Mob mob) {
        return sound(mob, "death");
    }

    public static SoundEvent step(net.minecraft.world.entity.Mob mob) {
        return sound(mob, "step");
    }
}
