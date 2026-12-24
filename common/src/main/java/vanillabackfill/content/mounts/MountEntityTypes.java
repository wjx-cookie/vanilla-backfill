package vanillabackfill.content.mounts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** Cards nautilus / zombie_nautilus / parched / camel_husk: 26.4
 *  EntityTypes.java registration literals (decompiled source), lowered onto
 *  1.21.1's native EntityType.Builder (same pattern as the landed
 *  GhastsEntityTypes and FrostEntityTypes). */
public final class MountEntityTypes {
    public static final EntityType<Nautilus> NAUTILUS = EntityType.Builder
            .<Nautilus>of((type, level) -> new Nautilus(type, level), MobCategory.WATER_CREATURE)
            .sized(0.875F, 0.95F)
            .passengerAttachments(1.1375F)
            .eyeHeight(0.2751F)
            .clientTrackingRange(10)
            .build("nautilus");
    public static final EntityType<ZombieNautilus> ZOMBIE_NAUTILUS = EntityType.Builder
            .<ZombieNautilus>of((type, level) -> new ZombieNautilus(type, level), MobCategory.MONSTER)
            .sized(0.875F, 0.95F)
            .passengerAttachments(1.1375F)
            .eyeHeight(0.2751F)
            .clientTrackingRange(10)
            .build("zombie_nautilus");
    public static final EntityType<Parched> PARCHED = EntityType.Builder
            .<Parched>of((type, level) -> new Parched(type, level), MobCategory.MONSTER)
            .sized(0.6F, 1.99F)
            .eyeHeight(1.74F)
            .ridingOffset(-0.7F)
            .clientTrackingRange(8)
            .build("parched");
    public static final EntityType<CamelHusk> CAMEL_HUSK = EntityType.Builder
            .<CamelHusk>of((type, level) -> new CamelHusk(type, level), MobCategory.MONSTER)
            .sized(1.7F, 2.375F)
            .eyeHeight(2.275F)
            .clientTrackingRange(10)
            .build("camel_husk");
    private static boolean registered;
    private MountEntityTypes() {}

    public static synchronized void register() {
        if (registered) return;
        Map<String, EntityType<?>> types = new LinkedHashMap<>();
        types.put("nautilus", NAUTILUS);
        types.put("zombie_nautilus", ZOMBIE_NAUTILUS);
        types.put("parched", PARCHED);
        types.put("camel_husk", CAMEL_HUSK);
        for (Map.Entry<String, EntityType<?>> e : types.entrySet()) {
            Registry.register(BuiltInRegistries.ENTITY_TYPE,
                    vanillabackfill.content.Mounts.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }
}
