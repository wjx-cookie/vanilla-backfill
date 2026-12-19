package vanillabackfill;

/**
 * Content-block constants and predicates transcribed from
 * world/level/block/*.txt. These are the numbers that decide observable
 * behaviour: growth limits, tick delays, probabilities, signal strengths and
 * shape boxes. Written inside the mod, with no vanilla block subclass replaced.
 */
public final class BlockBehaviours {

    private BlockBehaviours() {}

    // IcicleBlock.txt
    public static final int ICICLE_MAX_GROWTH = 4;
    public static final int ICICLE_MELT_LIGHT = 4;
    public static final float ICICLE_DRIP_CHANCE = 0.02F;
    public static final int ICICLE_LAND_SOUND_EVENT = 1055;

    // BrittleIceBlock.txt / CrackingIceBlock.txt
    public static final int BRITTLE_ICE_TICK_DELAY = 24;
    public static final int CRACKING_ICE_MAX_AGE = 3;
    public static final int CRACKING_PARTICLE_WORLD_EVENT = 2014;

    // BushBlock.txt / CactusFlowerBlock.txt
    public static final double BUSH_DEFAULT_SHAPE_HEIGHT = 13.0D;
    public static final double CACTUS_FLOWER_SHAPE_WIDTH = 14.0D;
    public static final double CACTUS_FLOWER_SHAPE_HEIGHT = 12.0D;

    // FireflyBushBlock.txt
    public static final float FIREFLY_CHANCE = 0.7F;
    public static final double FIREFLY_HORIZONTAL_RANGE = 10.0D;
    public static final double FIREFLY_VERTICAL_RANGE = 5.0D;
    public static final int FIREFLY_MAX_LIGHT = 13;
    public static final int AMBIENT_SOUND_DENOMINATOR = 30;

    // EyeblossomBlock.txt
    public static final int EYEBLOSSOM_HORIZONTAL_RADIUS = 3;
    public static final int EYEBLOSSOM_VERTICAL_RADIUS = 2;
    public static final int EYEBLOSSOM_BEE_POISON_TICKS = 25;
    public static final float EYEBLOSSOM_OPEN_EFFECT_SECONDS = 11.0F;
    public static final float EYEBLOSSOM_CLOSED_EFFECT_SECONDS = 7.0F;
    public static final int EYEBLOSSOM_OPEN_PARTICLE_COLOR = 16545810;
    public static final int EYEBLOSSOM_CLOSED_PARTICLE_COLOR = 6250335;
    public static final int EYEBLOSSOM_IDLE_SOUND_DENOMINATOR = 700;

    // DriedGhastBlock.txt
    public static final int DRIED_GHAST_MAX_HYDRATION = 3;
    public static final int DRIED_GHAST_HYDRATION_DELAY = 5000;
    public static final double DRIED_GHAST_SHAPE_SIZE = 10.0D;

    // ShelfMushroomBlock.txt / StrawBedBlock.txt
    public static final int SHELF_MUSHROOM_MAX_AGE = 1;
    public static final double STRAW_BED_BASE_HEIGHT = 4.0D;
    public static final double STRAW_BED_PILLOW_HEIGHT = 5.0D;

    // TestBlock.txt
    public static final int TEST_BLOCK_CHARGED_SIGNAL = 15;

    // SulfurSpikeBlock.txt / SpeleothemBlock.txt
    public static final int SULFUR_SPIKE_MAX_GROWTH = 2;
    public static final int SULFUR_SPIKE_LAND_SOUND_EVENT = 1052;
    public static final int SPELEOTHEM_FALL_DELAY = 2;
    public static final float SPELEOTHEM_TRIDENT_BREAK_SPEED = 0.6F;
    public static final float SPELEOTHEM_DAMAGE_PER_SIZE = 1.0F;
    public static final float SPELEOTHEM_MAX_DAMAGE = 40.0F;
    public static final int SPELEOTHEM_DAMAGE_MAX_HEIGHT = 6;
    public static final float SPELEOTHEM_GROWTH_DAYS = 5.0F;
    public static final float SPELEOTHEM_GROWTH_CHANCE = 0.011377778F;
    public static final int SPELEOTHEM_MAX_GROWTH = 7;
    public static final int SPELEOTHEM_STALAGMITE_SEARCH = 10;
    public static final float SPELEOTHEM_FALL_DISTANCE_OFFSET = 2.5F;
    public static final int SPELEOTHEM_DAMAGE_FACTOR = 2;

    /** IcicleBlock: cannot grow under block light above the melt threshold. */
    public static boolean icicleCanGrow(boolean parentCanGrow, int blockLight, boolean isStalactite) {
        return parentCanGrow && blockLight <= ICICLE_MELT_LIGHT && isStalactite;
    }

    public static boolean icicleDrip(float random) {
        return random <= ICICLE_DRIP_CHANCE;
    }

    /** BrittleIceBlock: 24 ticks regardless of random source. */
    public static int brittleIceTickDelay() {
        return BRITTLE_ICE_TICK_DELAY;
    }

    /** CrackingIceBlock: age < 3 advances one step and returns false (not melted). */
    public static boolean slightMeltAdvanced(int age) {
        return age < CRACKING_ICE_MAX_AGE;
    }

    public static boolean crackingParticles(int age) {
        return age == 0;
    }

    /** FireflyBushBlock: one particle position with zero velocity. */
    public static double[] fireflyOffset(double rx, double ry, double rz) {
        return new double[] {
                rx * FIREFLY_HORIZONTAL_RANGE - FIREFLY_HORIZONTAL_RANGE / 2.0D,
                ry * FIREFLY_VERTICAL_RANGE,
                rz * FIREFLY_HORIZONTAL_RANGE - FIREFLY_HORIZONTAL_RANGE / 2.0D
        };
    }

    public static boolean fireflyParticle(int maxLocalRawBrightness, float random) {
        return maxLocalRawBrightness <= FIREFLY_MAX_LIGHT && random <= FIREFLY_CHANCE;
    }

    public static boolean fireflyAmbientSound(int randomNextInt) {
        return randomNextInt == 0;
    }

    /** EyeblossomBlock: transition delay between distance*5 and distance*10. */
    public static int[] eyeblossomNeighbourDelay(double distance) {
        return new int[] {(int) Math.ceil(distance * 5.0D), (int) Math.ceil(distance * 10.0D)};
    }

    public static boolean eyeblossomIdleSound(int randomNextInt) {
        return randomNextInt == 0;
    }

    /** DriedGhastBlock: level 3 is ready to spawn a ghastling. */
    public static boolean driedGhastReady(int hydration) {
        return hydration == DRIED_GHAST_MAX_HYDRATION;
    }

    public static int nextHydration(int level) {
        return Math.min(level + 1, DRIED_GHAST_MAX_HYDRATION);
    }

    /** TestBlock: only START mode with a charged entity gives 15. */
    public static int testBlockSignal(boolean startMode, boolean charged) {
        return !startMode ? 0 : (charged ? TEST_BLOCK_CHARGED_SIGNAL : 0);
    }

    /** SpeleothemBlock: damage per block per size, capped at 40. */
    public static float speleothemDamage(int height, int size) {
        return Math.min(SPELEOTHEM_MAX_DAMAGE,
                height * size * SPELEOTHEM_DAMAGE_PER_SIZE * SPELEOTHEM_DAMAGE_FACTOR);
    }

    public static boolean speleothemBrokenByTrident(double speed) {
        return speed >= SPELEOTHEM_TRIDENT_BREAK_SPEED;
    }
}
