package vanillabackfill.mixin;

import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes 1.21.1's private openersCounter so the copper-chest random
 *  tick can reproduce 26.4 WeatheringCopperChestBlock's
 *  "getEntitiesWithContainerOpen().isEmpty()" gate via getOpenerCount(). */
@Mixin(ChestBlockEntity.class)
public interface ChestBlockEntityAccessor {
    @Accessor("openersCounter")
    ContainerOpenersCounter backfill$openersCounter();
}
