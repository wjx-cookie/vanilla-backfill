package vanillabackfill.content.palegarden;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Card creaking_heart, blocks side. Verified against 26.4
 * CreakingHeartBlock.java (196 lines) and CreakingHeartBlock.txt.
 * 1.21.1 signature differences are carried explicitly, never silently:
 *   - updateShape has no ScheduledTickAccess/RandomSource: scheduleTick on
 *     LevelAccessor instead;
 *   - affectNeighborsAfterRemoval does not exist: onRemove + updateNeighbour-
 *     ForOutputSignal (which is exactly what 26.4 Containers helper does);
 *   - getAnalogOutputSignal has no Direction parameter;
 *   - explosion has no ServerExplosion / shouldAffectBlocklikeEntities:
 *     interactsWithBlocks() is the 1.21.1 equivalent;
 *   - preventsBlockDrops() -> Player.isCreative();
 *   - EnvironmentAttributes.CREAKING_ACTIVE -> day-time check (known_diffs).
 */
public final class CreakingHeart extends BaseEntityBlock {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    /** 26.4 BlockStateProperties.CREAKING_HEART_STATE = "creaking_heart_state". */
    public static final EnumProperty<CreakingHeartState> STATE =
            EnumProperty.create("creaking_heart_state", CreakingHeartState.class);
    /** 26.4 BlockStateProperties.NATURAL ("natural"); 1.21.1 has no such
     *  property, built here with the identical id and shape. */
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");

    private static final MapCodec<CreakingHeart> CODEC = simpleCodec(CreakingHeart::new);

    public CreakingHeart(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(STATE, CreakingHeartState.UPROOTED)
                .setValue(NATURAL, false));
    }

    public static void create(Map<String, Block> out) {
        // Blocks.txt [28]: map color COLOR_ORANGE, BASEDRUM, strength 10.0,
        // sound set CREAKING_HEART (1.21.1 has no such SoundType: STONE used,
        // see known_diffs).
        out.put("creaking_heart", new CreakingHeart(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.BASEDRUM)
                .strength(10.0F).sound(SoundType.STONE)));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreakingHeartEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return state.getValue(STATE) != CreakingHeartState.UPROOTED
                ? createTickerHelper(type, PaleGardenBlockEntityTypes.CREAKING_HEART,
                        CreakingHeartEntity::serverTick)
                : null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (Eyeblossom.isActiveAt(level, pos)
                && state.getValue(STATE) != CreakingHeartState.UPROOTED
                && random.nextInt(16) == 0
                && isSurroundedByLogs(level, pos)) {
            level.playLocalSound(pos.getX(), pos.getY(), pos.getZ(),
                    Sounds.get("block.creaking_heart.idle"), SoundSource.BLOCKS,
                    1.0F, 1.0F, false);
        }
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
            LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        level.scheduleTick(pos, this, 1);
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState newState = updateState(state, level, pos);
        if (newState != state) level.setBlockAndUpdate(pos, newState);
    }

    private static BlockState updateState(BlockState state, Level level, BlockPos pos) {
        boolean hasLogs = hasRequiredLogs(state, level, pos);
        boolean disabled = state.getValue(STATE) == CreakingHeartState.UPROOTED;
        return hasLogs && disabled
                ? state.setValue(STATE, Eyeblossom.isActiveAt(level, pos)
                        ? CreakingHeartState.AWAKE : CreakingHeartState.DORMANT)
                : state;
    }

    public static boolean hasRequiredLogs(BlockState state, LevelReader level, BlockPos pos) {
        Direction.Axis axis = state.getValue(AXIS);
        // 26.4 Axis.getDirections() is [getPositive(), getNegative()]:
        // X: EAST,WEST / Y: UP,DOWN / Z: SOUTH,NORTH. 1.21.1 lacks it.
        Direction[] directions = axis == Direction.Axis.X
                ? new Direction[]{Direction.EAST, Direction.WEST}
                : axis == Direction.Axis.Y
                ? new Direction[]{Direction.UP, Direction.DOWN}
                : new Direction[]{Direction.SOUTH, Direction.NORTH};
        for (Direction dir : directions) {
            BlockState neighbour = level.getBlockState(pos.relative(dir));
            // 26.4 getValueOrElse(AXIS, axis); 1.21.1 StateHolder has
            // hasProperty/getValue only -> explicit fallback, same result.
            boolean sameAxis = !neighbour.hasProperty(AXIS) || neighbour.getValue(AXIS) == axis;
            if (!neighbour.is(PaleGardenTags.PALE_OAK_LOGS) || !sameAxis) return false;
        }
        return true;
    }

    private static boolean isSurroundedByLogs(LevelAccessor level, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            if (!level.getBlockState(pos.relative(dir)).is(PaleGardenTags.PALE_OAK_LOGS)) return false;
        }
        return true;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return updateState(this.defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis()),
                context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return RotatedPillarBlock.rotatePillar(state, rotation);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, STATE, NATURAL);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // 26.4 affectNeighborsAfterRemoval -> Containers.updateNeighboursAfterDestroy
        // -> level.updateNeighbourForOutputSignal(pos, state.getBlock()).
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion,
            BiConsumer<ItemStack, BlockPos> onHit) {
        if (level.getBlockEntity(pos) instanceof CreakingHeartEntity heart
                && explosion.interactsWithBlocks()) {
            heart.removeProtector(level.damageSources().explosion(explosion));
            if (explosion.getIndirectSourceEntity() instanceof Player player && explosion.interactsWithBlocks()) {
                tryAwardExperience(player, state, level, pos);
            }
        }
        super.onExplosionHit(state, level, pos, explosion, onHit);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.getBlockEntity(pos) instanceof CreakingHeartEntity heart) {
            heart.removeProtector(player.damageSources().playerAttack(player));
            tryAwardExperience(player, state, level, pos);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static void tryAwardExperience(Player player, BlockState state, Level level, BlockPos pos) {
        // 26.4 !preventsBlockDrops() == !abilities.instabuild == !isCreative().
        if (!player.isCreative() && !player.isSpectator() && state.getValue(NATURAL)
                && level instanceof ServerLevel server) {
            ExperienceOrb.award(server, Vec3.atCenterOf(pos),
                    Mth.nextInt(level.getRandom(), 20, 24));
        }
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(STATE) == CreakingHeartState.UPROOTED) return 0;
        return level.getBlockEntity(pos) instanceof CreakingHeartEntity heart
                ? heart.getAnalogOutputSignal() : 0;
    }
}
