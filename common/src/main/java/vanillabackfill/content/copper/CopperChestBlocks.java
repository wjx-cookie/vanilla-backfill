package vanillabackfill.content.copper;

import com.mojang.datafixers.types.Type;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.HoneycombItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.entity.BackfillBlockEntityBuilders;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Card copper_chest, step 2 of the copper age group.
 *
 *  26.4 Blocks.java:5197-5205 registers COPPER_CHEST as a
 *  WeatheringCopperCollection: 4 WeatheringCopperChestBlock (unwaxed,
 *  implements WeatheringCopper) + 4 CopperChestBlock (waxed).
 *  26.4 CopperChestBlock.java is the source for every rule below.
 *
 *  1.21.1 ChestBlock has no openSound/closeSound constructor args, no
 *  chestCanConnectTo / shouldChangedStateKeepBlockEntity, and blocks of
 *  different weathering stages are different Block instances, so the 26.4
 *  "connected chests become the same block" rule is essential: it makes
 *  DoubleBlockCombiner.combineWithNeigbour's `blockState2.is(block)` hold. */
public final class CopperChestBlocks {
    /** 26.4 BlockTags.COPPER_CHESTS; injected verbatim as a data tag. */
    public static final TagKey<Block> COPPER_CHESTS = TagKey.create(
            Registries.BLOCK, vanillabackfill.content.CopperAge.vanilla("copper_chests"));

    public static BlockEntityType<ChestBlockEntity> COPPER_CHEST_ENTITY;
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private CopperChestBlocks() {}

    /** 26.4 CopperChestBlock (waxed variant). isWaxed() = true. */
    public static class CopperChestBlock extends ChestBlock {
        private final WeatheringCopper.WeatherState weatherState;

        public CopperChestBlock(WeatheringCopper.WeatherState weatherState,
                                BlockBehaviour.Properties properties) {
            super(properties, () -> COPPER_CHEST_ENTITY);
            this.weatherState = weatherState;
        }

        public WeatheringCopper.WeatherState getWeatherState() { return this.weatherState; }
        public boolean isWaxed() { return true; }

        /** 26.4 CopperChestBlock.chestCanConnectTo. */
        public boolean chestCanConnectTo(BlockState state) {
            return state.is(COPPER_CHESTS) && state.hasProperty(ChestBlock.TYPE);
        }

        /** 26.4 CopperChestBlock.getStateForPlacement. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            return getLeastOxidizedChestOfConnectedBlocks(state, context.getLevel(), context.getClickedPos());
        }

        /** 26.4 CopperChestBlock.getLeastOxidizedChestOfConnectedBlocks,
         *  literally: take connected side, if wax mismatch unwax both, pick
         *  the block of the lower weatherState.ordinal(), copy properties. */
        public static BlockState getLeastOxidizedChestOfConnectedBlocks(
                BlockState state, Level level, BlockPos pos) {
            BlockState connected = level.getBlockState(pos.relative(ChestBlock.getConnectedDirection(state)));
            if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                    && state.getBlock() instanceof CopperChestBlock self
                    && connected.getBlock() instanceof CopperChestBlock other) {
                BlockState updated = state;
                BlockState connectedPredicted = connected;
                if (self.isWaxed() != other.isWaxed()) {
                    updated = unwax(self, state).orElse(updated);
                    connectedPredicted = unwax(other, connected).orElse(connectedPredicted);
                }
                Block least = self.weatherState.ordinal() <= other.weatherState.ordinal()
                        ? updated.getBlock() : connectedPredicted.getBlock();
                return least.withPropertiesOf(updated);
            }
            return state;
        }

        /** 26.4 CopperChestBlock.unwaxBlock. */
        private static Optional<BlockState> unwax(CopperChestBlock block, BlockState state) {
            if (!block.isWaxed()) return Optional.of(state);
            return Optional.ofNullable(HoneycombItem.WAX_OFF_BY_BLOCK.get().get(state.getBlock()))
                    .map(b -> b.withPropertiesOf(state));
        }

        /** 26.4 CopperChestBlock.updateShape (8-arg) lowered to 1.21.1's
         *  6-arg LevelAccessor signature. */
        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
                                        LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
            BlockState result = super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
            if (this.chestCanConnectTo(neighbour)) {
                ChestType type = result.getValue(ChestBlock.TYPE);
                if (type != ChestType.SINGLE && ChestBlock.getConnectedDirection(result) == direction) {
                    return neighbour.getBlock().withPropertiesOf(result);
                }
            }
            return result;
        }

        /** 1.21.1 ChestBlock.newBlockEntity hardcodes BlockEntityType.CHEST;
         *  the copper chest type must own its entities for the lid ticker
         *  (getTicker compares against the constructor's supplier). */
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return BackfillBlockEntityBuilders.createChestEntity(COPPER_CHEST_ENTITY, pos, state);
        }
    }

    /** 26.4 WeatheringCopperChestBlock: unwaxed, ages on random tick, but
     *  only when not the RIGHT half and nobody has the container open. */
    public static final class WeatheringCopperChestBlock extends CopperChestBlock implements WeatheringCopper {
        public WeatheringCopperChestBlock(WeatheringCopper.WeatherState weatherState,
                                         BlockBehaviour.Properties properties) {
            super(weatherState, properties);
        }

        @Override public boolean isWaxed() { return false; }
        @Override public WeatheringCopper.WeatherState getAge() { return this.getWeatherState(); }

        @Override
        public Optional<BlockState> getNext(BlockState state) {
            return CopperWeathering.next(state);
        }

        @Override
        public float getChanceModifier() {
            return this.getAge() == WeatheringCopper.WeatherState.UNAFFECTED ? 0.75F : 1.0F;
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return this.getNext(state).isPresent();
        }

        @Override
        protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level,
                                  BlockPos pos, RandomSource random) {
            if (state.getValue(ChestBlock.TYPE) != ChestType.RIGHT
                    && level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                    && ((vanillabackfill.mixin.ChestBlockEntityAccessor) chest)
                            .backfill$openersCounter().getOpenerCount() == 0) {
                this.changeOverTime(state, level, pos, random);
            }
        }
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.METAL)
                .strength(2.5F).sound(SoundType.COPPER).noOcclusion();
    }

    /** Build the 8 blocks and put them into the shared copper block map. */
    public static void create(Map<String, Block> target) {
        for (int i = 0; i < 4; i++) {
            String id = CopperWeathering.W_PREFIX[i] + "copper_chest";
            BLOCKS.put(id, new WeatheringCopperChestBlock(CopperWeathering.age(i), properties()));
        }
        for (int i = 0; i < 4; i++) {
            String id = CopperWeathering.X_PREFIX[i] + "copper_chest";
            BLOCKS.put(id, new CopperChestBlock(CopperWeathering.age(i), properties()));
        }
        target.putAll(BLOCKS);
    }

    /** BLOCK_ENTITY_TYPE window; needs the 8 blocks already registered. */
    public static synchronized void registerEntityType() {
        if (COPPER_CHEST_ENTITY != null) return;
        CopperBlocks.register();
        Type<?> type = Util.fetchChoiceType(References.BLOCK_ENTITY, "chest");
        Set<Block> valid = Set.copyOf(BLOCKS.values());
        COPPER_CHEST_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.CopperAge.vanilla("copper_chest"),
                BackfillBlockEntityBuilders.create(
                        (pos, state) -> BackfillBlockEntityBuilders.createChestEntity(COPPER_CHEST_ENTITY, pos, state),
                        valid, type));
    }

    public static Map<String, Block> all() { return BLOCKS; }
}
