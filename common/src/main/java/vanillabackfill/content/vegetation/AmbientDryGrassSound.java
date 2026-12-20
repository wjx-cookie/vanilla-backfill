package vanillabackfill.content.vegetation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 26.4 AmbientDesertBlockSoundsPlayer.playAmbientDryGrassSounds (89-line file),
 * reduced to the single call point used by short/tall dry grass:
 *
 *   if (random.nextInt(200) == 0 && shouldPlayDesertDryVegetationBlockSounds(level, pos.below()))
 *       level.playPlayerSound(SoundEvents.DRY_GRASS, SoundSource.AMBIENT, 1.0F, 1.0F);
 *
 * 1.21.1 has no playPlayerSound, but 26.4's ClientLevel override is exactly
 * an EntityBoundSoundInstance bound to Minecraft.player, and 1.21.1 ships
 * that same class. animateTick only runs on the client, so the client classes
 * are resolved lazily here; a dedicated-server path never enters this method.
 * The seed is the animateTick RandomSource instead of ClientLevel.random
 * (documented in known_diffs.md).
 */
public final class AmbientDryGrassSound {
    private AmbientDryGrassSound() {}

    private static final int DRY_GRASS_SOUND_CHANCE = 200;

    public static void playAmbientDryGrassSounds(Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(DRY_GRASS_SOUND_CHANCE) != 0) return;
        if (!shouldPlayDesertDryVegetationBlockSounds(level, pos.below())) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        minecraft.getSoundManager().play(new EntityBoundSoundInstance(
                VegetationSounds.get("block.dry_grass.ambient"),
                SoundSource.AMBIENT, 1.0F, 1.0F, minecraft.player, random.nextLong()));
    }

    /** 26.4 shouldPlayDesertDryVegetationBlockSounds: two consecutive layers. */
    private static boolean shouldPlayDesertDryVegetationBlockSounds(Level level, BlockPos below) {
        return isTrigger(level.getBlockState(below))
                && isTrigger(level.getBlockState(below.below()));
    }

    private static boolean isTrigger(BlockState state) {
        return state.is(VegetationTags.TRIGGERS_AMBIENT_DESERT_DRY_VEGETATION_BLOCK_SOUNDS);
    }
}
