package vanillabackfill.content.copper;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import vanillabackfill.BackfillGuards;

/**
 * Card weathering_copper_blocks, step 1 of the copper age group.
 * The oxidation stages and wax state shared by copper_chest /
 * copper_golem_statue / the copper block set.
 *
 * 26.4 organises every copper set as a WeatheringCopperCollection:
 *   WeatheringCopperCollection.STATES = UNAFFECTED, EXPOSED, WEATHERED, OXIDIZED
 *   PREFIXES.weathering = "", "exposed_", "weathered_", "oxidized_"
 *   PREFIXES.waxed      = "waxed_", "waxed_exposed_", "waxed_weathered_",
 *                        "waxed_oxidized_"
 *   WeatheringCopper.NEXT_BY_BLOCK is built from each collection's
 *   weathering().progressMapping(), i.e. 4-stage chains of the unwaxed
 *   variants ONLY; waxed variants never age.
 *   HoneycombItem.WAXABLES's 26.4 form is
 *   data/minecraft/block_transformer/honeycomb.json: every unwaxed block
 *   maps to its same-stage waxed block, with property copying.
 *
 * 1.21.1 has no WeatheringCopperCollection / block_transformer registry;
 * its WeatheringCopper.NEXT_BY_BLOCK and HoneycombItem.WAXABLES are
 * immutable memoized BiMaps over vanilla blocks. So the 26.4 chains are
 * carried by this mod-owned map plus guarded injection points, never by
 * modifying the 1.21.1 vanilla objects.
 */
public final class CopperWeathering {
    /** The five landed 26.4 sets, each 4 weathering + 4 waxed blocks.
     *  copper_chest is registered by CopperChestBlocks (ChestBlock-based),
     *  copper_golem_statue by CopperGolemStatueBlocks (BaseEntityBlock-based),
     *  instead of the generic weathering/waxed factories. */
    public static final String[] SETS =
            {"copper_bars", "copper_chain", "copper_lantern", "copper_chest", "copper_golem_statue"};
    public static final String[] W_PREFIX = {"", "exposed_", "weathered_", "oxidized_"};
    public static final String[] X_PREFIX = {"waxed_", "waxed_exposed_", "waxed_weathered_", "waxed_oxidized_"};
    private static final WeatheringCopper.WeatherState[] AGES = WeatheringCopper.WeatherState.values();

    /** block id -> next weathering stage (waxed variants are absent). */
    public static final Map<String, String> NEXT = new LinkedHashMap<>();
    /** block id -> same-stage waxed block id. */
    public static final Map<String, String> WAXED = new LinkedHashMap<>();
    static {
        for (String set : SETS) {
            for (int i = 0; i < 4; i++) {
                if (i < 3) NEXT.put(W_PREFIX[i] + set, W_PREFIX[i + 1] + set);
                WAXED.put(W_PREFIX[i] + set, X_PREFIX[i] + set);
            }
        }
    }

    private CopperWeathering() {}

