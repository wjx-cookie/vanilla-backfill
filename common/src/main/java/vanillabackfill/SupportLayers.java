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
    }

    public static boolean installed() {
        return installed;
    }

    public static int supportCount() {
        return DispenseBehaviorCatalog.count()
                + CriterionSemantics.count()
                + EnvironmentAttributeValues.count()
                + LootNumberProviderKinds.count()
                + ConflictNotes.count();
    }
}
