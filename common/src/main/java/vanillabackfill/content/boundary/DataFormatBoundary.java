package vanillabackfill.content.boundary;

import java.util.List;

/** Card data_format_26_4: the five 26.4 format-breaking registry/data
 *  channels named by the card (Registries / RecipeSerializers /
 *  LootItemConditionTypes / CriteriaTriggers / DialogTypes, plus the
 *  dynamic registry items villager_trade, block_sound_set, dispense
 *  behavior, sulfur_cube_archetype). The card explicitly says pack_format
 *  and DataVersion are EXCLUDED under 1.21.1's format and must not be
 *  written.
 *  1.21.1's native carriers are the five same-named 1.21.1 registries
 *  (BuiltInRegistries, RecipeSerializer, LootItemConditions,
 *  CriteriaTriggers) — all present and used by the already-landed cards —
 *  plus the data-pack channels that DO exist in 1.21.1 (recipe,
 *  loot_table, advancement, tags, structure, sounds.json). The 26.4-only
 *  dynamic registries and the dialog system are not injected; their exact
 *  ids are pinned here, and the absence of pack_format / DataVersion
 *  writes is a verified negative in the 5p axis. */
public final class DataFormatBoundary {
    private DataFormatBoundary() {}

    public static final List<String> FORMAT_BREAKING_CHANNELS = List.of(
        "core/registries/Registries", "world/item/crafting/RecipeSerializers",
        "world/level/storage/loot/predicates/LootItemConditionTypes",
        "advancements/triggers/CriteriaTriggers", "server/dialog/DialogTypes");
    public static final List<String> NATIVE_CARRIERS = List.of(
        "net.minecraft.core.registries.BuiltInRegistries",
        "net.minecraft.world.item.crafting.RecipeSerializer",
        "net.minecraft.world.level.storage.loot.predicates.LootItemConditions",
        "net.minecraft.advancements.CriteriaTriggers");
    public static final List<String> DYNAMIC_REGISTRIES = List.of(
        "villager_trade", "block_sound_set", "dispense_behavior",
        "sulfur_cube_archetype", "dialog", "chicken_variant",
        "cow_variant", "pig_variant", "frog_variant");
    /** Explicitly excluded by the card under the 1.21.1 format. */
    public static final List<String> EXCLUDED = List.of("pack_format", "DataVersion");
    /** 1.21.1 data-pack channels the landed cards actually use. */
    public static final List<String> LANDED_CHANNELS = List.of(
        "recipe", "loot_table", "advancement", "tags", "structure", "sounds.json");
}
