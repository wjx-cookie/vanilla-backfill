package vanillabackfill.content.ghasts;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Card dried_ghast. Line-for-line against 26.4 DriedGhastBlock.java (200 lines)
 * and DriedGhastBlock.txt.
 *
 * 26.4 uses BlockStateProperties.DRIED_GHAST_HYDRATION_LEVELS, whose
 * serialized name is "hydration" (0..3), NOT the "hydration_level" the card
 * says. The source is authoritative; known_diffs.md records the correction.
 *
 * 1.21.1 signature differences, each verified against 1.21.1 sources:
 *  - Block.column(10,10,0,10) -> Block.box(3,0,3,13,10,13) (exact algebra);
 *  - updateShape has no ScheduledTickAccess / RandomSource: scheduleTick on
 *    LevelAccessor instead;
 *  - playSound(null, pos, event, source) 4-arg -> 6-arg with 1.0F/1.0F;
 *  - Fluids.WATER.getSource() -> getSource(false);
 *  - Direction.getYRot(direction) static -> direction.toYRot();
 *  - EntityTypes.HAPPY_GHAST.create(level, BREEDING) -> create(level);
 *  - snapTo(x,y,z,yRot,xRot) -> moveTo(x,y,z,yRot,xRot).
 */
public final class DriedGhast extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
    public static final int MAX_HYDRATION_LEVEL = 3;
    public static final IntegerProperty HYDRATION_LEVEL = IntegerProperty.create("hydration", 0, 3);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final int HYDRATION_TICK_DELAY = 5000;
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 10.0, 13.0);

    /** 26.4 BlockTags.TRIGGERS_AMBIENT_DRIED_GHAST_BLOCK_SOUNDS
     *  (soul_sand, soul_soil); the tag is injected by the asset layer. */
    public static final TagKey<Block> TRIGGERS_AMBIENT_DRIED_GHAST_BLOCK_SOUNDS =
            TagKey.create(Registries.BLOCK,
                    vanillabackfill.content.Ghasts.vanilla("triggers_ambient_dried_ghast_block_sounds"));

    private static final MapCodec<DriedGhast> CODEC = simpleCodec(DriedGhast::new);

    public DriedGhast(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HYDRATION_LEVEL, 0)
                .setValue(WATERLOGGED, false));
    }

    @Override protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HYDRATION_LEVEL, WATERLOGGED);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbourState, level, pos, neighbourPos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public int getHydrationLevel(BlockState state) {
        return state.getValue(HYDRATION_LEVEL);
    }

    private boolean isReadyToSpawn(BlockState state) {
        return this.getHydrationLevel(state) == MAX_HYDRATION_LEVEL;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        if (state.getValue(WATERLOGGED)) {
            this.tickWaterlogged(state, level, position, random);
        } else {
            int hydrationLevel = this.getHydrationLevel(state);
            if (hydrationLevel > 0) {
                level.setBlock(position, state.setValue(HYDRATION_LEVEL, hydrationLevel - 1), 2);
                level.gameEvent(GameEvent.BLOCK_CHANGE, position, GameEvent.Context.of(state));
            }
        }
    }

    private void tickWaterlogged(BlockState state, ServerLevel level, BlockPos position, RandomSource random) {
        if (!this.isReadyToSpawn(state)) {
            level.playSound((Player) null, position,
                    GhastsSounds.get("block.dried_ghast.transition"), SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlock(position, state.setValue(HYDRATION_LEVEL, this.getHydrationLevel(state) + 1), 2);
            level.gameEvent(GameEvent.BLOCK_CHANGE, position, GameEvent.Context.of(state));
        } else {
            this.spawnGhastling(level, position, state);
        }
    }

    private void spawnGhastling(ServerLevel level, BlockPos position, BlockState state) {
        level.removeBlock(position, false);
        HappyGhast ghastling = GhastsEntityTypes.HAPPY_GHAST.create(level);
        if (ghastling != null) {
            Vec3 spawnAt = Vec3.atBottomCenterOf(position);
            ghastling.setBaby(true);
            float blockRotation = state.getValue(FACING).toYRot();
            ghastling.setYHeadRot(blockRotation);
            ghastling.moveTo(spawnAt.x(), spawnAt.y(), spawnAt.z(), blockRotation, 0.0F);
            level.addFreshEntity(ghastling);
            level.playSound((Player) null, ghastling,
                    GhastsSounds.get("entity.ghastling.spawn"), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        if (!state.getValue(WATERLOGGED)) {
            if (random.nextInt(40) == 0
                    && level.getBlockState(pos.below()).is(TRIGGERS_AMBIENT_DRIED_GHAST_BLOCK_SOUNDS)) {
                level.playLocalSound(x, y, z, GhastsSounds.get("block.dried_ghast.ambient"),
                        SoundSource.BLOCKS, 1.0F, 1.0F, false);
            }
            if (random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.WHITE_SMOKE, x, y, z, 0.0, 0.02, 0.0);
            }
        } else {
            if (random.nextInt(40) == 0) {
                level.playLocalSound(x, y, z, GhastsSounds.get("block.dried_ghast.ambient_water"),
                        SoundSource.BLOCKS, 1.0F, 1.0F, false);
            }
            if (random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.HAPPY_VILLAGER,
                        x + (random.nextFloat() * 2.0F - 1.0F) / 3.0F,
                        y + 0.4,
                        z + (random.nextFloat() * 2.0F - 1.0F) / 3.0F,
                        0.0, random.nextFloat(), 0.0);
            }
        }
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if ((state.getValue(WATERLOGGED) || state.getValue(HYDRATION_LEVEL) > 0)
                && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, HYDRATION_TICK_DELAY);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 26.4 UseOnContext.getClickedFluidState() is exactly
        // getLevel().getFluidState(getClickedPos()); 1.21.1 lacks the helper.
        FluidState replacedFluidState = context.getLevel().getFluidState(context.getClickedPos());
        boolean isWaterSource = replacedFluidState.isSourceOfType(Fluids.WATER);
        return super.getStateForPlacement(context)
                .setValue(WATERLOGGED, isWaterSource)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!state.getValue(WATERLOGGED) && fluidState.isSourceOfType(Fluids.WATER)) {
            if (!level.isClientSide()) {
                // 26.4 setBlockAndUpdate == setBlock(pos, state, 3);
                // 1.21.1 LevelWriter has setBlock(BlockPos, BlockState, int),
                // Block.UPDATE_ALL == 3 (UPDATE_NEIGHBORS | UPDATE_CLIENTS).
                level.setBlock(pos, state.setValue(WATERLOGGED, true), 3);
                level.scheduleTick(pos, fluidState.getType(), fluidState.getType().getTickDelay(level));
                level.playSound((Player) null, pos, GhastsSounds.get("block.dried_ghast.place_in_water"),
                        SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return true;
        }
        return false;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity by,
                            ItemStack itemStack) {
        super.setPlacedBy(level, pos, state, by, itemStack);
        level.playSound((Player) null, pos,
                GhastsSounds.get(state.getValue(WATERLOGGED)
                        ? "block.dried_ghast.place_in_water" : "block.dried_ghast.place"),
                SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
