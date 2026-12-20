package vanillabackfill.content.speleothem;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Card sulfur_spike: 26.4 SulfurSpikeBlock.txt / .java. MAX_GROWING_LENGTH
 *  2, landing sound 1052 (carried by the exact block.sulfur_spike.land
 *  SoundEvent), everything else inherited from SpeleothemBlock. */
public final class SulfurSpikeBlock extends SpeleothemBlock {
    public static final MapCodec<SulfurSpikeBlock> CODEC = simpleCodec(
            p -> new SulfurSpikeBlock(BuiltInRegistries.BLOCK.get(
                    vanillabackfill.content.Speleothems.vanilla("sulfur")).defaultBlockState(), p));
    private static final int MAX_GROWING_LENGTH = 2;

    public SulfurSpikeBlock(BlockState blockToGrowOn, BlockBehaviour.Properties properties) {
        super(blockToGrowOn, properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected SoundEvent getLandingSound() {
        return SpeleothemSounds.get("block.sulfur_spike.land");
    }

    @Override
    protected int getMaxGrowthLength() {
        return MAX_GROWING_LENGTH;
    }
}
