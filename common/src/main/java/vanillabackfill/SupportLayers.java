package vanillabackfill;

/** Stage 3 installer: server-side support layers, shared by both loaders. */
public final class SupportLayers {

    private static boolean installed;

    private SupportLayers() {}

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        StopwatchService.bindToCommands();
        DispenseBehaviorCatalog.install();
        CriterionSemantics.install();
        DialogService.install();
        WaypointService.install();
        // Remaining support layers are static descriptors; installing them
        // verifies their scope without mutating any vanilla registry.
        if (LootConditions.FUNCTION_TYPES.isEmpty()
                || RecipeSemantics.PROPERTY_SETS.isEmpty()
                || RuleClockLayers.intRules().isEmpty()
                || SlotSelector.SOURCE_TYPES.isEmpty()
                || DataComponentPredicates.TYPES.isEmpty()) {
            throw new IllegalStateException("A server support layer is empty");
        }
        if (!OverlapPolicy.consistent()) {
            throw new IllegalStateException("Overlap policy violations: " + OverlapPolicy.violations());
        }
        if (!aliasesConsistent()) {
            throw new IllegalStateException("A delegated constant drifted from its single source");
        }
    }

    /** De-duplication invariant: SpearCombat aliases must equal ItemComponents. */
    public static boolean aliasesConsistent() {
        return SpearCombat.MIN_REACH == ItemComponents.MIN_REACH
                && SpearCombat.MAX_REACH == ItemComponents.MAX_REACH
                && SpearCombat.CREATIVE_MIN_REACH == ItemComponents.CREATIVE_MIN_REACH
                && SpearCombat.CREATIVE_MAX_REACH == ItemComponents.CREATIVE_MAX_REACH
                && SpearCombat.HITBOX_MARGIN == ItemComponents.HITBOX_MARGIN
                && SpearCombat.MOB_COEFFICIENT == ItemComponents.MOB_COEFFICIENT
                && SpearCombat.ITEM_DURABILITY_PER_ATTACK == ItemComponents.ITEM_DURABILITY_PER_ATTACK
                && SpearCombat.AXE_BLOCK_DISABLE_SECONDS == ItemComponents.AXE_BLOCK_DISABLE_SECONDS
                && SpearCombat.SWING_DURATION_TICKS == ItemComponents.DEFAULT_SWING_DURATION;
    }

    public static boolean installed() {
        return installed;
    }

    public static int supportCount() {
        return DispenseBehaviorCatalog.count()
                + CriterionSemantics.count()
                + EnvironmentAttributeValues.count()
                + LootNumberProviderKinds.count()
                + ConflictNotes.count()
                + OverlapPolicy.count();
    }
}
