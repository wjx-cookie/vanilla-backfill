package vanillabackfill.mixin;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.vegetation.TemperatureVariants;

/** 26.4 picks the farm-animal variant from spawn_conditions at spawn time.
 *  1.21.1 has no such step; this guarded RETURN injection sets the synced
 *  accessor from the spawn biome's warm/cold tag. Guard miss is unchanged. */
@Mixin(Mob.class)
public class TemperatureVariantSpawnMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void backfill$temperatureVariant(ServerLevelAccessor level, DifficultyInstance difficulty,
                                             MobSpawnType spawnType, SpawnGroupData groupData,
                                             CallbackInfoReturnable<SpawnGroupData> cir) {
        if (!BackfillGuards.active()) return;
        Mob mob = (Mob) (Object) this;
        int variant = TemperatureVariants.pick(level.getBiome(mob.blockPosition()));
        if (mob instanceof Cow) mob.getEntityData().set(TemperatureVariants.DATA_COW, variant);
        else if (mob instanceof Pig) mob.getEntityData().set(TemperatureVariants.DATA_PIG, variant);
        else if (mob instanceof Chicken) mob.getEntityData().set(TemperatureVariants.DATA_CHICKEN, variant);
    }
}
