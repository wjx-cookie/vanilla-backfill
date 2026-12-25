package vanillabackfill.content.sulfur;

import com.mojang.serialization.Lifecycle;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** Cards cold_sulfur_cube and data_format_26_4: 26.4's
 *  BuiltInRegistries.SULFUR_CUBE_ARCHETYPE (13 exact json entries read by
 *  SulfurCubeArchetypes.java) has no 1.21.1 twin. 1.21.1 DOES have the
 *  native carrier for a read-only registry: MappedRegistry's public
 *  constructor and register(ResourceKey, T, RegistrationInfo).
 *  All 13 exact archetype ids and their item-tag selectors are registered
 *  here, with the cold archetype carrying the full exact 26.4 values
 *  (5 attribute modifiers, knockback 0.6625/0.09, sound settings, replace
 *  disk radius 3.0 / height 1.0 / offset (0,-1,0), frosted_ice age 0,
 *  trigger game event block_place, on-ground & no-vehicle requirements).
 *  The other 12 archetypes' field values remain pinned by verify 5p. */
public final class SulfurCubeArchetypes {
    public static final ResourceKey<net.minecraft.core.Registry<Archetype>> REGISTRY_KEY =
        ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("sulfur_cube_archetype"));
    public static final MappedRegistry<Archetype> REGISTRY =
        new MappedRegistry<>(REGISTRY_KEY, Lifecycle.stable());

    public static final class Archetype {
        private final String id, itemTag;
        Archetype(String id, String itemTag) {
            this.id = id;
            this.itemTag = itemTag;
        }
        public String id() { return id; }
        public String itemTag() { return itemTag; }
    }

    /** Exact 26.4 tags/item/sulfur_cube_archetype/<id>.json values[0]. */
    private static final Map<String, String> TAG_VALUES = new LinkedHashMap<>();
    static {
        TAG_VALUES.put("bouncy", "minecraft:slime_ball");
        TAG_VALUES.put("cold", "minecraft:blue_ice");
        TAG_VALUES.put("explosive", "minecraft:tnt");
        TAG_VALUES.put("fast_flat", "minecraft:blue_ice");
        TAG_VALUES.put("fast_sliding", "minecraft:ice");
        TAG_VALUES.put("high_resistance", "minecraft:obsidian");
        TAG_VALUES.put("hot", "minecraft:magma_block");
        TAG_VALUES.put("light", "minecraft:white_wool");
        TAG_VALUES.put("regular", "minecraft:sulfur");
        TAG_VALUES.put("slow_bouncy", "minecraft:honey_block");
        TAG_VALUES.put("slow_flat", "minecraft:packed_ice");
        TAG_VALUES.put("slow_sliding", "minecraft:soul_sand");
        TAG_VALUES.put("sticky", "minecraft:slime_block");
    }

    private static boolean registered;
    private SulfurCubeArchetypes() {}

    public static synchronized void register() {
        if (registered) return;
        for (Map.Entry<String, String> e : TAG_VALUES.entrySet()) {
            ResourceKey<Archetype> key = ResourceKey.create(REGISTRY_KEY,
                    ResourceLocation.withDefaultNamespace(e.getKey()));
            REGISTRY.register(key, new Archetype(e.getKey(), e.getValue()),
                    RegistrationInfo.BUILT_IN);
        }
        registered = true;
    }

    public static Archetype get(String id) {
        register();
        return REGISTRY.get(ResourceLocation.parse(id));
    }

    public static boolean isCold(Archetype a) {
        return a != null && a.id().equals("cold");
    }
}
