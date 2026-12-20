package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Card firefly_bush: 26.4 FireflyBushBlock (57 lines), line for line where
 * 1.21.1 has the primitives. Constants: FIREFLY_CHANCE_PER_TICK=0.7,
 * HORIZONTAL_RANGE=10.0, VERTICAL_RANGE=5.0, MAX_BRIGHTNESS=13,
 * AMBIENT_SOUND_ONE_IN=30.
 *
 * animateTick consumes the RandomSource in 26.4's exact order:
 *   nextInt(30) [sound gate] -> (attribute + heightmap only on hit)
 *   -> nextDouble() [particle gate] -> if hit, 3x nextDouble() for x/y/z.
 * The firefly particle has all-zero velocity in addParticle, exactly as the
 * 26.4 source (the client-side provider supplies its own motion).
 */
public final class FireflyBush extends net.minecraft.world.level.block.BushBlock implements BonemealableBlock {

    public static final MapCodec<FireflyBush> CODEC = simpleCodec(FireflyBush::new);
    private static final double FIREFLY_CHANCE_PER_TICK = 0.7;
    private static final double FIREFLY_HORIZONTAL_RANGE = 10.0;
    private static final double FIREFLY_VERTICAL_RANGE = 5.0;
    private static final int FIREFLY_SPAWN_MAX_BRIGHTNESS_LEVEL = 13;
    private static final int FIREFLY_AMBIENT_SOUND_CHANCE_ONE_IN = 30;

    public FireflyBush(BlockBehaviour.Properties properties) { super(properties); }
    @Override public MapCodec<FireflyBush> codec() { return CODEC; }

    @Override
    protected boolean mayPlaceOn(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return state.is(VegetationTags.SUPPORTS_VEGETATION);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(FIREFLY_AMBIENT_SOUND_CHANCE_ONE_IN) == 0
                && FireflyEnvironment.fireflyBushSounds(level, pos)
                && level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) <= pos.getY()) {
            level.playLocalSound(pos, VegetationSounds.get("block.firefly_bush.idle"),
                    SoundSource.AMBIENT, 1.0F, 1.0F, false);
        }

        if (level.getMaxLocalRawBrightness(pos) <= FIREFLY_SPAWN_MAX_BRIGHTNESS_LEVEL
                && random.nextDouble() <= FIREFLY_CHANCE_PER_TICK) {
            double x = pos.getX() + random.nextDouble() * FIREFLY_HORIZONTAL_RANGE - 5.0;
            double y = pos.getY() + random.nextDouble() * FIREFLY_VERTICAL_RANGE;
            double z = pos.getZ() + random.nextDouble() * FIREFLY_HORIZONTAL_RANGE - 5.0;
            level.addParticle(VegetationParticles.FIREFLY, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return BonemealSpread.hasSpreadableNeighbourPos(level, pos, state);
    }
    @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        BonemealSpread.findSpreadableNeighbourPos(level, pos, state)
                .ifPresent(target -> level.setBlockAndUpdate(target, this.defaultBlockState()));
    }

    public static FireflyBush create() {
        return new FireflyBush(BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.PLANT)
                .ignitedByLava()
                .lightLevel(s -> 2)
                .noCollission()
                .instabreak()
                .sound(SoundType.SWEET_BERRY_BUSH)
                .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY));
    }
}
