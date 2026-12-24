package vanillabackfill.content.mounts;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Card camel_husk: 26.4 CamelHusk.java playStepSound:
 *      if (blockState.is(BlockTags.CAMEL_SAND_STEP_SOUND_BLOCKS))
 *          playSound(CAMEL_HUSK_STEP_SAND, 0.4F, 1.0F);
 *      else playSound(CAMEL_HUSK_STEP, 0.4F, 1.0F);
 *  chargeSpeedModifier() 4.0F; CAMEL_HUSK_* sound family.
 *  1.21.1 HAS Camel(EntityType<? extends Camel>, Level), protected
 *  playStepSound(BlockPos, BlockState), Entity.playSound(SoundEvent,float,float)
 *  and TagKey: exact native carriers. The 26.4 BlockTags constant is
 *  recreated as the same-named tag key (26.4 tag json injected verbatim). */
public final class CamelHusk extends Camel {
    public static final float STEP_VOLUME = 0.4F;
    public static final float STEP_PITCH = 1.0F;
    public static final float CHARGE_SPEED_MODIFIER = 4.0F;
    public static final TagKey<Block> CAMEL_SAND_STEP_SOUND_BLOCKS =
            TagKey.create(Registries.BLOCK,
                    ResourceLocation.withDefaultNamespace("camel_sand_step_sound_blocks"));

    public CamelHusk(EntityType<? extends Camel> type, Level level) {
        super(type, level);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (state.is(CAMEL_SAND_STEP_SOUND_BLOCKS)) {
            this.playSound(MountSounds.get("entity.camel_husk.step_sand"),
                    STEP_VOLUME, STEP_PITCH);
        } else {
            this.playSound(MountSounds.get("entity.camel_husk.step"),
                    STEP_VOLUME, STEP_PITCH);
        }
    }
}
