package vanillabackfill.content.poplar;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Card red_shrub. 26.4 Blocks.java:924 registers RED_SHRUB with
 *  BushBlock::new and exactly these properties. 1.21.1's BushBlock is the
 *  same native carrier (including its mayPlaceOn tag check), so only the
 *  codec boilerplate is self-supplied, as CactusFlower.java already does.
 *
 *  26.4 BlockSoundSets.RED_SHRUB has no 1.21.1 counterpart: SoundType.GRASS
 *  is the nearest native sound set, recorded in docs/known_diffs.md. */
public final class RedShrub extends BushBlock {
    public static final MapCodec<RedShrub> CODEC = simpleCodec(RedShrub::new);

    public RedShrub(BlockBehaviour.Properties properties) { super(properties); }
    @Override public MapCodec<RedShrub> codec() { return CODEC; }

    public static RedShrub create() {
        return new RedShrub(BlockBehaviour.Properties.of()
                .mapColor(MapColor.CRIMSON_NYLIUM)
                .replaceable()
                .noCollission()
                .instabreak()
                .sound(SoundType.GRASS)
                .ignitedByLava()
                .pushReaction(PushReaction.DESTROY));
    }
}
