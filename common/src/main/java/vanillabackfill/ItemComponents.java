package vanillabackfill;

import java.util.List;

/**
 * Item-component semantics from world/item/component/*.txt. 26.4 moved many
 * per-item hardcoded values into components; on 1.21.1 they are folded back
 * into this mod's own descriptors, never into the vanilla Item class.
 */
public final class ItemComponents {

    // Weapon.txt / SwingAnimation.txt
    public static final int ITEM_DURABILITY_PER_ATTACK = 1;
    public static final float AXE_BLOCK_DISABLE_SECONDS = 5.0F;
    public static final String DEFAULT_SWING_ANIMATION = "whack";
    public static final int DEFAULT_SWING_DURATION = 6;
    public static final int TICKS_PER_SECOND = 20;

    // BlocksAttacks.txt
    public static final float BLOCK_DELAY_SECONDS = 0.0F;
    public static final float DISABLE_COOLDOWN_SCALE = 1.0F;
    public static final float BLOCK_SOUND_VOLUME = 1.0F;
    public static final float DISABLE_SOUND_VOLUME = 0.8F;
    public static final float DEFAULT_REDUCTION_ANGLE = 90.0F;
    public static final float DEFAULT_REDUCTION_BASE = 0.0F;
    public static final float DEFAULT_REDUCTION_FACTOR = 1.0F;

    // Consumables.txt
    public static final float DEFAULT_CONSUME_SECONDS = 1.6F;
    public static final float HONEY_BOTTLE_SECONDS = 2.0F;
    public static final float DRIED_KELP_SECONDS = 0.8F;
    public static final float CHICKEN_HUNGER_CHANCE = 0.3F;
    public static final float POISONOUS_POTATO_CHANCE = 0.6F;
    public static final float ROTTEN_FLESH_HUNGER_CHANCE = 0.8F;
    public static final int WEAKNESS_600 = 600;
    public static final int REGENERATION_400 = 400;
    public static final int RESISTANCE_6000 = 6000;
    public static final int FIRE_RESISTANCE_6000 = 6000;
    public static final int ABSORPTION_2400 = 2400;

    // AttackRange.txt
    public static final float MIN_REACH = 0.0F;
    public static final float MAX_REACH = 3.0F;
    public static final float CREATIVE_MIN_REACH = 0.0F;
    public static final float CREATIVE_MAX_REACH = 5.0F;
    public static final float HITBOX_MARGIN = 0.3F;
    public static final float MOB_COEFFICIENT = 1.0F;
    public static final float MAX_FIELD_VALUE = 64.0F;
    public static final float MAX_MOB_COEFFICIENT = 2.0F;

    private ItemComponents() {}

    /** 禁用格挡刻: seconds * scale, rounded, non-positive gives 0. */
    public static int disableBlockTicks(float baseSeconds) {
        float seconds = baseSeconds * DISABLE_COOLDOWN_SCALE;
        return seconds > 0.0F ? Math.round(seconds * TICKS_PER_SECOND) : 0;
    }

    /** BlocksAttacks sound pitch: 0.8 + random * 0.4, for both sounds. */
    public static float soundPitch(float random) {
        return 0.8F + random * 0.4F;
    }

    /** Consumables: the 14 preset names, in spec order. */
    public static List<String> consumablePresets() {
        return List.of("DEFAULT_FOOD", "DEFAULT_DRINK", "HONEY_BOTTLE", "OMINOUS_BOTTLE",
                "DRIED_KELP", "CHICKEN", "ENCHANTED_GOLDEN_APPLE", "GOLDEN_APPLE",
                "POISONOUS_POTATO", "PUFFERFISH", "ROTTEN_FLESH", "SPIDER_EYE",
                "MILK_BUCKET", "CHORUS_FRUIT");
    }

    /** 1.6 seconds baseline except the named overrides. */
    public static float consumeSeconds(String preset) {
        return switch (preset) {
            case "HONEY_BOTTLE" -> HONEY_BOTTLE_SECONDS;
            case "DRIED_KELP" -> DRIED_KELP_SECONDS;
            default -> DEFAULT_CONSUME_SECONDS;
        };
    }

    public static boolean hasConsumeParticles(String preset) {
        return !"DEFAULT_DRINK".equals(preset)
                && !"HONEY_BOTTLE".equals(preset)
                && !"OMINOUS_BOTTLE".equals(preset)
                && !"MILK_BUCKET".equals(preset);
    }

    /** SwingAnimation: duration may be 0, but never negative. */
    public static boolean validSwingDuration(int duration) {
        return duration >= 0;
    }

    /** AttackRange codec constraints. */
    public static boolean validReach(float value, boolean margin, boolean coefficient) {
        if (coefficient) {
            return value >= 0.0F && value <= MAX_MOB_COEFFICIENT;
        }
        return margin ? value >= 0.0F && value <= 1.0F : value >= 0.0F && value <= MAX_FIELD_VALUE;
    }
}
