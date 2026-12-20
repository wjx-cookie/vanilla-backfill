package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Card test_block, 26.4 TestBlock.java (129 lines) on 1.21.1 natives.
 *
 * 1.21.1 signature differences, all verified against 1.21.1 sources:
 *   - ownSignal(state, level, pos) -> getSignal(state, level, pos, direction);
 *     the direction is unused, same as 26.4's ownSignal;
 *   - neighborChanged has no Orientation (6 args instead of 7);
 *   - getCloneItemStack has no includeData flag (3 args instead of 4);
 *   - BaseEntityBlock requires codec(); simpleCodec is 1.21.1-native.
 *
 * The card says "comparator output"; 26.4 TestBlock.java has NO
 * getAnalogOutputSignal, only ownSignal (a redstone signal). The source is
 * authoritative: this implements the redstone signal path. See known_diffs.
 *
 * player.openTestBlock (test-framework GUI) does not exist in 1.21.1; the
 * game-master permission guard and SUCCESS result are kept, the GUI call is
 * omitted as the card's own "测试框架内容可降级" note permits.
 */
public final class TestBlock extends BaseEntityBlock implements GameMasterBlock {
    private static final MapCodec<TestBlock> CODEC = simpleCodec(TestBlock::new);

    public TestBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(TestBlocks.MODE, TestBlockMode.START));
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockItemStateProperties stateProperties = context.getItemInHand().get(DataComponents.BLOCK_STATE);
        BlockState toPlace = this.defaultBlockState();
        if (stateProperties != null) {
            TestBlockMode mode = stateProperties.get(TestBlocks.MODE);
            if (mode != null) toPlace = toPlace.setValue(TestBlocks.MODE, mode);
        }
        return toPlace;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TestBlocks.MODE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof TestBlockEntity) {
            if (!player.canUseGameMasterBlocks()) return InteractionResult.PASS;
            // 26.4: player.openTestBlock(entity) on the client; 1.21.1 has no
            // test-framework GUI, so the guard and result are kept verbatim.
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        TestBlockEntity testBlock = getServerTestBlockEntity(level, pos);
        if (testBlock != null) testBlock.reset();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos neighborPos, boolean movedByPiston) {
        TestBlockEntity testBlock = getServerTestBlockEntity(level, pos);
        if (testBlock != null && testBlock.getMode() != TestBlockMode.START) {
            boolean shouldTrigger = level.hasNeighborSignal(pos);
            boolean isPowered = testBlock.isPowered();
            if (shouldTrigger && !isPowered) {
                testBlock.setPowered(true);
                testBlock.trigger();
            } else if (!shouldTrigger && isPowered) {
                testBlock.setPowered(false);
            }
        }
    }

    private static @Nullable TestBlockEntity getServerTestBlockEntity(Level level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel
                && serverLevel.getBlockEntity(pos) instanceof TestBlockEntity entity ? entity : null;
    }

    /** 26.4 ownSignal, carried on 1.21.1's getSignal; direction is ignored. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (state.getValue(TestBlocks.MODE) != TestBlockMode.START) return 0;
        if (level.getBlockEntity(pos) instanceof TestBlockEntity testBlock) {
            return testBlock.isPowered() ? 15 : 0;
        }
        return 0;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        return setModeOnStack(stack, state.getValue(TestBlocks.MODE));
    }

    public static ItemStack setModeOnStack(ItemStack stack, TestBlockMode mode) {
        stack.set(DataComponents.BLOCK_STATE,
                stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY)
                        .with(TestBlocks.MODE, mode));
        return stack;
    }
}
