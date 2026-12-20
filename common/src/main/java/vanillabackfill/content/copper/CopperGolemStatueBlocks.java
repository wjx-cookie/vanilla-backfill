package vanillabackfill.content.copper;

import com.mojang.datafixers.types.Type;
import com.mojang.serialization.MapCodec;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BackfillBlockEntityBuilders;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Card copper_golem_statue, step 3 of the copper age group.
 *
 *  26.4 Blocks.java:5208-5219 registers COPPER_GOLEM_STATUE as a
 *  WeatheringCopperCollection: 4 WeatheringCopperGolemStatueBlock (unwaxed)
 *  + 4 CopperGolemStatueBlock (waxed). 26.4 CopperGolemStatueBlock.java
 *  (197 lines) is the source for every rule below.
 *
 *  1.21.1 differences carried explicitly (same shape as creaking_heart):
 *    - no Block.column -> box(3,0,3,13,14,13), algebraically identical to
 *      column(10.0, 0.0, 14.0);
 *    - no BlockStateProperties.COPPER_GOLEM_POSE -> EnumProperty.create
 *      with the exact same id "copper_golem_pose" and the same 4 poses;
 *    - useItemOn returns ItemInteractionResult (26.4: InteractionResult);
 *    - no shouldChangedStateKeepBlockEntity / affectNeighborsAfterRemoval;
 *      the latter maps to onRemove + updateNeighbourForOutputSignal;
 *    - getAnalogOutputSignal has no Direction parameter;
 *    - no ScheduledTickAccess/RandomSource updateShape -> 6-arg form;
 *    - no SoundEvents.COPPER_GOLEM_BECOME_STATUE -> exact 26.4 id registered
 *      by CopperSounds, never a 1.21.1 lookalike;
 *    - no BlockSoundSets.COPPER_GOLEM_STATUE / PushReaction.POPPED ->
 *      SoundType.COPPER / DESTROY (documented in known_diffs.md). */
public final class CopperGolemStatueBlocks {
    public static final TagKey<Block> COPPER_GOLEM_STATUES = TagKey.create(
            Registries.BLOCK, vanillabackfill.content.CopperAge.vanilla("copper_golem_statues"));

    public static BlockEntityType<CopperGolemStatueEntity> STATUE_ENTITY;
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private CopperGolemStatueBlocks() {}

    /** 26.4 CopperGolemStatueBlock.Pose: STANDING/SITTING/RUNNING/STAR,
     *  ByIdMap.continuous with ZERO out-of-bounds, getNextPose wraps. */
    public enum Pose implements StringRepresentable {
        STANDING("standing"), SITTING("sitting"), RUNNING("running"), STAR("star");
        private final String name;
        Pose(String name) { this.name = name; }
        @Override public String getSerializedName() { return this.name; }
        public Pose getNextPose() {
            Pose[] values = values();
            int next = this.ordinal() + 1;
            return next < values.length ? values[next] : values[0];
        }
    }

