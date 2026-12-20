package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.copper.CopperChestBlocks;
import vanillabackfill.content.copper.CopperSounds;

/** Card copper_chest: exact 26.4 hinge sounds.
 *  26.4 CopperChestBlock.getHingeSound is a 3-way switch on the weathering
 *  state (WEATHERED / OXIDIZED / default), and ChestBlockEntity calls
 *  chestBlock.getOpenChestSound()/getCloseChestSound(). 1.21.1 has neither
 *  the fields nor the getters; its openersCounter hardcodes
 *  SoundEvents.CHEST_OPEN / CHEST_CLOSE. Guarded HEAD injection replaces
 *  only the vanilla chest sound on copper-chest blocks; the rest of
 *  ChestBlockEntity.playSound (position, volume, pitch) is reproduced
 *  literally from 1.21.1 ChestBlockEntity.java:97-111. */
@Mixin(ChestBlockEntity.class)
public class ChestHingeSoundMixin {
    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    private static void backfill$copperHinge(Level level, BlockPos pos, BlockState state,
                                             SoundEvent soundEvent, CallbackInfo ci) {
        if (!BackfillGuards.active()) return;
        if (!(state.getBlock() instanceof CopperChestBlocks.CopperChestBlock copper)) return;
        boolean open;
        if (soundEvent == SoundEvents.CHEST_OPEN) open = true;
        else if (soundEvent == SoundEvents.CHEST_CLOSE) open = false;
        else return;

        WeatheringCopper.WeatherState age = copper.getWeatherState();
        String suffix;
        if (age == WeatheringCopper.WeatherState.WEATHERED) suffix = "block.copper_chest_weathered.";
        else if (age == WeatheringCopper.WeatherState.OXIDIZED) suffix = "block.copper_chest_oxidized.";
        else suffix = "block.copper_chest.";
        SoundEvent exact = CopperSounds.get(suffix + (open ? "open" : "close"));

        ChestType type = state.getValue(ChestBlock.TYPE);
        if (type != ChestType.LEFT) {
            double x = pos.getX() + 0.5;
            double y = pos.getY() + 0.5;
            double z = pos.getZ() + 0.5;
            if (type == ChestType.RIGHT) {
                Direction direction = ChestBlock.getConnectedDirection(state);
                x += direction.getStepX() * 0.5;
                z += direction.getStepZ() * 0.5;
            }
            level.playSound(null, x, y, z, exact, SoundSource.BLOCKS,
                    0.5F, level.random.nextFloat() * 0.1F + 0.9F);
        }
        ci.cancel();
    }
}
