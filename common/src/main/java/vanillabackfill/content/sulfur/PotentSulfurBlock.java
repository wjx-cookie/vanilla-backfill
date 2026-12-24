package vanillabackfill.content.sulfur;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Card potent_sulfur: 26.4 PotentSulfurBlock.java (decompiled) is a
 *  BaseEntityBlock with STATE = BlockStateProperties.POTENT_SULFUR_STATE,
 *  ALLOWED_WATER_BLOCKS_ABOVE = 4, newBlockEntity and getTicker picking the
 *  nausea / waiting-countdown / launch / client tickers by state.
 *  1.21.1 HAS BaseEntityBlock, createTickerHelper, EnumProperty.create,
 *  StateDefinition.Builder.add and BlockEntityTicker: exact native carriers
 *  for the block + block-entity + ticker chain. The geyser particle/sound
 *  and the ValueInput/ValueOutput-based save chain are explicit gaps. */
public final class PotentSulfurBlock extends BaseEntityBlock {
    public static final int ALLOWED_WATER_BLOCKS_ABOVE = 4;
    public static final EnumProperty<PotentSulfurState> STATE =
        EnumProperty.create("state", PotentSulfurState.class);

    public PotentSulfurBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(STATE, PotentSulfurState.DRY));
    }

    /** 1.21.1 BaseEntityBlock.codec() is an abstract MapCodec hook. */
    @Override protected MapCodec<? extends BaseEntityBlock> codec() {
        return BlockBehaviour.simpleCodec(PotentSulfurBlock::new);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STATE);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PotentSulfurBlockEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, SulfurRegistries.POTENT_SULFUR_BLOCK_ENTITY,
            (l, p, s, be) -> {
                PotentSulfurBlockEntity.SERVER_NAUSEA_EFFECT_TICKER.tick(l, p, s, be);
                PotentSulfurState st = s.getValue(STATE);
                if (st == PotentSulfurState.DORMANT || st == PotentSulfurState.ERUPTING) {
                    PotentSulfurBlockEntity.SERVER_WAITING_COUNTDOWN_TICKER.tick(l, p, s, be);
                }
            });
    }
}
