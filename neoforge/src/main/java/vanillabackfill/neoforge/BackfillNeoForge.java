package vanillabackfill.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.registries.RegisterEvent;
import vanillabackfill.BackfillBootstrap;
import vanillabackfill.PlatformBridge;
import vanillabackfill.RegistrationPlan;
import vanillabackfill.content.BackfillBlockItems;
import vanillabackfill.content.BackfillBlocks;
import vanillabackfill.content.BackfillParticleTypes;
import vanillabackfill.content.BackfillSounds;
import net.minecraft.core.registries.Registries;

/**
 * NeoForge adapter. Registration happens on RegisterEvent (one event per
 * built-in registry), which is the loader's supported lifecycle window;
 * registering directly from the mod constructor would hit a frozen registry.
 */
@Mod("backfill")
public final class BackfillNeoForge implements PlatformBridge {

    public BackfillNeoForge(IEventBus modBus) {
        BackfillBootstrap.init();
        modBus.addListener(RegisterEvent.class, this::onRegister);
    }

    private void onRegister(RegisterEvent event) {
        var key = event.getRegistryKey();
        if (key == Registries.PARTICLE_TYPE) {
            BackfillParticleTypes.bootstrap();
        } else if (key == Registries.SOUND_EVENT) {
            BackfillSounds.bootstrap();
        } else if (key == Registries.BLOCK) {
            BackfillBlocks.bootstrap();
        } else if (key == Registries.ITEM) {
            BackfillBlockItems.bootstrap();
        }
    }

    @Override
    public String loaderId() {
        return "neoforge";
    }

    @Override
    public boolean dedicatedServer() {
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
    }

    @Override
    public void register(RegistrationPlan plan) {
        // Registration is driven by RegisterEvent above.
    }
}
