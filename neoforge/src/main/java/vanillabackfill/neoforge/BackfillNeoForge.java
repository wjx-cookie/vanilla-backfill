package vanillabackfill.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;
import vanillabackfill.BackfillBootstrap;

/**
 * NeoForge adapter. Registration happens on RegisterEvent (one event per
 * built-in registry), which is the loader's supported lifecycle window;
 * registering directly from the mod constructor would hit a frozen registry.
 */
@Mod("backfill")
public final class BackfillNeoForge {

    public BackfillNeoForge(IEventBus modBus) {
        BackfillBootstrap.init();
        modBus.addListener(RegisterEvent.class, this::onRegister);
    }

    private void onRegister(RegisterEvent event) {
        // Content cards land their registrations here, per built-in registry.
        // Empty until the first content group is implemented.
    }
}
