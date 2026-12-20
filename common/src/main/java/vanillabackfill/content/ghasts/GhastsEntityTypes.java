package vanillabackfill.content.ghasts;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.phys.Vec3;

/** 26.4 EntityTypes.java:511-519, exact on 1.21.1's EntityType.Builder:
 *  of(HappyGhast::new, MobCategory.CREATURE).sized(4.0F, 4.0F)
 *  .eyeHeight(2.6F).passengerAttachments(4 Vec3 positions)
 *  .ridingOffset(0.5F).clientTrackingRange(10).
 *  1.21.1's Builder has passengerAttachments(Vec3...) (line 1214), so the
 *  four-rider layout is exact, not an approximation. */
public final class GhastsEntityTypes {
    public static final EntityType<HappyGhast> HAPPY_GHAST = EntityType.Builder
            .of(HappyGhast::new, MobCategory.CREATURE)
            .sized(4.0F, 4.0F)
            .eyeHeight(2.6F)
            .passengerAttachments(new Vec3(0.0, 4.0, 1.7), new Vec3(-1.7, 4.0, 0.0),
                    new Vec3(0.0, 4.0, -1.7), new Vec3(1.7, 4.0, 0.0))
            .ridingOffset(0.5F)
            .clientTrackingRange(10)
            .build("happy_ghast");
    private static boolean registered;
    private GhastsEntityTypes() {}

    public static void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.ENTITY_TYPE,
                vanillabackfill.content.Ghasts.vanilla("happy_ghast"), HAPPY_GHAST);
        registered = true;
    }
}
