package vanillabackfill.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import vanillabackfill.BackfillContent;

/** NeoForge MOD-bus adapter: registers vanilla-namespace content in RegisterEvent. */
@EventBusSubscriber(modid = "backfill", bus = EventBusSubscriber.Bus.MOD)
public final class BackfillNeoForgeRegistration {

    private BackfillNeoForgeRegistration() {}

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.BLOCK) {
            event.register(Registries.BLOCK, helper ->
                BackfillContent.registerBlocks((id, block) ->
                    helper.register(ResourceLocation.withDefaultNamespace(id), block)));
        }
        if (event.getRegistryKey() == Registries.PARTICLE_TYPE) {
            event.register(Registries.PARTICLE_TYPE, helper ->
                BackfillContent.registerParticleTypes((id, particle) ->
                    helper.register(ResourceLocation.withDefaultNamespace(id), particle)));
        }
        if (event.getRegistryKey() == Registries.SOUND_EVENT) {
            event.register(Registries.SOUND_EVENT, helper ->
                BackfillContent.registerSoundEvents((id, sound) ->
                    helper.register(ResourceLocation.withDefaultNamespace(id), sound)));
        }
        if (event.getRegistryKey() == Registries.ITEM) {
            event.register(Registries.ITEM, helper ->
                BackfillContent.registerItems((id, item) -> {
                    if (item instanceof BlockItem blockItem) {
                        blockItem.registerBlocks(Item.BY_BLOCK, item);
                    }
                    helper.register(ResourceLocation.withDefaultNamespace(id), item);
                }));
        }
    }
}
