package vanillabackfill;

/** Stage 4 installer: content-subject logic, shared by both loaders. */
public final class ContentLayers {

    private static boolean installed;

    private ContentLayers() {}

    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        // Logic classes are static, so installation only verifies the scope.
        // Concrete block/item/entity ids are bound by each unit's guarded hook.
        if (!ContentCatalog.coverage()) {
            throw new IllegalStateException("Content catalogue has a hole in the 115-unit scope");
        }
    }

    public static boolean installed() {
        return installed;
    }

    public static int logicUnitCount() {
        return ContentCatalog.count()
                + BlockBehaviours.class.getDeclaredFields().length
                + EntityBehaviours.constantCount()
                + ItemComponents.consumablePresets().size();
    }

    /** The five subject groups, in the order their logic is consumed. */
    public static java.util.List<String> subjectGroups() {
        return java.util.List.of("ShelfLogic", "SpearCombat", "SpearAi", "BlockBehaviours",
                "EntityBehaviours", "ItemComponents", "ContentCatalog");
    }
}
