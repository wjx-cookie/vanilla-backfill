package vanillabackfill.content.speleothem;

import com.google.common.annotations.VisibleForTesting;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Cards icicle and sulfur_spike: 26.4 SpeleothemBlock.txt / .java, method
 *  for method, on 1.21.1 natives. 1.21.1 has no SpeleothemBlock, no
 *  SpeleothemThickness property and no Block.column; its
 *  PointedDripstoneBlock is the near-identical native ancestor of this
 *  system, so every hook (Fallable, onProjectileHit, tick, randomTick,
 *  getMaxHorizontalOffset, getOffset, FallingBlockEntity.fall) is a real
 *  1.21.1 carrier.
 *
 *  The six column shapes are written as the exact 1.21.1 box() equivalents:
 *  column(6,0,16)=box(5,0,5,11,16,11) etc., identical to the shapes
 *  1.21.1 PointedDripstoneBlock already uses. Constants, probabilities,
 *  search lengths and the 1.0/40 damage pair are the exact 26.4 values.
 *
 *  Differences explicitly carried (docs/known_diffs.md):
 *  - 26.4 8-arg updateShape(ScheduledTickAccess) -> 1.21.1 6-arg
 *    updateShape(LevelAccessor), which owns the same getBlockTicks().
 *  - 26.4 fallOnDamage(...double) -> 1.21.1 fallOn(...float); the 26.4
 *    +2.5 / 2.0F stalagmite damage is kept.
 *  - 26.4 onBrokenAfterFall uses levelEvent(1055/1052, pos, 0), ids the
 *    1.21.1 client does not map; we play the exact 26.4 SoundEvent instead.
 *  - 26.4 Projectile.mayBreak(ServerLevel, BlockPos) -> 1.21.1
 *    mayBreak(Level). */
public abstract class SpeleothemBlock extends Block implements SimpleWaterloggedBlock, Fallable {
    public static final DirectionProperty TIP_DIRECTION = BlockStateProperties.VERTICAL_DIRECTION;
    public static final EnumProperty<SpeleothemThickness> THICKNESS =
            EnumProperty.create("thickness", SpeleothemThickness.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** 26.4 BlockTags.SPELEOTHEMS; the injected tag lists icicle,
     *  pointed_dripstone and sulfur_spike. */
    public static final TagKey<Block> SPELEOTHEMS =
            TagKey.create(Registries.BLOCK, vanillabackfill.content.Speleothems.vanilla("speleothems"));

    private static final int DELAY_BEFORE_FALLING = 2;
    private static final double MIN_TRIDENT_VELOCITY_TO_BREAK_SPELEOTHEM = 0.6;
    private static final float STALACTITE_DAMAGE_PER_FALL_DISTANCE_AND_SIZE = 1.0F;
    private static final int STALACTITE_MAX_DAMAGE = 40;
    private static final int MAX_STALACTITE_HEIGHT_FOR_DAMAGE_CALCULATION = 6;
    private static final VoxelShape SHAPE_TIP_MERGE = Block.box(5.0, 0.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape SHAPE_TIP_UP = Block.box(5.0, 0.0, 5.0, 11.0, 11.0, 11.0);
    private static final VoxelShape SHAPE_TIP_DOWN = Block.box(5.0, 5.0, 5.0, 11.0, 16.0, 11.0);
    private static final VoxelShape SHAPE_FRUSTUM = Block.box(4.0, 0.0, 4.0, 12.0, 16.0, 12.0);
    private static final VoxelShape SHAPE_MIDDLE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);
    private static final VoxelShape SHAPE_BASE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    private static final double STALACTITE_DRIP_START_PIXEL = SHAPE_TIP_DOWN.min(Direction.Axis.Y);
    private static final float MAX_HORIZONTAL_OFFSET = (float) SHAPE_BASE.min(Direction.Axis.X);
    private static final float GROWTH_PROBABILITY_PER_RANDOM_TICK = 0.011377778F;
    private static final int MAX_GROWTH_LENGTH = 7;
    private static final int MAX_STALAGMITE_SEARCH_RANGE_WHEN_GROWING = 10;
    private static final float STALAGMITE_FALL_DISTANCE_OFFSET = 2.5F;
    private static final float STALAGMITE_FALL_DAMAGE_MODIFIER = 2.0F;

    protected final BlockState blockToGrowOn;

    public SpeleothemBlock(BlockState blockToGrowOn, BlockBehaviour.Properties properties) {
        super(properties);
        this.blockToGrowOn = blockToGrowOn;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(TIP_DIRECTION, Direction.UP)
                .setValue(THICKNESS, SpeleothemThickness.TIP)
                .setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TIP_DIRECTION, THICKNESS, WATERLOGGED);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return this.isValidSpeleothemPlacement(level, pos, state.getValue(TIP_DIRECTION));
    }