    /** The 26.4 8 ids of one set, in collection order. */
    public static java.util.List<String> ids(String set) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String p : W_PREFIX) out.add(p + set);
        for (String p : X_PREFIX) out.add(p + set);
        return out;
    }

    public static String previousId(String id) {
        for (Map.Entry<String, String> e : NEXT.entrySet()) {
            if (e.getValue().equals(id)) return e.getKey();
        }
        return null;
    }

    public static String waxOffId(String id) {
        for (Map.Entry<String, String> e : WAXED.entrySet()) {
            if (e.getValue().equals(id)) return e.getKey();
        }
        return null;
    }

    /** 26.4 WeatheringCopper.getNext(BlockState) for the mod-owned chains. */
    public static java.util.Optional<BlockState> next(BlockState state) {
        if (!BackfillGuards.active()) return java.util.Optional.empty();
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        String to = NEXT.get(id);
        return java.util.Optional.ofNullable(CopperBlocks.getOrNull(to))
                .map(b -> b.withPropertiesOf(state));
    }

    /** 26.4 WeatheringCopper.getPrevious(BlockState) / axe scrape. */
    public static java.util.Optional<BlockState> previous(BlockState state) {
        if (!BackfillGuards.active()) return java.util.Optional.empty();
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return java.util.Optional.ofNullable(CopperBlocks.getOrNull(previousId(id)))
                .map(b -> b.withPropertiesOf(state));
    }

    /** 26.4 block_transformer/honeycomb.json for the mod-owned chains. */
    public static java.util.Optional<BlockState> waxed(BlockState state) {
        if (!BackfillGuards.active()) return java.util.Optional.empty();
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return java.util.Optional.ofNullable(CopperBlocks.getOrNull(WAXED.get(id)))
                .map(b -> b.withPropertiesOf(state));
    }

    /** 26.4 block_transformer/axe.json wax-off group for the mod-owned chains. */
    public static java.util.Optional<BlockState> waxOff(BlockState state) {
        if (!BackfillGuards.active()) return java.util.Optional.empty();
        String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return java.util.Optional.ofNullable(CopperBlocks.getOrNull(waxOffId(id)))
                .map(b -> b.withPropertiesOf(state));
    }

    /** 26.4 WeatheringCopper.getFirst(BlockState): walk back to UNAFFECTED. */
    public static BlockState first(BlockState state) {
        if (!BackfillGuards.active()) return state;
        BlockState cur = state;
        java.util.Optional<BlockState> prev;
        while ((prev = previous(cur)).isPresent()) cur = prev.get();
        return cur;
    }

    /** Common WeatheringCopper body of 26.4's WeatheringCopper*Block classes:
     *  randomTick -> changeOverTime, isRandomlyTicking -> getNext present. */
    private interface WeatheringBody extends WeatheringCopper {
        @Override
        default java.util.Optional<BlockState> getNext(BlockState state) {
            return CopperWeathering.next(state);
        }

        @Override
        default float getChanceModifier() {
            return this.getAge() == WeatheringCopper.WeatherState.UNAFFECTED ? 0.75F : 1.0F;
        }
    }

    private static void weatherTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random,
                                   WeatheringBody self) {
        self.changeOverTime(state, level, pos, random);
    }

    private static boolean randomlyTicking(WeatheringBody self, BlockState state) {
        return self.getNext(state).isPresent();
    }

    /** 1.21.1 IronBarsBlock's constructor is protected; 26.4's waxed
     *  factory calls new IronBarsBlock(p) from the same package. A mod-owned
     *  subclass is the 1.21.1-native equivalent (codec inherited). */
    public static final class WaxedBars extends IronBarsBlock {
        public WaxedBars(BlockBehaviour.Properties properties) { super(properties); }
    }

    /** 26.4 WeatheringCopperBarsBlock extends IronBarsBlock. */
    public static final class Bars extends IronBarsBlock implements WeatheringBody {
        private final WeatheringCopper.WeatherState age;
        public Bars(WeatheringCopper.WeatherState age, BlockBehaviour.Properties properties) {
            super(properties);
            this.age = age;
        }
        @Override public WeatheringCopper.WeatherState getAge() { return this.age; }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            weatherTick(s, l, p, r, this);
        }
        @Override protected boolean isRandomlyTicking(BlockState s) {
            return randomlyTicking(this, s);
        }
    }

    /** 26.4 WeatheringCopperChainBlock extends ChainBlock. */
    public static final class Chain extends ChainBlock implements WeatheringBody {
        private final WeatheringCopper.WeatherState age;
        public Chain(WeatheringCopper.WeatherState age, BlockBehaviour.Properties properties) {
            super(properties);
            this.age = age;
        }
        @Override public WeatheringCopper.WeatherState getAge() { return this.age; }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            weatherTick(s, l, p, r, this);
        }
        @Override protected boolean isRandomlyTicking(BlockState s) {
            return randomlyTicking(this, s);
        }
    }

    /** 26.4 WeatheringLanternBlock extends LanternBlock. */
    public static final class Lantern extends LanternBlock implements WeatheringBody {
        private final WeatheringCopper.WeatherState age;
        public Lantern(WeatheringCopper.WeatherState age, BlockBehaviour.Properties properties) {
            super(properties);
            this.age = age;
        }
        @Override public WeatheringCopper.WeatherState getAge() { return this.age; }
        @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
            weatherTick(s, l, p, r, this);
        }
        @Override protected boolean isRandomlyTicking(BlockState s) {
            return randomlyTicking(this, s);
        }
    }

    public static WeatheringCopper.WeatherState age(int i) { return AGES[i]; }
}
