package vanillabackfill.neoforge;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.BackfillCommands;

/** NeoForge event adapter: commands and server lifecycle, no common-loader API. */
@EventBusSubscriber(modid = "backfill")
public final class BackfillNeoForgeEvents {

    private BackfillNeoForgeEvents() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        BackfillCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        BackfillBootstrap.onServerStarting();
    }
}
