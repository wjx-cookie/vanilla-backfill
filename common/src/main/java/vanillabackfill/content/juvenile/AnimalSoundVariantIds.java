package vanillabackfill.content.juvenile;

import java.util.LinkedHashSet;
import java.util.Set;

/** Card animal_sound_variants: the 26.4 sound-event ids referenced by the
 *  16 *_sound_variant data files that are NOT 1.21.1 vanilla ids and not
 *  already registered by the wolf_sound_variants card. Gated on exact
 *  26.4 audio by sound_gate.py / fetch_assets.py. */
public final class AnimalSoundVariantIds {
    private AnimalSoundVariantIds() {}

    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "entity.baby_cat.ambient",
            "entity.baby_cat.beg_for_food",
            "entity.baby_cat.death",
            "entity.baby_cat.eat",
            "entity.baby_cat.hiss",
            "entity.baby_cat.hurt",
            "entity.baby_cat.purr",
            "entity.baby_cat.purreow",
            "entity.baby_cat.stray_ambient",
            "entity.baby_chicken.ambient",
            "entity.baby_chicken.death",
            "entity.baby_chicken.hurt",
            "entity.baby_chicken.step",
            "entity.baby_pig.ambient",
            "entity.baby_pig.death",
            "entity.baby_pig.eat",
            "entity.baby_pig.hurt",
            "entity.baby_pig.step",
            "entity.cat_royal.ambient",
            "entity.cat_royal.beg_for_food",
            "entity.cat_royal.death",
            "entity.cat_royal.eat",
            "entity.cat_royal.hiss",
            "entity.cat_royal.hurt",
            "entity.cat_royal.purr",
            "entity.cat_royal.purreow",
            "entity.cat_royal.stray_ambient",
            "entity.chicken_picky.ambient",
            "entity.chicken_picky.death",
            "entity.chicken_picky.hurt",
            "entity.chicken_picky.step",
            "entity.cow_moody.ambient",
            "entity.cow_moody.death",
            "entity.cow_moody.hurt",
            "entity.cow_moody.step",
            "entity.pig_big.ambient",
            "entity.pig_big.death",
            "entity.pig_big.eat",
            "entity.pig_big.hurt",
            "entity.pig_mini.ambient",
            "entity.pig_mini.death",
            "entity.pig_mini.eat",
            "entity.pig_mini.hurt"
        ));
    }
}
