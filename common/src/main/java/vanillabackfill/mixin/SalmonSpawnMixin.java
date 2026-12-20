package vanillabackfill.mixin;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.content.storage.SalmonVariants;

/** 26.4 Salmon.finalizeSpawn's 30/50/15 variant draw, guarded. */
@Mixin(Mob.class)
public class SalmonSpawnMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void backfill$salmonVariant(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, SpawnGroupData groupData,
                                        CallbackInfoReturnable<SpawnGroupData> cir) {
        if (!(SalmonVariants.isSalmon(this))) return;
        SalmonVariants.pickSpawnVariant((Salmon) (Object) this, ((Mob) (Object) this).getRandom());
    }
}
