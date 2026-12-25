package vanillabackfill.content.spearrider;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.Vec3;

/** Card zombie_horseman: the five 26.4 memory modules and the
 *  KINETIC_WEAPON data component that the three spear behaviours need.
 *  1.21.1 HAS the exact native carriers: MemoryModuleType's public
 *  (Optional<Codec<U>>) constructor, BuiltInRegistries.MEMORY_MODULE_TYPE,
 *  Registry.register, DataComponentType.builder().persistent(...).
 *  26.4 KineticWeapon (a record with computeDamageUseDuration) has no
 *  1.21.1 twin: carried as DataComponentType<Integer> whose value is the
 *  use duration - an explicit A->B reduction, documented in known_diffs. */
public final class SpearRiderMemories {
    public static MemoryModuleType<SpearAttackBehavior.SpearStatus> SPEAR_STATUS;
    public static MemoryModuleType<Integer> SPEAR_ENGAGE_TIME;
    public static MemoryModuleType<Integer> SPEAR_FLEEING_TIME;
    public static MemoryModuleType<Vec3> SPEAR_FLEEING_POSITION;
    public static MemoryModuleType<Vec3> SPEAR_CHARGE_POSITION;
    public static DataComponentType<Integer> KINETIC_WEAPON;
    private static boolean memoriesRegistered;
    private static boolean componentRegistered;
    private SpearRiderMemories() {}

    private static <T> MemoryModuleType<T> memory(String id) {
        return Registry.register(BuiltInRegistries.MEMORY_MODULE_TYPE,
                ResourceLocation.withDefaultNamespace(id),
                new MemoryModuleType<T>(Optional.empty()));
    }

    /** 1.21.1 / NeoForge MEMORY_MODULE_TYPE registry window. */
    public static synchronized void registerMemories() {
        if (memoriesRegistered) return;
        SPEAR_STATUS = memory("spear_status");
        SPEAR_ENGAGE_TIME = memory("spear_engage_time");
        SPEAR_FLEEING_TIME = memory("spear_fleeing_time");
        SPEAR_FLEEING_POSITION = memory("spear_fleeing_position");
        SPEAR_CHARGE_POSITION = memory("spear_charge_position");
        memoriesRegistered = true;
    }

    /** 1.21.1 / NeoForge DATA_COMPONENT_TYPE registry window. */
    public static synchronized void registerComponent() {
        if (componentRegistered) return;
        KINETIC_WEAPON = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                ResourceLocation.withDefaultNamespace("kinetic_weapon"),
                DataComponentType.<Integer>builder().persistent(Codec.INT).build());
        componentRegistered = true;
    }

    public static void register() {
        registerMemories();
        registerComponent();
    }
}
