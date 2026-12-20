package vanillabackfill.content.ghasts;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. The injector
 *  reads blockIds()/itemIds() to select 26.4 assets/data for landed cards
 *  only, and soundIds() for the exact-audio hard gate. */
public final class GhastsIds {
    private GhastsIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of("dried_ghast"));
    }

    /** Cards ghast_harness (16 dyed harness items, 26.4 Items.java:1511-1520
     *  ColorCollection) and music_disc_tears (26.4 Items.java:2606-2608).
     *  The injector uses this to select the item model definitions,
     *  textures and equipment files of landed items only. */
    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "white_harness", "orange_harness", "magenta_harness", "light_blue_harness",
            "yellow_harness", "lime_harness", "pink_harness", "gray_harness",
            "light_gray_harness", "cyan_harness", "purple_harness", "blue_harness",
            "brown_harness", "green_harness", "red_harness", "black_harness",
            "music_disc_tears"
        ));
    }

    /** Exact 26.4 sound event ids this group registers.
     *  Verified against 26.4 SoundEvents.java: 5 block.dried_ghast.*,
     *  entity.ghastling.spawn + ambient/death/hurt,
     *  entity.happy_ghast.* (ambient/death/hurt, harness_goggles_*,
     *  equip/unequip/riding), music_disc.tears, and the three
     *  item.lead.* ids of the leash_knot_break_sound card.
     *  All 21 are absent from 1.21.1 and gated on exact 26.4 audio. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "block.dried_ghast.ambient",
            "block.dried_ghast.ambient_water",
            "block.dried_ghast.place",
            "block.dried_ghast.place_in_water",
            "block.dried_ghast.transition",
            "entity.ghastling.spawn",
            "entity.ghastling.ambient",
            "entity.ghastling.death",
            "entity.ghastling.hurt",
            "entity.happy_ghast.ambient",
            "entity.happy_ghast.death",
            "entity.happy_ghast.hurt",
            "entity.happy_ghast.harness_goggles_down",
            "entity.happy_ghast.harness_goggles_up",
            "entity.happy_ghast.equip",
            "entity.happy_ghast.unequip",
            "entity.happy_ghast.riding",
            "music_disc.tears",
            "item.lead.break",
            "item.lead.tied",
            "item.lead.untied"
        ));
    }
}
