package vanillabackfill.content.poplar;

import java.lang.reflect.Constructor;
import java.util.Arrays;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;

/** Card explorer_maps: 26.4 replaced the hard-coded cartographer trade table
 *  with data/minecraft/villager_trade/cartographer/2/*.json. The two explorer
 *  map entries are (exact 26.4 values):
 *      emerald_and_compass_explorer_jungle_map: wants 8 emerald +
 *      additional compass, destination #minecraft:on_jungle_pyramid_maps,
 *      decoration minecraft:jungle_temple, max_uses 12, xp 5,
 *      reputation_discount 0.2;
 *      emerald_and_compass_explorer_swamp_map: same but
 *      destination #minecraft:on_swamp_hut_maps, decoration swamp_hut.
 *  1.21.1 HAS the exact native carrier: VillagerTrades.TRADES
 *  (Map<VillagerProfession, Int2ObjectMap<ItemListing[]>>), the public
 *  VillagerTrades.ItemListing interface, and
 *  VillagerTrades.TreasureMapForEmeralds(int price, TagKey<Structure> structure,
 *  String nameKey, Holder<MapDecorationType> decoration, int maxUses,
 *  int experience) whose getOffer builds the emerald+compass MerchantOffer
 *  with the 0.2 price multiplier. That inner class is package-private in
 *  1.21.1, so reflection by the public constructor signature is used; no
 *  vanilla object is replaced, two listings are appended to level 2. */
public final class ExplorerMapListings {
    public static final int PRICE = 8;
    public static final int MAX_USES = 12;
    public static final int EXPERIENCE = 5;
    public static final float REPUTATION_DISCOUNT = 0.2F;
    public static final String TREASURE_MAP_CLASS =
            "net.minecraft.world.entity.npc.VillagerTrades$TreasureMapForEmeralds";
    public static final TagKey<Structure> ON_JUNGLE_PYRAMID_MAPS = tag("on_jungle_pyramid_maps");
    public static final TagKey<Structure> ON_SWAMP_HUT_MAPS = tag("on_swamp_hut_maps");
    private static boolean registered;
    private ExplorerMapListings() {}

    private static TagKey<Structure> tag(String path) {
        return TagKey.create(Registries.STRUCTURE,
                ResourceLocation.withDefaultNamespace(path));
    }

    @SuppressWarnings("unchecked")
    private static VillagerTrades.ItemListing treasure(
            TagKey<Structure> destination, String nameKey, Holder<MapDecorationType> decoration) {
        try {
            Class<?> cls = Class.forName(TREASURE_MAP_CLASS);
            Constructor<?> ctor = cls.getDeclaredConstructor(
                    int.class, TagKey.class, String.class, Holder.class,
                    int.class, int.class);
            ctor.setAccessible(true);
            return (VillagerTrades.ItemListing) ctor.newInstance(
                    PRICE, destination, nameKey, decoration, MAX_USES, EXPERIENCE);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("1.21.1 TreasureMapForEmeralds carrier missing", e);
        }
    }

    public static synchronized void register() {
        if (registered) return;
        var trades = VillagerTrades.TRADES.get(VillagerProfession.CARTOGRAPHER);
        VillagerTrades.ItemListing[] level2 = trades.get(2);
        VillagerTrades.ItemListing[] next = Arrays.copyOf(level2, level2.length + 2);
        next[level2.length] = treasure(ON_JUNGLE_PYRAMID_MAPS,
                "filled_map.jungle_temple", MapDecorationTypes.JUNGLE_TEMPLE);
        next[level2.length + 1] = treasure(ON_SWAMP_HUT_MAPS,
                "filled_map.swamp_hut", MapDecorationTypes.SWAMP_HUT);
        trades.put(2, next);
        registered = true;
    }
}
