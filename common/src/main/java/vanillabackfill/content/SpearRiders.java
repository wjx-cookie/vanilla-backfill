package vanillabackfill.content;

/** Entry point for the zombie_horseman spear-rider behaviour chain:
 *  five 26.4 memory modules, the KINETIC_WEAPON component and the three
 *  Behavior<PathfinderMob> implementations. */
public final class SpearRiders {
    private SpearRiders() {}
    public static void register() {
        vanillabackfill.content.spearrider.SpearRiderMemories.register();
    }
}
