package vanillabackfill.content.juvenile;

import java.util.LinkedHashSet;
import java.util.Set;

/** Ids owned by the 幼年与音效变体 group's landed cards, in the vanilla
 *  namespace. Currently only golden_dandelion (card 1 of the group).
 *
 *  The 26.4 behaviour is NOT "standing near the flower pauses growth":
 *  right-clicking a baby mob with a Golden Dandelion toggles its
 *  AgeLocked state (AgeableMob.mobInteract / setAgeLockedData / canAgeUp),
 *  verified against the pinned 26.4 client.jar bytecode. The card's
 *  "期望快照" wording is a loose paraphrase; docs/known_diffs.md records
 *  the source-checked behaviour. */
public final class JuvenileIds {
    private JuvenileIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "golden_dandelion", "potted_golden_dandelion"
        ));
    }

    public static Set<String> itemIds() {
        return new LinkedHashSet<>(java.util.List.of("golden_dandelion"));
    }

    /** 26.4 SoundEvents.java: item.golden_dandelion.use / .unuse plus the
     *  four block.note_block.trumpet* ids. All are absent from 1.21.1 and
     *  gated on exact 26.4 audio. */
    public static Set<String> soundIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "item.golden_dandelion.use", "item.golden_dandelion.unuse",
            // card note_block_trumpet (26.4 SoundEvents.java)
            "block.note_block.trumpet", "block.note_block.trumpet_exposed",
            "block.note_block.trumpet_oxidized", "block.note_block.trumpet_weathered"
        ));
    }

    /** 26.4 ParticleTypes.java: PAUSE_MOB_GROWTH / RESET_MOB_GROWTH. */
    public static Set<String> particleIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "pause_mob_growth", "reset_mob_growth"
        ));
    }
}
