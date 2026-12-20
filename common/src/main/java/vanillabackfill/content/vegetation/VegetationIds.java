package vanillabackfill.content.vegetation;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. The injector
 *  reads blockIds() to select 26.4 assets/data for landed cards only, and
 *  soundIds() for the exact-audio hard gate. */
public final class VegetationIds {
    private VegetationIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "bush",
            "leaf_litter", "wildflowers", "short_dry_grass", "tall_dry_grass",
            "cactus_flower", "firefly_bush",
            "test_block", "test_instance_block"
        ));
    }

    /** Exact 26.4 sound event ids this group registers (SoundEvents.java).
     *  wolf_sound_variants: 26.4 SoundEvents.registerWolfSoundVariants()
     *  builds 7 adult sound sets (wolf, wolf_puglin, wolf_sad, wolf_angry,
     *  wolf_grumpy, wolf_big, wolf_cute) x 6 suffixes, plus the 7 baby_wolf
     *  sounds. Only the ids 1.21.1 does NOT already own are listed here, so
     *  Registry.register never collides with a vanilla SoundEvent. */
    public static Set<String> soundIds() {
        Set<String> out = new LinkedHashSet<>(java.util.List.of(
            "block.dry_grass.ambient",
            "block.firefly_bush.idle",
            "entity.wolf_puglin.ambient", "entity.wolf_puglin.death", "entity.wolf_puglin.growl",
            "entity.wolf_puglin.hurt", "entity.wolf_puglin.pant", "entity.wolf_puglin.whine",
            "entity.wolf_sad.ambient", "entity.wolf_sad.death", "entity.wolf_sad.growl",
            "entity.wolf_sad.hurt", "entity.wolf_sad.pant", "entity.wolf_sad.whine",
            "entity.wolf_angry.ambient", "entity.wolf_angry.death", "entity.wolf_angry.growl",
            "entity.wolf_angry.hurt", "entity.wolf_angry.pant", "entity.wolf_angry.whine",
            "entity.wolf_grumpy.ambient", "entity.wolf_grumpy.death", "entity.wolf_grumpy.growl",
            "entity.wolf_grumpy.hurt", "entity.wolf_grumpy.pant", "entity.wolf_grumpy.whine",
            "entity.wolf_big.ambient", "entity.wolf_big.death", "entity.wolf_big.growl",
            "entity.wolf_big.hurt", "entity.wolf_big.pant", "entity.wolf_big.whine",
            "entity.wolf_cute.ambient", "entity.wolf_cute.death", "entity.wolf_cute.growl",
            "entity.wolf_cute.hurt", "entity.wolf_cute.pant", "entity.wolf_cute.whine",
            "entity.baby_wolf.ambient", "entity.baby_wolf.death", "entity.baby_wolf.growl",
            "entity.baby_wolf.hurt", "entity.baby_wolf.pant", "entity.baby_wolf.whine",
            "entity.baby_wolf.step"
        ));
        return out;
    }

    /** 1.21.1-vanilla ids referenced by the 26.4 wolf sound-variant data.
     *  They must appear in the exact 26.4 sounds.json hard gate but must NOT
     *  be registered again. */
    public static Set<String> audioIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "entity.wolf.ambient", "entity.wolf.death", "entity.wolf.growl",
            "entity.wolf.hurt", "entity.wolf.pant", "entity.wolf.whine"
        ));
    }
}
