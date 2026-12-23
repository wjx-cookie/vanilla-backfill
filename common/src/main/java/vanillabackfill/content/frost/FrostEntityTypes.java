package vanillabackfill.content.frost;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Cards ice_ball + frostbite: 26.4 EntityTypes registrations. 1.21.1's
 *  EntityType.Builder is the native carrier (same pattern as the already
 *  landed GhastsEntityTypes / CopperEntityTypes). */
public final class FrostEntityTypes {
    public static final EntityType<IceBall> ICE_BALL = EntityType.Builder
            .<IceBall>of((type, level) -> new IceBall(type, level), MobCategory.MISC)
            .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
            .build("ice_ball");
    public static final EntityType<Frostbite> FROSTBITE = EntityType.Builder
            .<Frostbite>of((type, level) -> new Frostbite(type, level), MobCategory.MONSTER)
            .sized(0.6F, 1.95F).clientTrackingRange(8)
            .build("frostbite");
    private static boolean registered;
    private FrostEntityTypes() {}

    public static synchronized void register() {
        if (registered) return;
        for (String id : FrostIds.entityIds()) {
            EntityType<?> type = id.equals("ice_ball") ? ICE_BALL : FROSTBITE;
            Registry.register(BuiltInRegistries.ENTITY_TYPE,
                    vanillabackfill.content.Frost.vanilla(id), type);
        }
        registered = true;
    }
}