    /** 26.4 CopperGolemStatueBlock (waxed variant). */
    public static class CopperGolemStatueBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
        public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
        public static final EnumProperty<Pose> POSE =
                EnumProperty.create("copper_golem_pose", CopperGolemStatueBlocks.Pose.class);
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        /** 26.4 Block.column(10.0, 0.0, 14.0). */
        private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);
        private static final MapCodec<CopperGolemStatueBlock> CODEC =
                simpleCodec(p -> new CopperGolemStatueBlock(WeatheringCopper.WeatherState.UNAFFECTED, p));

        private final WeatheringCopper.WeatherState weatheringState;

        public CopperGolemStatueBlock(WeatheringCopper.WeatherState weatheringState,
                                     BlockBehaviour.Properties properties) {
            super(properties);
            this.weatheringState = weatheringState;
            this.registerDefaultState(this.stateDefinition.any()
                    .setValue(FACING, Direction.NORTH)
                    .setValue(POSE, Pose.STANDING)
                    .setValue(WATERLOGGED, false));
        }

        public WeatheringCopper.WeatherState getWeatheringState() { return this.weatheringState; }
        public boolean isWaxed() { return true; }

        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(FACING, POSE, WATERLOGGED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return this.defaultBlockState()
                    .setValue(FACING, context.getHorizontalDirection().getOpposite())
                    .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos())
                            .isSourceOfType(Fluids.WATER));
        }

        @Override
        protected BlockState rotate(BlockState state, Rotation rotation) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }

        @Override
        protected BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        /** 26.4 useItemOn: axes -> PASS; otherwise advance pose, play the
         *  become-statue sound and fire BLOCK_CHANGE. */
        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                                 BlockPos pos, Player player, InteractionHand hand,
                                                 BlockHitResult hit) {
            if (stack.is(ItemTags.AXES)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            this.updatePose(level, state, pos, player);
            return ItemInteractionResult.SUCCESS;
        }

        protected void updatePose(Level level, BlockState state, BlockPos pos, Player player) {
            level.playSound(null, pos, CopperSounds.get("entity.copper_golem_become_statue"),
                    SoundSource.BLOCKS, 1.0F, 1.0F);
            level.setBlockAndUpdate(pos, state.setValue(POSE, state.getValue(POSE).getNextPose()));
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }

        @Override
        protected boolean isPathfindable(BlockState state, PathComputationType type) {
            return type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new CopperGolemStatueEntity(pos, state);
        }

        @Override
        protected boolean hasAnalogOutputSignal(BlockState state) { return true; }

        @Override
        protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            return state.getValue(POSE).ordinal() + 1;
        }

        /** 26.4 getCloneItemStack: entity.getItem(...). 1.21.1 has no
         *  block-state item component, so only the custom name is carried. */
        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            if (level.getBlockEntity(pos) instanceof CopperGolemStatueEntity entity) {
                ItemStack stack = this.asItem().getDefaultInstance();
                entity.customName().ifPresent(name -> stack.set(
                        net.minecraft.core.component.DataComponents.CUSTOM_NAME, name));
                return stack;
            }
            return super.getCloneItemStack(level, pos, state);
        }

        /** 26.4 affectNeighborsAfterRemoval -> updateNeighbourForOutputSignal. */
        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            super.onRemove(state, level, pos, newState, moved);
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                        LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
            if (state.getValue(WATERLOGGED)) {
                level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
        }
    }

    /** 26.4 WeatheringCopperGolemStatueBlock: unwaxed, ages on random tick.
     *  Its useItemOn override (honeycomb -> PASS, otherwise pose change,
     *  and axe on UNAFFECTED spawns a copper golem) depends on the copper
     *  golem entity, i.e. step 4; kept as an explicit gap. */
    public static final class WeatheringCopperGolemStatueBlock extends CopperGolemStatueBlock implements WeatheringCopper {
        private static final MapCodec<WeatheringCopperGolemStatueBlock> CODEC =
                simpleCodec(p -> new WeatheringCopperGolemStatueBlock(WeatheringCopper.WeatherState.UNAFFECTED, p));

        public WeatheringCopperGolemStatueBlock(WeatheringCopper.WeatherState state,
                                              BlockBehaviour.Properties properties) {
            super(state, properties);
        }

        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override public boolean isWaxed() { return false; }

        /** 26.4 WeatheringCopperGolemStatueBlock.useItemOn, exact branches:
         *  honeycomb -> PASS (HoneycombWaxMixin waxes it), otherwise pose;
         *  axe + UNAFFECTED + statue entity -> spawn a CopperGolem, damage
         *  the tool, remove the block; otherwise PASS. 1.21.1 uses
         *  ItemInteractionResult and MobSpawnType-free direct construction. */
        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                                 BlockPos pos, Player player, InteractionHand hand,
                                                 BlockHitResult hit) {
            if (stack.is(net.minecraft.world.item.Items.HONEYCOMB)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (stack.is(ItemTags.AXES) && this.getAge()
                    == net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED
                    && level.getBlockEntity(pos) instanceof CopperGolemStatueEntity statue
                    && !level.isClientSide) {
                CopperGolem golem = statue.removeStatue(state);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND
                        ? net.minecraft.world.entity.EquipmentSlot.MAINHAND
                        : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
                if (golem != null) {
                    level.addFreshEntity(golem);
                    level.removeBlock(pos, false);
                    return ItemInteractionResult.SUCCESS;
                }
            }
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        @Override public WeatheringCopper.WeatherState getAge() { return this.getWeatheringState(); }
        @Override public java.util.Optional<BlockState> getNext(BlockState state) { return CopperWeathering.next(state); }
        @Override public float getChanceModifier() {
            return this.getAge() == WeatheringCopper.WeatherState.UNAFFECTED ? 0.75F : 1.0F;
        }
        @Override protected boolean isRandomlyTicking(BlockState state) { return this.getNext(state).isPresent(); }
        @Override
        protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level,
                                  BlockPos pos, RandomSource random) {
            this.changeOverTime(state, level, pos, random);
        }
    }

    /** 26.4 CopperGolemStatueBlockEntity's 1.21.1-native equivalent: it
     *  holds the custom name; component collection / BlockItemStateProperties
     *  and removeStatue (spawning a CopperGolem) belong to step 4. */
    public static final class CopperGolemStatueEntity extends BlockEntity {
        private net.minecraft.network.chat.Component customName;

        public CopperGolemStatueEntity(BlockPos pos, BlockState state) {
            super(STATUE_ENTITY, pos, state);
        }

        public Optional<net.minecraft.network.chat.Component> customName() {
            return Optional.ofNullable(customName);
        }

        public void setCustomName(net.minecraft.network.chat.Component name) {
            this.customName = name;
            this.setChanged();
        }

        /** 26.4 CopperGolemStatueBlockEntity.removeStatue(state): create a
         *  CopperGolem, carry the custom name, position it from FACING and
         *  play the spawn sound. 1.21.1 has no EntitySpawnReason /
         *  EntityType.create(ServerLevel, reason), so the entity is
         *  constructed directly and spawned by the caller. */
        public CopperGolem removeStatue(BlockState state) {
            if (this.level == null) return null;
            CopperGolem golem = new CopperGolem(CopperEntityTypes.COPPER_GOLEM, this.level);
            if (this.customName != null) golem.setCustomName(this.customName);
            BlockPos pos = this.getBlockPos();
            float yRot = state.getValue(CopperGolemStatueBlock.FACING).toYRot();
            golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yRot, 0.0F);
            golem.setYHeadRot(yRot);
            golem.setYBodyRot(yRot);
            golem.spawn(net.minecraft.world.level.block.WeatheringCopper.WeatherState.UNAFFECTED);
            return golem;
        }

        @Override
        protected void saveAdditional(net.minecraft.nbt.CompoundTag tag,
                                      net.minecraft.core.HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (customName != null) tag.putString("CustomName",
                    net.minecraft.network.chat.Component.Serializer.toJson(customName, registries));
        }

        @Override
        protected void loadAdditional(net.minecraft.nbt.CompoundTag tag,
                                      net.minecraft.core.HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            customName = tag.contains("CustomName")
                    ? net.minecraft.network.chat.Component.Serializer.fromJson(
                            tag.getString("CustomName"), registries) : null;
        }

        @Override
        public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
            return this.saveWithoutMetadata(registries);
        }
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F).sound(SoundType.COPPER)
                .pushReaction(PushReaction.DESTROY).noOcclusion();
    }

    public static void create(Map<String, Block> target) {
        for (int i = 0; i < 4; i++) {
            String id = CopperWeathering.W_PREFIX[i] + "copper_golem_statue";
            BLOCKS.put(id, new WeatheringCopperGolemStatueBlock(CopperWeathering.age(i), properties()));
        }
        for (int i = 0; i < 4; i++) {
            String id = CopperWeathering.X_PREFIX[i] + "copper_golem_statue";
            BLOCKS.put(id, new CopperGolemStatueBlock(CopperWeathering.age(i), properties()));
        }
        target.putAll(BLOCKS);
    }

    /** BLOCK_ENTITY_TYPE window; 26.4 BlockEntityTypes adds
     *  COPPER_GOLEM_STATUE with the whole block group as valid blocks. */
    public static synchronized void registerEntityType() {
        if (STATUE_ENTITY != null) return;
        CopperBlocks.register();
        Type<?> type = Util.fetchChoiceType(References.BLOCK_ENTITY, "copper_golem_statue");
        STATUE_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.CopperAge.vanilla("copper_golem_statue"),
                BackfillBlockEntityBuilders.create(CopperGolemStatueEntity::new,
                        Set.copyOf(BLOCKS.values()), type));
    }

    public static Map<String, Block> all() { return BLOCKS; }
}
