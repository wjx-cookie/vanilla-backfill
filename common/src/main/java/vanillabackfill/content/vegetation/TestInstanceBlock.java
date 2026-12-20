package vanillabackfill.content.vegetation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.GameMasterBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Card test_instance_block, 26.4 TestInstanceBlock.java (42 lines).
 * 1.21.1 differences: BaseEntityBlock requires codec(); there is no
 * player.openTestInstanceBlock GUI, so the game-master permission guard and
 * the SUCCESS/PASS results are kept verbatim and the GUI call is omitted
 * (the card explicitly allows the test framework to be downgraded).
 */
public final class TestInstanceBlock extends BaseEntityBlock implements GameMasterBlock {
    private static final MapCodec<TestInstanceBlock> CODEC = simpleCodec(TestInstanceBlock::new);

    public TestInstanceBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TestInstanceBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof TestInstanceBlockEntity) {
            if (!player.canUseGameMasterBlocks()) return InteractionResult.PASS;
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
