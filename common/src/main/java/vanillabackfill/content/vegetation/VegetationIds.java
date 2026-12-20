package vanillabackfill.content.vegetation;

import java.util.LinkedHashSet;
import java.util.Set;

/** Every id this content group owns, in the vanilla namespace. The injector
 *  reads blockIds() to select 26.4 assets/data for landed cards only. */
public final class VegetationIds {
    private VegetationIds() {}

    public static Set<String> blockIds() {
        return new LinkedHashSet<>(java.util.List.of(
            "bush"
        ));
    }
}
