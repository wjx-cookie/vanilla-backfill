package vanillabackfill.content.vegetation;

import net.minecraft.advancements.critereon.EntitySubPredicate;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/** 26.4 EntitySubPredicates.bootstrap registers
 *  "type_specific/sheep" -> SheepPredicate.CODEC. 1.21.1's
 *  ENTITY_SUB_PREDICATE_TYPE registry is frozen after its own bootstrap,
 *  but Registry.register on a built-in registry is the same normal mod-side
 *  entry this project already uses for BLOCK / ITEM / FEATURE / PARTICLE_TYPE.
 *  Idempotent so both loader windows can call it. */
public final class VegetationPredicates {
    private static boolean registered;
    private VegetationPredicates() {}

    public static synchronized void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE,
                "type_specific/sheep", SheepPredicate.CODEC);
        registered = true;
    }
}
