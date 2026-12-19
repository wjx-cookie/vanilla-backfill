package vanillabackfill;

/**
 * The only platform boundary. A plain Java interface: no multiloader API,
 * no annotations, no runtime library is shipped to players.
 * Each loader supplies its own adapter in its own subproject.
 */
public interface PlatformBridge {
    void register(RegistrationPlan plan);
}
