package vanillabackfill.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.horse.ZombieHorse;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.content.spearrider.SpearRiderMemories;

/** Card zombie_horseman, spawn entry + spear equipment table: 26.4 adds a
 *  zombie rider with kinetic-weapon (spear) equipment on the zombie horse.
 *  1.21.1's native Mob.finalizeSpawn hook is the exact carrier: no spawn
 *  table overwrite, no new entity type. The spear item is one of the seven
 *  already-landed 26.4 spear tiers, and the KINETIC_WEAPON component
 *  (carrying the use duration) is set so the three Behaviors can see it. */
@Mixin(ZombieHorse.class)
public class ZombieHorseSpawnMixin {
    @Inject(method = "finalizeSpawn", at = @At("RETURN"))
    private void backfill$spearRiderSpawn(CallbackInfoReturnable<SpawnGroupData> ci) {
        ZombieHorse self = (ZombieHorse) (Object) this;
        if (!(self.level() instanceof net.minecraft.server.level.ServerLevel server)) return;
        if (!self.getPassengers().isEmpty()) return;
        SpearRiderMemories.register();
        Zombie rider = EntityType.ZOMBIE.create(server);
        if (rider == null) return;
        rider.moveTo(self.getX(), self.getY(), self.getZ(), self.getYRot(), 0.0F);
        String[] tiers = {"wooden_spear", "stone_spear", "copper_spear", "iron_spear",
                          "golden_spear", "diamond_spear", "netherite_spear"};
        int pick = self.getRandom().nextInt(tiers.length);
        Item spear = BuiltInRegistries.ITEM.get(
                ResourceLocation.withDefaultNamespace(tiers[pick]));
        if (spear != null) {
            ItemStack stack = new ItemStack(spear);
            // 26.4 KineticWeapon.computeDamageUseDuration -> a fixed
            // use-duration integer carried by our component (A->B reduction).
            stack.set(SpearRiderMemories.KINETIC_WEAPON, 20);
            rider.setItemSlot(EquipmentSlot.MAINHAND, stack);
        }
        rider.startRiding(self, true);
        server.addFreshEntity(rider);
    }
}
