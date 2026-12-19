package vanillabackfill;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * minecraft:firefly_bush, the 26.4 FireflyBushBlock on 1.21.1 vanilla classes.
 *
 * 26.4 extends VegetationBlock (BlockTags.SUPPORTS_VEGETATION), reads the
 * positional environment attribute audio/firefly_bush_sounds, and plays
 * SoundEvents.FIREFLY_BUSH_IDLE / ParticleTypes.FIREFLY. 1.21.1 has none of
 * those registry entries, so the same id-named native types are created in
 * BackfillContent, the attribute is read from the transcribed default table,
 * and the missing client assets are recorded in docs/known_diffs.md.
 */
public final class BackfillFireflyBushBlock extends BushBlock implements BonemealableBlock {

    private static final double FIREFLY_CHANCE_PER_TICK = 0.7;
    private static final double FIREFLY_HORIZONTAL_RANGE = 10.0;
    private static final double FIREFLY_VERTICAL_RANGE = 5.0;
    private static final int FIREFLY_SPAWN_MAX_BRIGHTNESS_LEVEL = 13;
    private static final int FIREFLY_AMBIENT_SOUND_CHANCE_ONE_IN = 30;

    /** 26.4 BlockTags.SUPPORTS_VEGETATION; tag data arrives with the data stage. */
    public static final TagKey<Block> SUPPORTS_VEGETATION =
        TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("supports_vegetation"));

    public static final MapCodec<BackfillFireflyBushBlock> CODEC = simpleCodec(BackfillFireflyBushBlock::new);

    public BackfillFireflyBushBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<BackfillFireflyBushBlock> codec() {
        return CODEC;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).is(SUPPORTS_VEGETATION);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(FIREFLY_AMBIENT_SOUND_CHANCE_ONE_IN) == 0
            && EnvironmentAttributeValues.boolValue("firefly_bush_sounds")
            && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY()) {
            level.playLocalSound(pos, BackfillContent.FIREFLY_BUSH_IDLE, SoundSource.AMBIENT, 1.0F, 1.0F, false);
        }

        if (level.getMaxLocalRawBrightness(pos) <= FIREFLY_SPAWN_MAX_BRIGHTNESS_LEVEL
            && random.nextDouble() <= FIREFLY_CHANCE_PER_TICK) {
            double x = pos.getX() + random.nextDouble() * FIREFLY_HORIZONTAL_RANGE - FIREFLY_HORIZONTAL_RANGE / 2.0;
            double y = pos.getY() + random.nextDouble() * FIREFLY_VERTICAL_RANGE;
            double z = pos.getZ() + random.nextDouble() * FIREFLY_HORIZONTAL_RANGE - FIREFLY_HORIZONTAL_RANGE / 2.0;
            level.addParticle(BackfillContent.FIREFLY, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return BonemealSpread.hasSpreadableNeighbourPos(level, pos, state);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BonemealSpread.spread(level, state, pos);
    }
}
