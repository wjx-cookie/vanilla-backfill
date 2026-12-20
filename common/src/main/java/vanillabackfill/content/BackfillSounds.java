package vanillabackfill.content;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;

/** 26.4 sound ids 1.21.1 lacks, registered the normal mod way. */
public final class BackfillSounds {

    public static final SoundEvent FIREFLY_BUSH_IDLE = register("block.firefly_bush.idle");
    public static final SoundEvent BRITTLE_ICE_CRACK = register("block.brittle_ice.crack");

    private BackfillSounds() {}

    public static void bootstrap() {}

    private static SoundEvent register(String path) {
        ResourceLocation id = Registration.vanilla(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }
}
