package vanillabackfill.content.mounts;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;

/** Card zombie_nautilus: 26.4 EntityTypes.java:1160-1166 registers
 *  ZOMBIE_NAUTILUS with MobCategory.MONSTER, sized(0.875, 0.95),
 *  passengerAttachments(1.1375F), eyeHeight(0.2751F), clientTrackingRange(10).
 *  26.4 ZombieNautilus extends AbstractNautilus (brain/coral variant), which
 *  1.21.1 has no carrier for; WaterAnimal + EntityType.Builder is the native
 *  carrier for the entity type, dimensions, spawn egg and loot-table layer. */
public final class ZombieNautilus extends WaterAnimal {
    public ZombieNautilus(EntityType<? extends ZombieNautilus> type, Level level) {
        super(type, level);
    }
}
