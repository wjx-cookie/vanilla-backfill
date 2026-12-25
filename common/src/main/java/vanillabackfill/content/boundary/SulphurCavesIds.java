package vanillabackfill.content.boundary;

import java.util.List;

/** Card sulphur_caves: 26.4 ships exactly two data files,
 *  data/minecraft/worldgen/biome/sulfur_caves.json (biome with an
 *  "attributes" field, effects, features and spawns) and
 *  data/minecraft/worldgen/material_rule/overworld/biome_surface/
 *  sulfur_caves.json (a minecraft:sequence surface rule).
 *  1.21.1's native carriers are net.minecraft.world.level.biome.Biome /
 *  BiomeSpecialEffects, net.minecraft.world.level.levelgen.SurfaceRules and
 *  the code-built biome registry (BuiltInRegistries.BIOME). 1.21.1 has NO
 *  data/minecraft/worldgen/biome or data/minecraft/worldgen/material_rule
 *  data-pack channel, no biome "attributes" field and no dynamic biome
 *  registration: injecting either json would be a dead file (or a data-pack
 *  load error), so the exact ids/config are pinned here and the injection
 *  is a verified negative in the 5p axis. */
public final class SulphurCavesIds {
    private SulphurCavesIds() {}

    public static final String BIOME_ID = "sulfur_caves";
    public static final List<String> DATA_FILES = List.of(
        "data/minecraft/worldgen/biome/sulfur_caves.json",
        "data/minecraft/worldgen/material_rule/overworld/biome_surface/sulfur_caves.json");
    public static final String CARRIER = "net.minecraft.world.level.biome.Biome";
    public static final List<String> NATIVE_CARRIERS = List.of(
        "net.minecraft.world.level.biome.BiomeSpecialEffects",
        "net.minecraft.world.level.levelgen.SurfaceRules");

    /** Exact 26.4 biome json top-level fields and pinned values. */
    public static final List<String> BIOME_FIELDS = List.of(
        "attributes", "carvers", "downfall", "effects", "features",
        "has_precipitation", "temperature");
    public static final String MUSIC_SOUND = "minecraft:music.overworld.sulfur_caves";
    public static final int MUSIC_MIN_DELAY = 12000;
    public static final int MUSIC_MAX_DELAY = 24000;
    public static final String SURFACE_RULE_TYPE = "minecraft:sequence";
    public static final String SURFACE_RULE_FIRST = "minecraft:overworld/sulfur_cave_bands";
    public static final String SURFACE_RULE_SECOND = "minecraft:stone";
}
