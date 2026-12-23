package vanillabackfill.content.poplar;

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

/** Card poplar_leaf_particles: 1.21.1 carrier for 26.4's
 *  UntintedParticleLeavesBlock -> FallingParticlesLeavesBlock chain.
 *
 *  26.4 Blocks.java:735-764 registers three UntintedParticleLeavesBlock
 *  values with leafParticleChance 0.01F and their own particle option.
 *  FallingParticlesLeavesBlock.animateTick calls
 *  makeFallingLeavesParticles: below = pos.below(), state = level.getState,
 *  if (random.nextFloat() >= chance) return,
 *  if (!isFaceFull(state.getCollisionShape(level, below), Direction.UP)) return,
 *  then spawnFallingLeavesParticle ->
 *  ParticleUtils.spawnParticleBelow(level, pos, random, leafParticle)
 *  (verified against pinned 26.4 bytecode).
 *
 *  1.21.1 has LeavesBlock.animateTick, ParticleUtils.spawnParticleBelow and
 *  Block.isFaceFull as native carriers; only the leaf particle / chance
 *  fields are mod-owned. The 26.4 ambient sound player
 *  (AmbientLeavesBlockSoundPlayer.of(POPLAR_LEAVES_AMBIENT,
 *  REQUIRED_FOR_POPLAR_LEAF_AMBIENCE)) has no 1.21.1 carrier and is an
 *  explicit gap in docs/known_diffs.md. */
public final class PoplarLeavesBlock extends LeavesBlock {
    private final float leafParticleChance;
    private final ParticleOptions leafParticle;

    public PoplarLeavesBlock(float chance, ParticleOptions particle,
                             BlockBehaviour.Properties properties) {
        super(properties);
        this.leafParticleChance = chance;
        this.leafParticle = particle;
    }

    public float leafParticleChance() { return this.leafParticleChance; }
    public ParticleOptions leafParticle() { return this.leafParticle; }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        BlockPos below = pos.below();
        BlockState belowState = level.getBlockState(below);
        if (random.nextFloat() >= this.leafParticleChance) return;
        if (!Block.isFaceFull(belowState.getCollisionShape(level, below), Direction.UP)) return;
        ParticleUtils.spawnParticleBelow(level, pos, random, this.leafParticle);
    }
}
