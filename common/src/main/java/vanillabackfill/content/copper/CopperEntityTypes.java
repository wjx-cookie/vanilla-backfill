package vanillabackfill.content.copper;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** 26.4 EntityTypes.java:302-304, exact on 1.21.1's EntityType.Builder:
 *  MISC, sized(0.49F, 0.98F), eyeHeight(0.8125F), clientTrackingRange(10). */
public final class CopperEntityTypes {
    public static final EntityType<CopperGolem> COPPER_GOLEM = EntityType.Builder
            .of(CopperGolem::new, MobCategory.MISC)
            .sized(0.49F, 0.98F).eyeHeight(0.8125F).clientTrackingRange(10)
            .build("copper_golem");
    private static boolean registered;
    private CopperEntityTypes() {}

    public static void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.ENTITY_TYPE,
                vanillabackfill.content.CopperAge.vanilla("copper_golem"), COPPER_GOLEM);
        registered = true;
    }
}
