package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * GameRules.txt / GameRule.txt plus the clock, timeline and waypoint data
 * sources. 1.21.1 GameRules is untouched: these are mod-owned descriptors,
 * including the strict integer-rule bounds and feature-flag gating.
 */
public final class RuleClockLayers {

    /** Boolean rules with 26.4 defaults. */
    private static final Map<String, Boolean> BOOLEAN_RULES = new LinkedHashMap<>();

    /** Integer rules: default, lower bound, upper bound or -1 for unbounded. */
    public record IntRule(int defaultValue, int min, int max, String requiredFlag) {}

    private static final Map<String, IntRule> INT_RULES = new LinkedHashMap<>();

    private RuleClockLayers() {}

    static {
        String[] trueRules = {
                "doDaylightCycle", "doWeatherCycle", "allowPortalToNether", "doTileDrops",
                "blockExplosionDropDecay", "commandBlocksWork", "commandBlockOutput",
                "drowningDamage", "disableElytraMovementCheck", "endPearlsVanishOnDeath",
                "doEntityDrops", "fallDamage", "fireDamage", "forgiveDeadPlayers",
                "freezeDamage", "globalSoundEvents", "doMobLoot", "mobExplosionDropDecay",
                "mobGriefing", "naturalRegeneration", "playerMovementCheck",
                "projectilesCanBreakBlocks", "pvp", "raids", "sendCommandFeedback",
                "showAdvancementMessages", "showDeathMessages", "spawnerBlocksWork",
                "doMobSpawning", "spawnMonsters", "doPatrolSpawning", "doTraderSpawning",
                "spawnPhantoms", "spawnWanderingTraders", "spawnWardens",
                "spectatorsGenerateChunks", "vineSpreads", "tntExplodes",
                "universalAnger", "waterSourceConversion", "locatorBar",
                "logAdminCommands"};
        String[] falseRules = {
                "doImmediateRespawn", "keepInventory", "lavaSourceConversion",
                "limitedCrafting", "reducedDebugInfo", "tntExplosionDropDecay"};
        for (String rule : trueRules) {
            BOOLEAN_RULES.put(rule, true);
        }
        for (String rule : falseRules) {
            BOOLEAN_RULES.put(rule, false);
        }
        INT_RULES.put("maxFireSpreadRadiusAroundPlayer", new IntRule(128, -1, -1, ""));
        INT_RULES.put("maxBlockModifications", new IntRule(32768, 1, -1, ""));
        INT_RULES.put("maxCommandForkCount", new IntRule(65536, 0, -1, ""));
        INT_RULES.put("maxCommandChainLength", new IntRule(65536, 0, -1, ""));
        INT_RULES.put("maxEntityCramming", new IntRule(24, 0, -1, ""));
        INT_RULES.put("maxMinecartSpeed", new IntRule(8, 1, 1000, "minecart_improvements"));
        INT_RULES.put("maxSnowAccumulationHeight", new IntRule(1, 0, 8, ""));
        INT_RULES.put("playersNetherPortalCreativeDelay", new IntRule(0, 0, -1, ""));
        INT_RULES.put("playersNetherPortalDefaultDelay", new IntRule(80, 0, -1, ""));
        INT_RULES.put("playersSleepingPercentage", new IntRule(100, 0, -1, ""));
        INT_RULES.put("randomTickSpeed", new IntRule(3, 0, -1, ""));
        INT_RULES.put("spawnChunkRadius", new IntRule(10, 0, -1, ""));
    }

    public static Map<String, Boolean> booleanRules() {
        return BOOLEAN_RULES;
    }

    public static Map<String, IntRule> intRules() {
        return INT_RULES;
    }

    /** GameRule.deserialize: trailing characters are a hard error. */
    public static boolean deserializeStrict(String input, int consumed) {
        return consumed == input.length();
    }

    public static String descriptionId(String ruleId) {
        return "gamerule." + ruleId;
    }

    /** GameRules constructor: fill missing enabled rules, drop disabled ones. */
    public static Map<String, Integer> reconcile(Map<String, Integer> values, Set<String> enabledFlags) {
        Map<String, Integer> out = new LinkedHashMap<>(values);
        for (Map.Entry<String, IntRule> entry : INT_RULES.entrySet()) {
            String flag = entry.getValue().requiredFlag();
            boolean available = flag.isEmpty() || enabledFlags.contains(flag);
            if (available) {
                out.putIfAbsent(entry.getKey(), entry.getValue().defaultValue());
            } else {
                out.remove(entry.getKey());
            }
        }
        return out;
    }

    /** Strict integer bounds; -1 means unbounded. */
    public static boolean intValueValid(IntRule rule, int value) {
        return value >= rule.min() && (rule.max() < 0 || value <= rule.max());
    }

    /** /fillbiome volume cap uses maxBlockModifications. */
    public static int maxBlockModifications(Map<String, Integer> values) {
        return values.getOrDefault("maxBlockModifications", 32768);
    }

    /** Stopwatch vs clock: stopwatches use real time, clocks use game time. */
    public static List<String> clockSources() {
        return List.of("world_clock", "timeline", "server_stopwatch");
    }
}
