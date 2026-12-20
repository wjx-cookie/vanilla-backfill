package vanillabackfill;

/**
 * Shared initialisation. Both loader entrypoints call exactly this method;
 * all game logic lives in the common sourceset, so a dedicated server needs
 * no client class to start the backport.
 */
public final class BackfillBootstrap {

    private static boolean started;

    private BackfillBootstrap() {}

    public static synchronized void init() {
        if (started) {
            return;
        }
        started = true;
        RegistrationPlan plan = RegistrationPlan.current();
        BackfillGuards.installIds(plan.idSet());
        Services.bridge().register(plan);
        vanillabackfill.content.BackfillContent.bootstrap();
    }

    /** Loader lifecycle hooks call this on a dedicated or integrated server. */
    public static void onServerStarting() {
        if (!BackfillConfig.enabled()) {
            return;
        }
        // Server-side support layers register here as they are implemented.
    }
}
