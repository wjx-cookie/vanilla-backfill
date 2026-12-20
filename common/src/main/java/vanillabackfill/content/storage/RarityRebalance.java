package vanillabackfill.content.storage;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import vanillabackfill.BackfillGuards;

/**
 * Card item_rarity_rebalance: the 85-item difference between 26.4 Items.java
 * (116 explicit .rarity(...) fields) and 1.21.1 Items.java (59), obtained by
 * comparing every "public static final Item" block in both files. 1.21.1 items
 * with no explicit rarity stay COMMON; 26.4 assigns UNCOMMON/RARE/EPIC.
 *
 * This is the "个别覆盖性改动" the group card allows: only the tooltip colour
 * changes, never stacking, use or drops. The guarded mixin reproduces 26.4
 * ItemStack.getRarity() verbatim (its enchantment switch is identical to
 * 1.21.1 line for line), so enchanted items still promote correctly.
 */
public final class RarityRebalance {
    private RarityRebalance() {}

    private static final Map<String, Rarity> TARGETS = new HashMap<>();

    static {
        put("sniffer_egg", Rarity.UNCOMMON);
        put("conduit", Rarity.UNCOMMON);
        put("elytra", Rarity.EPIC);
        put("test_block", Rarity.EPIC);
        put("test_instance_block", Rarity.EPIC);
        put("chainmail_helmet", Rarity.UNCOMMON);
        put("chainmail_chestplate", Rarity.UNCOMMON);
        put("chainmail_leggings", Rarity.UNCOMMON);
        put("chainmail_boots", Rarity.UNCOMMON);
        put("enchanted_golden_apple", Rarity.RARE);
        put("recovery_compass", Rarity.UNCOMMON);
        put("wither_skeleton_skull", Rarity.RARE);
        put("dragon_head", Rarity.EPIC);
        put("nether_star", Rarity.RARE);
        put("enchanted_book", Rarity.RARE);
        put("music_disc_13", Rarity.UNCOMMON);
        put("music_disc_cat", Rarity.UNCOMMON);
        put("music_disc_blocks", Rarity.UNCOMMON);
        put("music_disc_bounce", Rarity.UNCOMMON);
        put("music_disc_chirp", Rarity.UNCOMMON);
        put("music_disc_creator_music_box", Rarity.UNCOMMON);
        put("music_disc_far", Rarity.UNCOMMON);
        put("music_disc_flurry", Rarity.UNCOMMON);
        put("music_disc_lava_chicken", Rarity.RARE);
        put("music_disc_mall", Rarity.UNCOMMON);
        put("music_disc_mellohi", Rarity.UNCOMMON);
        put("music_disc_stal", Rarity.UNCOMMON);
        put("music_disc_strad", Rarity.UNCOMMON);
        put("music_disc_ward", Rarity.UNCOMMON);
        put("music_disc_11", Rarity.UNCOMMON);
        put("music_disc_wait", Rarity.UNCOMMON);
        put("music_disc_relic", Rarity.UNCOMMON);
        put("music_disc_5", Rarity.UNCOMMON);
        put("music_disc_precipice", Rarity.UNCOMMON);
        put("music_disc_tears", Rarity.UNCOMMON);
        put("disc_fragment_5", Rarity.UNCOMMON);
        put("trident", Rarity.RARE);
        put("nautilus_shell", Rarity.UNCOMMON);
        put("skull_banner_pattern", Rarity.RARE);
        put("mojang_banner_pattern", Rarity.RARE);
        put("goat_horn", Rarity.UNCOMMON);
        put("echo_shard", Rarity.UNCOMMON);
        put("netherite_upgrade_smithing_template", Rarity.UNCOMMON);
        put("sentry_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("dune_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("coast_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("wild_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("ward_armor_trim_smithing_template", Rarity.RARE);
        put("eye_armor_trim_smithing_template", Rarity.RARE);
        put("vex_armor_trim_smithing_template", Rarity.RARE);
        put("tide_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("snout_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("rib_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("spire_armor_trim_smithing_template", Rarity.RARE);
        put("wayfinder_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("shaper_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("silence_armor_trim_smithing_template", Rarity.EPIC);
        put("raiser_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("host_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("flow_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("bolt_armor_trim_smithing_template", Rarity.UNCOMMON);
        put("angler_pottery_sherd", Rarity.UNCOMMON);
        put("archer_pottery_sherd", Rarity.UNCOMMON);
        put("arms_up_pottery_sherd", Rarity.UNCOMMON);
        put("blade_pottery_sherd", Rarity.UNCOMMON);
        put("brewer_pottery_sherd", Rarity.UNCOMMON);
        put("burn_pottery_sherd", Rarity.UNCOMMON);
        put("danger_pottery_sherd", Rarity.UNCOMMON);
        put("explorer_pottery_sherd", Rarity.UNCOMMON);
        put("flow_pottery_sherd", Rarity.UNCOMMON);
        put("friend_pottery_sherd", Rarity.UNCOMMON);
        put("guster_pottery_sherd", Rarity.UNCOMMON);
        put("heart_pottery_sherd", Rarity.UNCOMMON);
        put("heartbreak_pottery_sherd", Rarity.UNCOMMON);
        put("howl_pottery_sherd", Rarity.UNCOMMON);
        put("miner_pottery_sherd", Rarity.UNCOMMON);
        put("mourner_pottery_sherd", Rarity.UNCOMMON);
        put("plenty_pottery_sherd", Rarity.UNCOMMON);
        put("prize_pottery_sherd", Rarity.UNCOMMON);
        put("scrape_pottery_sherd", Rarity.UNCOMMON);
        put("sheaf_pottery_sherd", Rarity.UNCOMMON);
        put("shelter_pottery_sherd", Rarity.UNCOMMON);
        put("skull_pottery_sherd", Rarity.UNCOMMON);
        put("snort_pottery_sherd", Rarity.UNCOMMON);
        put("ominous_bottle", Rarity.UNCOMMON);
    }

    private static void put(String id, Rarity rarity) {
        TARGETS.put(id, rarity);
    }

    public static int size() {
        return TARGETS.size();
    }

    /** Returns null for any item outside the rebalance (guard miss). */
    public static Rarity baseRarity(ItemStack stack) {
        if (!BackfillGuards.active() || stack.isEmpty()) return null;
        return TARGETS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
    }

    /** 26.4 ItemStack.getRarity() verbatim, with the rebalanced base value. */
    public static Rarity rarity(ItemStack stack, Rarity base) {
        if (!stack.isEnchanted()) return base;
        return switch (base) {
            case COMMON, UNCOMMON -> Rarity.RARE;
            case RARE -> Rarity.EPIC;
            default -> base;
        };
    }
}
