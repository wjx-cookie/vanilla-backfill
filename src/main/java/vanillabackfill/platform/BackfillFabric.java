//? if fabric {
package vanillabackfill.platform;

import net.fabricmc.api.ModInitializer;

/** Fabric entrypoint. Loader differences stay inside platform/. */
public final class BackfillFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // Content registration is generated into content/ in a later phase.
    }
}
//? }
