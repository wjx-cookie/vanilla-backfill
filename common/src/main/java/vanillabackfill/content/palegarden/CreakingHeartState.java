package vanillabackfill.content.palegarden;

import net.minecraft.util.StringRepresentable;

/** 26.4 CreakingHeartState: same three values and serialised names. */
public enum CreakingHeartState implements StringRepresentable {
    UPROOTED("uprooted"),
    DORMANT("dormant"),
    AWAKE("awake");

    private final String name;
    CreakingHeartState(String name) { this.name = name; }
    @Override public String toString() { return this.name; }
    @Override public String getSerializedName() { return this.name; }
}
