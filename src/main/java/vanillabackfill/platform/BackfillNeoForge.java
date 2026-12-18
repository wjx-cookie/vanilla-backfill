//? if neoforge {
package vanillabackfill.platform;

import net.neoforged.fml.common.Mod;

/** NeoForge entrypoint. Loader differences stay inside platform/. */
@Mod("backfill")
public final class BackfillNeoForge {
    public BackfillNeoForge() {
        // Content registration is generated into content/ in a later phase.
    }
}
//? }
