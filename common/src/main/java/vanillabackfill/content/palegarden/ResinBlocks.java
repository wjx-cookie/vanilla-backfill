package vanillabackfill.content.palegarden;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.MultifaceSpreader;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

/** Card resin_blocks: Blocks.txt [14], [109]-[114]. */
public final class ResinBlocks {
    private ResinBlocks() {}

    public static void create(Map<String, Block> out) {
        Block resin = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE));
        Block bricks = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                .instrument(NoteBlockInstrument.BASEDRUM).requiresCorrectToolForDrops()
                .sound(SoundType.STONE).strength(1.5F, 6.0F));
        Block chiseled = new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                .instrument(NoteBlockInstrument.BASEDRUM).sound(SoundType.STONE)
                .requiresCorrectToolForDrops().strength(1.5F, 6.0F));
        // registerSlab(RESIN_BRICKS): ofLegacyCopy; 26.4 "bounding-box intersect"
        // occlusion has no 1.21.1 counterpart (known_diffs.md).
        Block slab = new SlabBlock(BlockBehaviour.Properties.ofLegacyCopy(bricks));
        // registerLegacyStair(RESIN_BRICKS): ofLegacyCopy; near-plane occlusion
        Block stairs = new NativeBlocks.Stairs(bricks.defaultBlockState(),
                BlockBehaviour.Properties.ofLegacyCopy(bricks));
        // registerWall(RESIN_BRICKS): ofLegacyCopy().forceSolidOn()
        Block wall = new WallBlock(BlockBehaviour.Properties.ofLegacyCopy(bricks).forceSolidOn());
        // MultifaceBlock is concrete in 26.4, abstract in 1.21.1.
        Block clump = new ResinClump(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                .replaceable().noCollission().sound(SoundType.STONE).ignitedByLava()
                .pushReaction(PushReaction.DESTROY));

        out.put("resin_block", resin);
        out.put("resin_bricks", bricks);
        out.put("chiseled_resin_bricks", chiseled);
        out.put("resin_brick_slab", slab);
        out.put("resin_brick_stairs", stairs);
        out.put("resin_brick_wall", wall);
        out.put("resin_clump", clump);
    }

    /** 1.21.1-native MultifaceBlock subclass for resin_clump. */
    public static final class ResinClump extends MultifaceBlock implements SimpleWaterloggedBlock {
        public static final MapCodec<ResinClump> CODEC = simpleCodec(ResinClump::new);
        private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        private final MultifaceSpreader spreader = new MultifaceSpreader(this);

        public ResinClump(BlockBehaviour.Properties properties) {
            super(properties);
            this.registerDefaultState(this.defaultBlockState().setValue(WATERLOGGED, false));
        }

        @Override protected MapCodec<? extends MultifaceBlock> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(WATERLOGGED);
        }
        @Override public MultifaceSpreader getSpreader() { return this.spreader; }
        @Override public FluidState getFluidState(BlockState state) {
            return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
        }
    }
}
