package vanillabackfill.content;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Plain registry of the content this mod actually adds. Loader adapters walk
 * these maps at their own registration time; no loader API appears in common.
 *
 * Ids use the vanilla namespace on purpose: the backport keeps the 26.4
 * commands, loot tables, tags and world saves addressable by the same names.
 */
public final class Registration {

    public static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    private Registration() {}

    public static ResourceLocation vanilla(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static <T> void put(Map<String, T> map, String path, T value) {
        if (map.putIfAbsent(path, value) != null) {
            throw new IllegalStateException("duplicate backfill id: " + path);
        }
    }
}
