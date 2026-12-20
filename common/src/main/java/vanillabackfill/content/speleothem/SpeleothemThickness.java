package vanillabackfill.content.speleothem;

import net.minecraft.util.StringRepresentable;

/** Card icicle / sulfur_spike: 26.4 SpeleothemThickness.txt's five values,
 *  same serialization names, on 1.21.1's native StringRepresentable. */
public enum SpeleothemThickness implements StringRepresentable {
    TIP_MERGE("tip_merge"),
    TIP("tip"),
    FRUSTUM("frustum"),
    MIDDLE("middle"),
    BASE("base");

    private final String name;

    SpeleothemThickness(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.name;
    }
}
