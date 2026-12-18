package vanillabackfill;

import java.util.List;

/** Single source of truth for player-facing toggles. Generated from content-defs/units.yaml. */
public final class ConfigOptions {
    private ConfigOptions() {}

    public record Option(String id, boolean defaultEnabled, String drop) {}

    public static final List<Option> OPTIONS = List.of(
    new Option("feature.bundle", true, "1.21.2"),
    new Option("world.pale_garden", true, "1.21.4"),
    new Option("feature.creaking", true, "1.21.4"),
    new Option("feature.creaking_heart", true, "1.21.4"),
    new Option("feature.leaf_litter", true, "1.21.5"),
    new Option("feature.firefly_bush", true, "1.21.5"),
    new Option("feature.cactus_flower", true, "1.21.5"),
    new Option("feature.wildflowers", true, "1.21.5"),
    new Option("feature.mob_variants", true, "1.21.5"),
    new Option("feature.happy_ghast", true, "1.21.6"),
    new Option("feature.dried_ghast", true, "1.21.6"),
    new Option("feature.ghast_harness", true, "1.21.6"),
    new Option("feature.shelf", true, "1.21.9"),
    new Option("feature.shelf_mushroom", true, "1.21.9"),
    new Option("feature.copper_golem", true, "1.21.9"),
    new Option("feature.copper_golem_statue", true, "1.21.9"),
    new Option("feature.copper_chest", true, "1.21.9"),
    new Option("feature.weathering_copper_blocks", true, "1.21.9"),
    new Option("feature.spear", true, "1.21.11"),
    new Option("feature.nautilus", true, "1.21.11"),
    new Option("feature.zombie_nautilus", true, "1.21.11"),
    new Option("feature.nautilus_armor", true, "1.21.11"),
    new Option("feature.baby_variants", true, "26.1"),
    new Option("world.speleothem", true, "26.2"),
    new Option("world.sulphur_caves", true, "26.2"),
    new Option("world.dappled_forest", true, "26.3"),
    new Option("world.abandoned_camp", true, "26.3"),
    new Option("feature.brittle_ice", true, "26.4"),
    new Option("feature.cracking_ice", true, "26.4"),
    new Option("feature.ice_crystal", true, "26.4"),
    new Option("feature.frostbite", true, "26.4"),
    new Option("feature.ice_ball", true, "26.4"),
    new Option("world.frozen_caves", true, "26.4"),
    new Option("internal.data_format_26_4", true, "26.4"),
    );

    public static boolean isEnabled(String id) {
        return OPTIONS.stream()
            .filter(o -> o.id().equals(id))
            .findFirst()
            .map(Option::defaultEnabled)
            .orElse(false);
    }
}
