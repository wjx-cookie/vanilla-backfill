package vanillabackfill.fabric;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.BackfillContent;
import vanillabackfill.BackfillCommands;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;

/** Fabric adapter: entrypoint plus the loader-specific server lifecycle hook. */
public final class BackfillFabric implements ModInitializer, PlatformBridge {
    @Override
    public void onInitialize() {
        BackfillBootstrap.init();
    }

    @Override
    public String loaderId() {
        return "fabric";
    }

    @Override
    public boolean dedicatedServer() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.SERVER;
    }

    @Override
    public void register(RegistrationPlan plan) {
        BackfillContent.registerBlocks((id, block) -> Blocks.register(id, block));
        BackfillContent.registerItems((id, item) -> Items.registerItem(id, item));
        BackfillContent.registerParticleTypes((id, particle) ->
            Registry.register(BuiltInRegistries.PARTICLE_TYPE, id, particle));
        BackfillContent.registerSoundEvents((id, sound) ->
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, sound));
        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> BackfillCommands.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> BackfillBootstrap.onServerStarting());
    }
}
