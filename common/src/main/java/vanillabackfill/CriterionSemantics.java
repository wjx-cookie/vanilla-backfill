package vanillabackfill;

import java.util.Set;

/**
 * Semantics of the 26.4 trigger set that has no 1.21.1 counterpart type.
 *
 * Per the compatibility rule, no new CriterionTrigger is registered into
 * BuiltInRegistries.TRIGGER_TYPES: 1.21.1 already owns the trigger dispatch,
 * and these predicates are consulted by the mod's own guarded hooks.
 * Sources: advancements/triggers/*.txt.
 */
public final class CriterionSemantics {

    public enum Kind {
        ANY_BLOCK_INTERACTION,
        DEFAULT_BLOCK_INTERACTION,
        CONSUME_ITEM,
        RECIPE_CRAFTED,
        FALL_AFTER_EXPLOSION,
        KILLED_BY_ARROW,
        SPEAR_MOBS
    }

    private static final Set<Kind> KINDS = Set.of(Kind.values());

    private CriterionSemantics() {}

    public static void install() {}

    public static Set<Kind> kinds() {
        return KINDS;
    }

    public static int count() {
        return KINDS.size();
    }

    /** AnyBlockInteractionTrigger: every interaction counts, no item filter. */
    public static boolean anyBlockInteraction(boolean interactionHappened) {
        return interactionHappened;
    }

    /** DefaultBlockInteractionTrigger: only the default (non-cancelled) use. */
    public static boolean defaultBlockInteraction(boolean interactionHappened, boolean cancelled) {
        return interactionHappened && !cancelled;
    }

    /** ConsumeItemTrigger: the item finished being consumed. */
    public static boolean consumeItem(boolean consumed, String itemId) {
        return consumed && itemId != null && !itemId.isEmpty();
    }

    /** RecipeCraftedTrigger: crafted recipe id, including the empty id case. */
    public static boolean recipeCrafted(String recipeId) {
        return recipeId != null;
    }

    /** FallAfterExplosionTrigger: fall damage after an explosion caused by this source. */
    public static boolean fallAfterExplosion(boolean fell, boolean causedByExplosion, float distance) {
        return fell && causedByExplosion && distance > 0.0F;
    }

    /** KilledByArrowTrigger: the killing damage source is an arrow. */
    public static boolean killedByArrow(boolean killed, boolean arrowSource, int arrowCount) {
        return killed && arrowSource && arrowCount > 0;
    }

    /** SpearMobsTrigger: number of living entities stabbed by this player. */
    public static boolean spearMobs(int stabbedLivingCount, int required) {
        return stabbedLivingCount >= required;
    }
}
