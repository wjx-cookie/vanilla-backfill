package vanillabackfill.mixin;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.vegetation.SheepColorSpawnRules;

/**
 * 26.4 Sheep.finalizeSpawn sets color from
 * getRandomSheepColor(level, blockPosition()) -> SheepColorSpawnRules
 * (biome-tinted). 1.21.1's Sheep.finalizeSpawn instead calls the fixed
 * temperate getRandomSheepColor(random). This guarded inject re-applies the
 * 26.4 colour after the vanilla call; see known_diffs.md for the extra
 * random draw this costs. Guard miss leaves 1.21.1 byte-for-byte unchanged.
 */
@Mixin(Mob.class)
public class SheepSpawnMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void backfill$sheepBiomeColor(ServerLevelAccessor level, DifficultyInstance difficulty,
                                          MobSpawnType spawnType, SpawnGroupData groupData,
                                          CallbackInfoReturnable<SpawnGroupData> cir) {
        if (!BackfillGuards.active()) return;
        if (!(((Mob) (Object) this) instanceof Sheep sheep)) return;
        sheep.setColor(SheepColorSpawnRules.getSheepColor(
                level.getBiome(sheep.blockPosition()), level.getRandom()));
    }
}
