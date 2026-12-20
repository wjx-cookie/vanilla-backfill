package vanillabackfill.content.palegarden;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Card creaking: entity type registered the normal 1.21.1 mod way. */
public final class PaleGardenEntityTypes {
    public static final EntityType<CreakingMob> CREAKING = EntityType.Builder
            .of(CreakingMob::new, MobCategory.MONSTER)
            .sized(0.9F, 2.7F).eyeHeight(2.3F).clientTrackingRange(8)
            .build("creaking");
    private static boolean registered;
    private PaleGardenEntityTypes() {}

    public static void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.ENTITY_TYPE,
                vanillabackfill.content.PaleGarden.vanilla("creaking"), CREAKING);
        registered = true;
    }
}
