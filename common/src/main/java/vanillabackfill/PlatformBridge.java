package vanillabackfill;

/**
 * The only platform boundary. A plain Java interface: no multiloader API,
 * no annotations, no runtime library is shipped to players.
 * Each loader supplies its own adapter in its own subproject and publishes it
 * through META-INF/services, so the common sourceset never names a loader class.
 */
public interface PlatformBridge {

    /** Loader that currently hosts the common sourceset. */
    String loaderId();

    /** True when the shared code is running on a dedicated server. */
    boolean dedicatedServer();

    /** Entry point for content registration, called once from each loader. */
    void register(RegistrationPlan plan);
}
