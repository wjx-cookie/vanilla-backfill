package vanillabackfill.content.copper;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.Mirror;

/** Card shelf: 26.4 ShelfBlock.java (ShelfBlock.txt). 1.21.1 natives are used
 *  throughout: BaseEntityBlock, SimpleWaterloggedBlock, Block.box/Shapes.or,
 *  Container, GameEvent holders, SoundEvent registry. The 26.4-only
 *  SideChainPartBlock, SelectableSlotContainer, ValueInput/ValueOutput and
 *  InteractionResult.SUCCESS_SERVER.heldItemTransformedTo are lowered to
 *  ShelfChain, ShelfSlots, CompoundTag IO and ItemInteractionResult.SUCCESS
 *  respectively; every lowered point is documented in docs/known_diffs.md. */
public class ShelfBlock extends BaseEntityBlock implements ShelfSlots, ShelfChain, SimpleWaterloggedBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** 26.4 BlockStateProperties.SIDE_CHAIN_PART ("side_chain_part"),
     *  rebuilt as a native EnumProperty over ShelfPart. */
    public static final EnumProperty<ShelfPart> SIDE_CHAIN_PART =
            EnumProperty.create("side_chain_part", ShelfPart.class);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** 1.21.1 BaseEntityBlock re-declares codec() abstract; every
     *  vanilla BaseEntityBlock subclass supplies simpleCodec(...). */
    public static final MapCodec<ShelfBlock> CODEC =
            net.minecraft.world.level.block.state.BlockBehaviour.simpleCodec(ShelfBlock::new);

    private static final double[][] BOXES = {
        {0.0, 12.0, 11.0, 16.0, 16.0, 13.0},
        {0.0, 0.0, 13.0, 16.0, 16.0, 16.0},
        {0.0, 0.0, 11.0, 16.0, 4.0, 13.0}
    };
    /** 26.4 Shapes.rotateHorizontal(Shapes.or(three boxes)): NORTH identity,
     *  EAST Y90, SOUTH Y180, WEST Y270 around the block center. 1.21.1 has no
     *  Shapes.rotateHorizontal, so the same (x,z) -> (16-z,x) quarter-turn is
     *  applied algebraically to each box and rejoined with Shapes.or. */
    private static final Map<Direction, VoxelShape> SHAPES = buildShapes();

    private static Map<Direction, VoxelShape> buildShapes() {
        Map<Direction, VoxelShape> out = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int turns = switch (d) {
                case NORTH -> 0;
                case EAST -> 1;
                case SOUTH -> 2;
                case WEST -> 3;
                default -> throw new IllegalStateException("not horizontal: " + d);
            };
            VoxelShape shape = Shapes.empty();
            for (double[] b : BOXES) {
                shape = Shapes.or(shape, rotateBox(b, turns));
            }
            out.put(d, shape);
        }
        return out;
    }

    /** A clockwise quarter turn about (8,8): (x,z) -> (16-z, x), applied
     *  `turns` times. y is untouched. */
    private static VoxelShape rotateBox(double[] b, int turns) {
        double x1 = b[0], y1 = b[1], z1 = b[2], x2 = b[3], y2 = b[4], z2 = b[5];
        for (int i = 0; i < turns; i++) {
            double nx1 = 16.0 - z1, nz1 = x1, nx2 = 16.0 - z2, nz2 = x2;
            x1 = Math.min(nx1, nx2); x2 = Math.max(nx1, nx2);
            z1 = Math.min(nz1, nz2); z2 = Math.max(nz1, nz2);
        }
        return Shapes.box(x1, y1, z1, x2, y2, z2);
    }

    public ShelfBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false)
                .setValue(SIDE_CHAIN_PART, ShelfPart.UNCONNECTED)
                .setValue(WATERLOGGED, false));
    }

    @Override
    public MapCodec<ShelfBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.WATER && state.getFluidState().is(FluidTags.WATER);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelfBlockEntity(pos, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED, SIDE_CHAIN_PART, WATERLOGGED);
    }

    /** 26.4 affectNeighborsAfterRemoval lowered to 1.21.1's onRemove.
     *  26.4 Containers.updateNeighboursAfterDestroy is exactly
     *  level.updateNeighbourForOutputSignal(pos, state.getBlock()). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (!state.is(newState.getBlock())) {
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
            this.updateNeighborsAfterPoweringDown(level, pos, state);
        }
    }

    /** 26.4 neighborChanged has an extra Orientation parameter; 1.21.1's
     *  6-arg form has none. The rest is verbatim. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos neighborPos, boolean movedByPiston) {
        if (!level.isClientSide()) {
            boolean signal = level.hasNeighborSignal(pos);
            if (state.getValue(POWERED) != signal) {
                BlockState newState = state.setValue(POWERED, signal);
                if (!signal) {
                    newState = newState.setValue(SIDE_CHAIN_PART, ShelfPart.UNCONNECTED);
                }
                level.setBlockAndUpdate(pos, newState);
                this.playSound(level, pos, signal
                        ? CopperSounds.get("block.shelf.activate")
                        : CopperSounds.get("block.shelf.deactivate"));
                level.gameEvent(signal ? GameEvent.BLOCK_ACTIVATE : GameEvent.BLOCK_DEACTIVATE,
                        pos, GameEvent.Context.of(newState));
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // 26.4 UseOnContext.getClickedFluidState() == 1.21.1
        // getLevel().getFluidState(getClickedPos()); the helper
        // itself is absent in 1.21.1 (same lowering as DriedGhast).
        FluidState replacedFluidState =
                context.getLevel().getFluidState(context.getClickedPos());
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()))
                .setValue(WATERLOGGED, replacedFluidState.isSourceOfType(Fluids.WATER));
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
    public int getRows() {
        return 1;
    }

    @Override
    public int getColumns() {
        return 3;
    }

    /** 26.4 useItemOn returns InteractionResult; 1.21.1's hook returns
     *  ItemInteractionResult. PASS -> PASS_TO_DEFAULT_BLOCK_INTERACTION,
     *  CONSUME -> CONSUME, SUCCESS_SERVER -> SUCCESS. The
     *  heldItemTransformedTo step is carried out by inventory.setItem in
     *  swapSingleItem (the 1.21.1 player's held stack IS the inventory slot). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack itemStack, BlockState state, Level level,
                                              BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof ShelfBlockEntity shelfBlockEntity)
                || hand == InteractionHand.OFF_HAND) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        OptionalInt hitSlot = this.getHitSlot(hitResult, state.getValue(FACING));
        if (hitSlot.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        Inventory inventory = player.getInventory();
        if (level.isClientSide()) {
            return inventory.getSelected().isEmpty()
                    ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.CONSUME;
        }
        if (!state.getValue(POWERED)) {
            boolean itemRemoved = swapSingleItem(itemStack, player, shelfBlockEntity,
                    hitSlot.getAsInt(), inventory);
            if (itemRemoved) {
                this.playSound(level, pos, itemStack.isEmpty()
                        ? CopperSounds.get("block.shelf.take_item")
                        : CopperSounds.get("block.shelf.single_swap"));
            } else {
                if (itemStack.isEmpty()) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                this.playSound(level, pos, CopperSounds.get("block.shelf.place_item"));
            }
            return ItemInteractionResult.SUCCESS;
        } else {
            ItemStack previousItem = inventory.getSelected();
            boolean anySwapped = this.swapHotbar(level, pos, inventory);
            if (!anySwapped) {
                return ItemInteractionResult.CONSUME;
            }
            this.playSound(level, pos, CopperSounds.get("block.shelf.multi_swap"));
            return previousItem == inventory.getSelected()
                    ? ItemInteractionResult.SUCCESS : ItemInteractionResult.SUCCESS;
        }
    }

    /** 26.4 swapSingleItem, with the 26.4-only USE_EFFECTS component lowered
     *  to always emitting ITEM_INTERACT_FINISH (1.21.1 has no such component;
     *  see docs/known_diffs.md). */
    private static boolean swapSingleItem(ItemStack itemStack, Player player,
                                          ShelfBlockEntity shelfBlockEntity, int hitSlot,
                                          Inventory inventory) {
        ItemStack removedItem = shelfBlockEntity.swapItemNoUpdate(hitSlot, itemStack);
        ItemStack newInventoryItem = player.hasInfiniteMaterials() && removedItem.isEmpty()
                ? itemStack.copy() : removedItem;
        inventory.setItem(inventory.selected, newInventoryItem);
        inventory.setChanged();
        boolean suppressesVibrations = suppressesInteractVibrations(newInventoryItem);
        shelfBlockEntity.setChanged(suppressesVibrations ? null : GameEvent.ITEM_INTERACT_FINISH);
        return !removedItem.isEmpty();
    }

    /** 1.21.1 has no DataComponents.USE_EFFECTS / interactVibrations().
     *  Every 1.21.1 stack therefore fails has(USE_EFFECTS), so the vibration
     *  is always emitted. Kept as a named helper so the lowered branch is
     *  exact in shape and the gap is a single documented point. */
    public static boolean suppressesInteractVibrations(ItemStack stack) {
        return false;
    }

    /** 26.4 swapHotbar: inventory slot = 9 - (size - index) * slots + slot,
     *  bounds check `<= inventory.getContainerSize()` verbatim. */
    private boolean swapHotbar(Level level, BlockPos pos, Inventory inventory) {
        List<BlockPos> connectedBlocks = this.getAllBlocksConnectedTo(level, pos);
        if (connectedBlocks.isEmpty()) {
            return false;
        }
        boolean anySwapped = false;
        for (int shelfPartIndex = 0; shelfPartIndex < connectedBlocks.size(); shelfPartIndex++) {
            ShelfBlockEntity shelfPart = level.getBlockEntity(connectedBlocks.get(shelfPartIndex))
                    instanceof ShelfBlockEntity be ? be : null;
            if (shelfPart != null) {
                for (int slot = 0; slot < shelfPart.getContainerSize(); slot++) {
                    int inventorySlot = 9 - (connectedBlocks.size() - shelfPartIndex)
                            * shelfPart.getContainerSize() + slot;
                    if (inventorySlot >= 0 && inventorySlot <= inventory.getContainerSize()) {
                        ItemStack placedInventoryItem = inventory.removeItemNoUpdate(inventorySlot);
                        ItemStack removedShelfItem = shelfPart.swapItemNoUpdate(slot, placedInventoryItem);
                        if (!placedInventoryItem.isEmpty() || !removedShelfItem.isEmpty()) {
                            inventory.setItem(inventorySlot, removedShelfItem);
                            anySwapped = true;
                        }
                    }
                }
                inventory.setChanged();
                shelfPart.setChanged(GameEvent.ENTITY_INTERACT);
            }
        }
        return anySwapped;
    }

    @Override
    public ShelfPart getSideChainPart(BlockState state) {
        return state.getValue(SIDE_CHAIN_PART);
    }

    @Override
    public BlockState setSideChainPart(BlockState state, ShelfPart newPart) {
        return state.setValue(SIDE_CHAIN_PART, newPart);
    }

    @Override
    public Direction getFacing(BlockState state) {
        return state.getValue(FACING);
    }

    /** 26.4: state.is(BlockTags.WOODEN_SHELVES) && state.getValueOrElse(POWERED, false).
     *  1.21.1 StateHolder has no getValueOrElse, so hasProperty/getValue
     *  expresses the same fallback. */
    @Override
    public boolean isConnectable(BlockState state) {
        return state.is(ShelfBlocks.WOODEN_SHELVES)
                && (state.hasProperty(POWERED) && state.getValue(POWERED));
    }

    @Override
    public int getMaxChainLength() {
        return 3;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState,
                           boolean movedByPiston) {
        if (state.getValue(POWERED)) {
            this.updateSelfAndNeighborsOnPoweringUp(level, pos, state, oldState);
        } else {
            this.updateNeighborsAfterPoweringDown(level, pos, state);
        }
    }

    private void playSound(LevelAccessor level, BlockPos pos, SoundEvent sound) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED)
                ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** 26.4 updateShape (8-arg) lowered to 1.21.1's 6-arg LevelAccessor form. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                     LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** 26.4 getAnalogOutputSignal takes the direction being read from.
     *  1.21.1's hook has no direction parameter, so the
     *  "direction != FACING.getOpposite() -> 0" guard cannot be expressed;
     *  documented in docs/known_diffs.md. The bit-or formula is verbatim. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide()) {
            return 0;
        } else if (level.getBlockEntity(pos) instanceof ShelfBlockEntity blockEntity) {
            int item1Bit = blockEntity.getItem(0).isEmpty() ? 0 : 1;
            int item2Bit = blockEntity.getItem(1).isEmpty() ? 0 : 1;
            int item3Bit = blockEntity.getItem(2).isEmpty() ? 0 : 1;
            return item1Bit | item2Bit << 1 | item3Bit << 2;
        } else {
            return 0;
        }
    }

    /** 26.4 Blocks.java shelf registration: BASS, SHELF sound set,
     *  ignitedByLava, strength(2.0F, 3.0F). 1.21.1 has no
     *  BlockSoundSets.SHELF, so the nearest native SoundType is used. */
    public static net.minecraft.world.level.block.state.BlockBehaviour.Properties properties(
            net.minecraft.world.level.material.MapColor color, boolean ignitedByLava) {
        net.minecraft.world.level.block.state.BlockBehaviour.Properties p =
                net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                        .mapColor(color)
                        .instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS)
                        .sound(SoundType.WOOD)
                        .strength(2.0F, 3.0F);
        return ignitedByLava ? p.ignitedByLava() : p;
    }
}
