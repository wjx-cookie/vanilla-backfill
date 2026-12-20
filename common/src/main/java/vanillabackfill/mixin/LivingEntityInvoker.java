package vanillabackfill.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Exposes 1.21.1's private spawnItemParticles for the consumable component. */
@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
    @Invoker("spawnItemParticles")
    void backfill$spawnItemParticles(ItemStack stack, int count);
}
