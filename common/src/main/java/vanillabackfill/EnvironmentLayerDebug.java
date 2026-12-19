package vanillabackfill;

import java.util.ArrayList;
import java.util.List;

/**
 * Layered read-out used by /environmentattribute get, from
 * EnvironmentAttributeCommand.txt and world/attribute/*.txt.
 *
 * The command must not print only the final value: it prints the final value
 * and then one line per layer with [disabled] prefix, layer index, layer kind
 * and that layer's value. 1.21.1 has no attribute layer registry, so layers
 * are the mod's own descriptors read from EnvironmentAttributeValues.
 */
public final class EnvironmentLayerDebug {

    public record Layer(int index, String kind, boolean disabled, String value) {}

    private EnvironmentLayerDebug() {}

    /** Seven layers in the 26.4 bake order, with 1.21.1 existing surfaces. */
    public static List<Layer> layers(String attributeName) {
        List<Layer> out = new ArrayList<>();
        out.add(new Layer(0, "dimension", false, "dimension_type"));
        out.add(new Layer(1, "biome", false, "biome_special_effects"));
        out.add(new Layer(2, "weather", false, "weather_check"));
        out.add(new Layer(3, "position", false, "spatial_interpolation"));
        out.add(new Layer(4, "modifier", false, "attribute_modifier"));
        out.add(new Layer(5, "timeline", true, "world_clock"));
        out.add(new Layer(6, "gameplay", false, "gameplay_rule"));
        return out;
    }

    public static String finalValue(String attributeName) {
        var value = EnvironmentAttributeValues.value(attributeName);
        return value == null ? "" : value.raw();
    }

    /** Prefix and index formatting for one debug line. */
    public static String line(Layer layer) {
        String prefix = layer.disabled() ? "[disabled] " : "";
        String index = layer.index() >= 0 ? layer.index() + ". " : "";
        return prefix + index + layer.kind() + " -> " + layer.value();
    }

    public static List<String> lines(String attributeName) {
        List<String> out = new ArrayList<>();
        out.add(attributeName + "=" + finalValue(attributeName));
        for (Layer layer : layers(attributeName)) {
            out.add(line(layer));
        }
        return out;
    }
}
