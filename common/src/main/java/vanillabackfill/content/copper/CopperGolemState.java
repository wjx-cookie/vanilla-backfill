package vanillabackfill.content.copper;

import net.minecraft.util.StringRepresentable;

/** 26.4 CopperGolemState.java: five states with the exact serialized names
 *  and ids. 1.21.1 has no COPPER_GOLEM_STATE entity data serializer, so the
 *  synched data carries the ordinal as an INT (see CopperGolem). */
public enum CopperGolemState implements StringRepresentable {
    IDLE("idle", 0),
    GETTING_ITEM("getting_item", 1),
    GETTING_NO_ITEM("getting_no_item", 2),
    DROPPING_ITEM("dropping_item", 3),
    DROPPING_NO_ITEM("dropping_no_item", 4);

    private final String name;
    private final int id;
    CopperGolemState(String name, int id) { this.name = name; this.id = id; }
    @Override public String getSerializedName() { return this.name; }
    public int id() { return this.id; }

    public static CopperGolemState byId(int id) {
        CopperGolemState[] values = values();
        return id >= 0 && id < values.length ? values[id] : values[0];
    }
}
