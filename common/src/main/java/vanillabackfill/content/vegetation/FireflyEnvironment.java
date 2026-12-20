package vanillabackfill.content.vegetation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * 26.4 EnvironmentAttributes.FIREFLY_BUSH_SOUNDS is a Boolean, positional,
 * syncable environment attribute with defaultValue(false); 26.4
 * FireflyBushBlock reads it via level.environmentAttributes().getValue(...).
 * 1.21.1 has no EnvironmentAttributes at all. This is the explicit carrier:
 * the 26.4 default (false) is kept, so the idle-sound branch stays gated
 * exactly as the 26.4 default does. Biome overrides of this attribute are an
 * open gap (documented in known_diffs.md), NOT a silent "always true".
 */
public final class FireflyEnvironment {
    private FireflyEnvironment() {}

    public static boolean fireflyBushSounds(Level level, BlockPos pos) {
        return false;
    }
}
