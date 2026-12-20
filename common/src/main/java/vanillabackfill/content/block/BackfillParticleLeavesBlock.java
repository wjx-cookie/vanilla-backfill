package vanillabackfill.content.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.ParticleUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 26.4 UntintedParticleLeavesBlock/FallingParticlesLeavesBlock carried by the
 * 1.21.1 LeavesBlock. The falling-particle logic is reproduced exactly from
 * 26.4 (nextFloat() < chance, free face below, spawnParticleBelow); the 26.4
 * ambient-leaves sound player has no 1.21.1 carrier and is left documented.
 */
public class BackfillParticleLeavesBlock extends LeavesBlock {
    private final float chance;
    private final ParticleOptions particle;

    public BackfillParticleLeavesBlock(float chance, ParticleOptions particle, BlockBehaviour.Properties properties) {
        super(properties);
        this.chance = chance;
        this.particle = particle;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (random.nextFloat() < this.chance && !Block.isFaceFull(belowState.getCollisionShape(level, below), Direction.UP)) {
            ParticleUtils.spawnParticleBelow(level, pos, random, this.particle);
        }
    }
}
