package vanillabackfill.content.copper;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.WeatheringCopper;

/** 26.4 CopperGolemOxidationLevels.java (55 lines), exact sound mapping.
 *  UNAFFECTED and EXPOSED share the plain sound family; WEATHERED and
 *  OXIDIZED use their own. The four texture/eyeTexture fields are
 *  26.4-renderer-only and are not read by any 1.21.1 class (known_diffs).
 *  All ids are exact 26.4 SoundEvents.java:302-320 strings, registered by
 *  CopperSounds and gated on exact audio. */
public final class CopperGolemOxidationLevels {
    private CopperGolemOxidationLevels() {}

    public static final class Level {
        public final String spinHead, hurt, death, step, texture, eyeTexture;
        Level(String spinHead, String hurt, String death, String step,
              String texture, String eyeTexture) {
            this.spinHead = spinHead; this.hurt = hurt;
            this.death = death; this.step = step;
            this.texture = texture; this.eyeTexture = eyeTexture;
        }
    }

    private static final String TEX = "textures/entity/copper_golem/";
    private static final Level UNAFFECTED = new Level(
            "entity.copper_golem.spin", "entity.copper_golem.hurt",
            "entity.copper_golem.death", "entity.copper_golem.step",
            TEX + "copper_golem.png", TEX + "copper_golem_eyes.png");
    private static final Level EXPOSED = new Level(
            "entity.copper_golem.spin", "entity.copper_golem.hurt",
            "entity.copper_golem.death", "entity.copper_golem.step",
            TEX + "copper_golem_exposed.png", TEX + "copper_golem_eyes_exposed.png");
    private static final Level WEATHERED = new Level(
            "entity.copper_golem_weathered.spin", "entity.copper_golem_weathered.hurt",
            "entity.copper_golem_weathered.death", "entity.copper_golem_weathered.step",
            TEX + "copper_golem_weathered.png", TEX + "copper_golem_eyes_weathered.png");
    private static final Level OXIDIZED = new Level(
            "entity.copper_golem_oxidized.spin", "entity.copper_golem_oxidized.hurt",
            "entity.copper_golem_oxidized.death", "entity.copper_golem_oxidized.step",
            TEX + "copper_golem_oxidized.png", TEX + "copper_golem_eyes_oxidized.png");

    public static Level get(WeatheringCopper.WeatherState state) {
        return switch (state) {
            case EXPOSED -> EXPOSED;
            case WEATHERED -> WEATHERED;
            case OXIDIZED -> OXIDIZED;
            default -> UNAFFECTED;
        };
    }

    public static SoundEvent spinHead(WeatheringCopper.WeatherState s) { return CopperSounds.get(get(s).spinHead); }
    public static SoundEvent hurt(WeatheringCopper.WeatherState s) { return CopperSounds.get(get(s).hurt); }
    public static SoundEvent death(WeatheringCopper.WeatherState s) { return CopperSounds.get(get(s).death); }
    public static SoundEvent step(WeatheringCopper.WeatherState s) { return CopperSounds.get(get(s).step); }
}
