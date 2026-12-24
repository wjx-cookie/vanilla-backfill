package vanillabackfill.content.sulfur;

import net.minecraft.util.StringRepresentable;

/** Card potent_sulfur: 26.4 PotentSulfurState.java (decompiled), exact enum
 *  constants and serialized names dry/wet/dormant/erupting/continuous.
 *  1.21.1 HAS StringRepresentable and EnumProperty.create: the native
 *  carrier for the BlockState "state" property. */
public enum PotentSulfurState implements StringRepresentable {
    DRY("dry"), WET("wet"), DORMANT("dormant"),
    ERUPTING("erupting"), CONTINUOUS("continuous");

    private final String name;
    PotentSulfurState(String name) { this.name = name; }

    @Override public String toString() { return this.name; }
    @Override public String getSerializedName() { return this.name; }
}