    /** 26.4's 8-arg form lowered to the 1.21.1 6-arg carrier. */
    @Override
    protected BlockState updateShape(BlockState state, Direction directionToNeighbour,
            BlockState neighbourState, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        if (directionToNeighbour != Direction.UP && directionToNeighbour != Direction.DOWN) {
            return state;
        }

        Direction tipDirection = state.getValue(TIP_DIRECTION);
        if (tipDirection == Direction.DOWN && level.getBlockTicks().hasScheduledTick(pos, this)) {
            return state;
        }

        if (directionToNeighbour == tipDirection.getOpposite() && !this.canSurvive(state, level, pos)) {
            level.scheduleTick(pos, this, tipDirection == Direction.DOWN ? DELAY_BEFORE_FALLING : 1);
            return state;
        }

        boolean mergeOpposingTips = state.getValue(THICKNESS) == SpeleothemThickness.TIP_MERGE;
        SpeleothemThickness newThickness = this.calculateSpeleothemThickness(level, pos, tipDirection, mergeOpposingTips);
        return state.setValue(THICKNESS, newThickness);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        LevelAccessor level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction defaultTipDirection = context.getNearestLookingVerticalDirection().getOpposite();
        Direction tipDirection = this.calculateTipDirection(level, pos, defaultTipDirection);
        if (tipDirection == null) {
            return null;
        }

        boolean mergeOpposingTips = !context.isSecondaryUseActive();
        SpeleothemThickness thickness = this.calculateSpeleothemThickness(level, pos, tipDirection, mergeOpposingTips);
        return this.defaultBlockState()
                .setValue(TIP_DIRECTION, tipDirection)
                .setValue(THICKNESS, thickness)
                .setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
    }

    private @Nullable Direction calculateTipDirection(LevelReader level, BlockPos pos, Direction defaultTipDirection) {
        if (this.isValidSpeleothemPlacement(level, pos, defaultTipDirection)) {
            return defaultTipDirection;
        }
        if (!this.isValidSpeleothemPlacement(level, pos, defaultTipDirection.getOpposite())) {
            return null;
        }
        return defaultTipDirection.getOpposite();
    }

    private SpeleothemThickness calculateSpeleothemThickness(
            LevelReader level, BlockPos pos, Direction tipDirection, boolean mergeOpposingTips) {
        Direction baseDirection = tipDirection.getOpposite();
        BlockState inFrontState = level.getBlockState(pos.relative(tipDirection));
        if (isSpeleothemWithDirection(inFrontState, baseDirection) && inFrontState.is(this)) {
            return !mergeOpposingTips && inFrontState.getValue(THICKNESS) != SpeleothemThickness.TIP_MERGE
                    ? SpeleothemThickness.TIP : SpeleothemThickness.TIP_MERGE;
        }
        if (!isSpeleothemWithDirection(inFrontState, tipDirection)) {
            return SpeleothemThickness.TIP;
        }
        SpeleothemThickness inFrontThickness = inFrontState.getValue(THICKNESS);
        if (inFrontThickness != SpeleothemThickness.TIP && inFrontThickness != SpeleothemThickness.TIP_MERGE) {
            BlockState behindState = level.getBlockState(pos.relative(baseDirection));
            return !isSpeleothemWithDirection(behindState, tipDirection)
                    ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE;
        }
        return SpeleothemThickness.FRUSTUM;
    }

    private boolean isValidSpeleothemPlacement(LevelReader level, BlockPos pos, Direction tipDirection) {
        BlockPos behindPos = pos.relative(tipDirection.getOpposite());
        BlockState behindState = level.getBlockState(behindPos);
        return behindState.isFaceSturdy(level, behindPos, tipDirection)
                || isSpeleothemWithDirection(behindState, tipDirection) && behindState.is(this);
    }

