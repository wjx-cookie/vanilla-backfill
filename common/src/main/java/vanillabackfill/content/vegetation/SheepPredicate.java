package vanillabackfill.content.vegetation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.critereon.EntitySubPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Card sheep_biome_tinting, 查证索引 SheepPredicate.txt:
 * 26.4 SheepPredicate.java (22 lines, package
 * net.minecraft.advancements.predicates.entity), registered in 26.4
 * EntitySubPredicates.bootstrap as "type_specific/sheep".
 *
 * 1.21.1 already has the identical EntitySubPredicate contract and
 * BuiltInRegistries.ENTITY_SUB_PREDICATE_TYPE (a registry of
 * MapCodec<? extends EntitySubPredicate>), so the predicate is exact:
 *   - field: Optional<Boolean> sheared (Codec.BOOL.optionalFieldOf)
 *   - matches: not a Sheep -> false; no sheared -> true; else equals
 *   - hasWool(): new SheepPredicate(Optional.of(false))
 * Only the codec shape changes (1.21.1's dispatch needs MapCodec via
 * codec()), and the registry name keeps 26.4's "type_specific/sheep".
 */
public record SheepPredicate(Optional<Boolean> sheared) implements EntitySubPredicate {

    public static final MapCodec<SheepPredicate> CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(Codec.BOOL.optionalFieldOf("sheared").forGetter(SheepPredicate::sheared))
                    .apply(i, SheepPredicate::new));

    @Override
    public MapCodec<? extends EntitySubPredicate> codec() {
        return CODEC;
    }

    @Override
    public boolean matches(Entity entity, ServerLevel level, @Nullable Vec3 position) {
        return entity instanceof Sheep sheep
                ? this.sheared.isEmpty() || sheep.isSheared() == this.sheared.get()
                : false;
    }

    public static SheepPredicate hasWool() {
        return new SheepPredicate(Optional.of(false));
    }
}