    private static boolean isSpeleothemWithDirection(BlockState state, Direction tipDirection) {
        return state.is(SPELEOTHEMS) && state.getBlock() instanceof SpeleothemBlock
                && state.getValue(TIP_DIRECTION) == tipDirection;
    }

    @Override
    protected void onProjectileHit(Level level, BlockState state, BlockHitResult blockHit, Projectile projectile) {
        if (!level.isClientSide()) {
            BlockPos pos = blockHit.getBlockPos();
            if (projectile.mayInteract(level, pos)
                    && projectile.mayBreak(level)
                    && projectile instanceof ThrownTrident
                    && projectile.getDeltaMovement().length() > MIN_TRIDENT_VELOCITY_TO_BREAK_SPELEOTHEM) {
                level.destroyBlock(pos, true);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isStalagmite(state) && !this.canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        } else {
            spawnFallingStalactite(state, level, pos);
        }
    }

    protected static void spawnFallingStalactite(BlockState state, ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos fallPos = pos.mutable();
        BlockState fallState = state;
        while (isStalactite(fallState)) {
            FallingBlockEntity entity = FallingBlockEntity.fall(level, fallPos, fallState);
            if (isTip(fallState, true)) {
                int size = Math.max(1 + pos.getY() - fallPos.getY(), MAX_STALACTITE_HEIGHT_FOR_DAMAGE_CALCULATION);
                float damagePerFallDistance = STALACTITE_DAMAGE_PER_FALL_DISTANCE_AND_SIZE * size;
                entity.setHurtsEntities(damagePerFallDistance, STALACTITE_MAX_DAMAGE);
                break;
            }
            fallPos.move(Direction.DOWN);
            fallState = level.getBlockState(fallPos);
        }
    }

    protected static boolean isStalagmite(BlockState state) {
        return isSpeleothemWithDirection(state, Direction.UP);
    }

    protected static boolean isStalactite(BlockState state) {
        return isSpeleothemWithDirection(state, Direction.DOWN);
    }

    protected static boolean isTip(BlockState state, boolean includeMergedTip) {
        if (state.is(SPELEOTHEMS) && state.getBlock() instanceof SpeleothemBlock) {
            SpeleothemThickness thickness = state.getValue(THICKNESS);
            return thickness == SpeleothemThickness.TIP
                    || includeMergedTip && thickness == SpeleothemThickness.TIP_MERGE;
        }
        return false;
    }

    /** 26.4 levelEvent(1055 / 1052) has no 1.21.1 client mapping; play the
     *  exact 26.4 SoundEvent instead of a lookalike. */
    @Override
    public void onBrokenAfterFall(Level level, BlockPos pos, FallingBlockEntity entity) {
        if (!entity.isSilent()) {
            level.playSound(null, pos, this.getLandingSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    protected abstract SoundEvent getLandingSound();

    @Override
    public DamageSource getFallDamageSource(Entity entity) {
        return entity.damageSources().fallingStalactite(entity);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape;
        switch (state.getValue(THICKNESS)) {
            case TIP_MERGE: shape = SHAPE_TIP_MERGE; break;
            case TIP: shape = state.getValue(TIP_DIRECTION) == Direction.DOWN ? SHAPE_TIP_DOWN : SHAPE_TIP_UP; break;
            case FRUSTUM: shape = SHAPE_FRUSTUM; break;
            case MIDDLE: shape = SHAPE_MIDDLE; break;
            default: shape = SHAPE_BASE; break;
        }
        Vec3 offset = state.getOffset(level, pos);
        return shape.move(offset.x, 0.0, offset.z);
    }

    @Override
    protected boolean isCollisionShapeFullBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    @Override
    protected float getMaxHorizontalOffset() {
        return MAX_HORIZONTAL_OFFSET;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < GROWTH_PROBABILITY_PER_RANDOM_TICK && isStalactiteStartPos(state, level, pos)) {
            this.growStalactiteOrStalagmiteIfPossible(state, level, pos, random);
        }
    }

    protected static boolean isStalactiteStartPos(BlockState state, LevelReader level, BlockPos pos) {
        return isStalactite(state) && !level.getBlockState(pos.above()).is(state.getBlock());
    }

    protected static boolean isStalagmiteStartPos(BlockState state, LevelReader level, BlockPos pos) {
        return isStalagmite(state) && !level.getBlockState(pos.below()).is(state.getBlock());
    }

    @VisibleForTesting
    public void growStalactiteOrStalagmiteIfPossible(
            BlockState stalactiteStartState, ServerLevel level, BlockPos stalactiteStartPos, RandomSource random) {
        if (this.canGrow(level, stalactiteStartPos)) {
            BlockPos stalactiteTipPos = findTip(stalactiteStartState, level, stalactiteStartPos, this.getMaxGrowthLength(), false);
            if (stalactiteTipPos != null) {
                BlockState stalactiteTipState = level.getBlockState(stalactiteTipPos);
                if (isFreeHangingStalactite(stalactiteTipState) && this.canTipGrow(stalactiteTipState, level, stalactiteTipPos)) {
                    List<Direction> naturalGrowthDirections = this.getNaturalGrowthDirections();
                    Direction growthDirection = naturalGrowthDirections.isEmpty()
                            ? null : naturalGrowthDirections.get(random.nextInt(naturalGrowthDirections.size()));
                    if (growthDirection == Direction.DOWN) {
                        this.grow(level, stalactiteTipPos, Direction.DOWN);
                    } else if (growthDirection == Direction.UP) {
                        this.growStalagmiteBelow(level, stalactiteTipPos);
                    }
                }
            }
        }
    }

    protected List<Direction> getNaturalGrowthDirections() {
        // 26.4's getPossibleValues() is a List; 1.21.1 returns Collection.
        return List.copyOf(TIP_DIRECTION.getPossibleValues());
    }

    protected boolean canGrow(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(this.blockToGrowOn.getBlock());
    }

    protected static @Nullable BlockPos findTip(
            BlockState speleothemState, LevelAccessor level, BlockPos speleothemPos, int maxSearchLength, boolean includeMergedTip) {
        if (isTip(speleothemState, includeMergedTip)) {
            return speleothemPos;
        }
        Direction searchDirection = speleothemState.getValue(TIP_DIRECTION);
        BiPredicate<BlockPos, BlockState> pathPredicate = (pos, state) -> state.is(speleothemState.getBlock())
                && state.getValue(TIP_DIRECTION) == searchDirection;
        return findBlockVertical(level, speleothemPos, searchDirection.getAxisDirection(), pathPredicate,
                speleothem -> isTip(speleothem, includeMergedTip), maxSearchLength).orElse(null);
    }

    protected static Optional<BlockPos> findBlockVertical(
            LevelAccessor level, BlockPos pos, Direction.AxisDirection axisDirection,
            BiPredicate<BlockPos, BlockState> pathPredicate, Predicate<BlockState> targetPredicate, int maxSteps) {
        Direction direction = Direction.get(axisDirection, Direction.Axis.Y);
        BlockPos.MutableBlockPos mutablePos = pos.mutable();
        for (int i = 1; i < maxSteps; i++) {
            mutablePos.move(direction);
            BlockState state = level.getBlockState(mutablePos);
            if (targetPredicate.test(state)) {
                return Optional.of(mutablePos.immutable());
            }
            if (level.isOutsideBuildHeight(mutablePos.getY()) || !pathPredicate.test(mutablePos, state)) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private boolean canTipGrow(BlockState tipState, ServerLevel level, BlockPos tipPos) {
        Direction growDirection = tipState.getValue(TIP_DIRECTION);
        BlockPos growPos = tipPos.relative(growDirection);
        BlockState stateAtGrowPos = level.getBlockState(growPos);
        if (!stateAtGrowPos.getFluidState().isEmpty()) {
            return false;
        }
        return stateAtGrowPos.isAir() || this.isUnmergedTipWithDirection(stateAtGrowPos, growDirection.getOpposite());
    }

    private boolean isUnmergedTipWithDirection(BlockState state, Direction tipDirection) {
        return isTip(state, false) && state.getValue(TIP_DIRECTION) == tipDirection && state.is(this);
    }

    private void grow(ServerLevel level, BlockPos growFromPos, Direction growToDirection) {
        BlockPos targetPos = growFromPos.relative(growToDirection);
        BlockState existingStateAtTargetPos = level.getBlockState(targetPos);
        if (this.isUnmergedTipWithDirection(existingStateAtTargetPos, growToDirection.getOpposite()) && this.shouldMergeTips()) {
            this.createMergedTips(existingStateAtTargetPos, level, targetPos);
        } else if (existingStateAtTargetPos.isAir() || existingStateAtTargetPos.is(Blocks.WATER)) {
            this.createSpeleothem(level, targetPos, growToDirection, SpeleothemThickness.TIP);
        }
    }

    protected boolean shouldMergeTips() {
        return true;
    }

    private void createSpeleothem(LevelAccessor level, BlockPos pos, Direction direction, SpeleothemThickness thickness) {
        BlockState state = this.defaultBlockState()
                .setValue(TIP_DIRECTION, direction)
                .setValue(THICKNESS, thickness)
                .setValue(WATERLOGGED, level.getFluidState(pos).isSourceOfType(Fluids.WATER));
        // 26.4 setBlockAndUpdate == 1.21.1 setBlock(pos, state, 3)
        level.setBlock(pos, state, 3);
    }

    private void createMergedTips(BlockState tipState, LevelAccessor level, BlockPos tipPos) {
        BlockPos stalactitePos;
        BlockPos stalagmitePos;
        if (tipState.getValue(TIP_DIRECTION) == Direction.UP) {
            stalagmitePos = tipPos;
            stalactitePos = tipPos.above();
        } else {
            stalactitePos = tipPos;
            stalagmitePos = tipPos.below();
        }
        this.createSpeleothem(level, stalactitePos, Direction.DOWN, SpeleothemThickness.TIP_MERGE);
        this.createSpeleothem(level, stalagmitePos, Direction.UP, SpeleothemThickness.TIP_MERGE);
    }

    private void growStalagmiteBelow(ServerLevel level, BlockPos posAboveStalagmite) {
        BlockPos.MutableBlockPos pos = posAboveStalagmite.mutable();
        for (int i = 0; i < MAX_STALAGMITE_SEARCH_RANGE_WHEN_GROWING; i++) {
            pos.move(Direction.DOWN);
            BlockState state = level.getBlockState(pos);
            if (!state.getFluidState().isEmpty()) {
                return;
            }
            if (this.isUnmergedTipWithDirection(state, Direction.UP) && this.canTipGrow(state, level, pos)) {
                this.grow(level, pos, Direction.UP);
                return;
            }
            if (this.isValidSpeleothemPlacement(level, pos, Direction.UP) && !level.isWaterAt(pos.below())) {
                this.grow(level, pos.below(), Direction.UP);
                return;
            }
            if (this.blocksStalagmiteScan(level, pos, state)) {
                return;
            }
        }
    }

    protected boolean blocksStalagmiteScan(LevelReader level, BlockPos pos, BlockState state) {
        return false;
    }

    protected static boolean isFreeHangingStalactite(BlockState state) {
        return isStalactite(state) && state.getValue(THICKNESS) == SpeleothemThickness.TIP
                && !state.getValue(WATERLOGGED);
    }

    protected int getMaxGrowthLength() {
        return MAX_GROWTH_LENGTH;
    }

    protected void spawnDripParticle(Level level, BlockPos stalactiteTipPos, BlockState stalactiteTipState,
            BlockPos posAbove, @Nullable Fluid fluidAbove) {
        ParticleOptions dripParticle = this.getDripParticle(level, fluidAbove, posAbove);
        if (dripParticle != null) {
            Vec3 offset = stalactiteTipState.getOffset(level, stalactiteTipPos);
            double pixelSize = 0.0625;
            double x = stalactiteTipPos.getX() + 0.5 + offset.x;
            double y = stalactiteTipPos.getY() + STALACTITE_DRIP_START_PIXEL - 0.0625;
            double z = stalactiteTipPos.getZ() + 0.5 + offset.z;
            level.addParticle(dripParticle, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    protected @Nullable ParticleOptions getDripParticle(Level level, @Nullable Fluid fluidAbove, BlockPos posAbove) {
        return null;
    }

    /** 26.4 IcicleBlock.fallOn -> super.fallOnDamage. 1.21.1 has no
     *  fallOnDamage; fallOn is the native carrier of the same logic. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (state.getValue(TIP_DIRECTION) == Direction.UP && state.getValue(THICKNESS) == SpeleothemThickness.TIP) {
            entity.causeFallDamage(fallDistance + STALAGMITE_FALL_DISTANCE_OFFSET,
                    STALAGMITE_FALL_DAMAGE_MODIFIER, level.damageSources().stalagmite());
        } else {
            super.fallOn(level, state, pos, entity, fallDistance);
        }
    }
}
