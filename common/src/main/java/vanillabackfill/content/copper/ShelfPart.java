package vanillabackfill.content.copper;

import net.minecraft.util.StringRepresentable;

/** Card shelf: 26.4 SideChainPart (SideChainPart.txt), rebuilt as a native
 *  1.21.1 StringRepresentable enum with the exact same four serialized names
 *  and the four transition tables. 1.21.1 has no such enum and no
 *  BlockStateProperties.SIDE_CHAIN_PART; ShelfBlock declares its own
 *  EnumProperty with the name "side_chain_part". */
public enum ShelfPart implements StringRepresentable {
    UNCONNECTED("unconnected"),
    RIGHT("right"),
    CENTER("center"),
    LEFT("left");

    private final String name;

    ShelfPart(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    @Override
    public String toString() {
        return this.getSerializedName();
    }

    /** 26.4 isConnected(). */
    public boolean isConnected() {
        return this != UNCONNECTED;
    }

    /** 26.4 isConnectionTowards(endPart). */
    public boolean isConnectionTowards(ShelfPart endPart) {
        return this == CENTER || this == endPart;
    }

    /** 26.4 isChainEnd(). */
    public boolean isChainEnd() {
        return this != CENTER;
    }

    /** 26.4 whenConnectedToTheRight(): UNCONNECTED/LEFT -> LEFT, RIGHT/CENTER -> CENTER. */
    public ShelfPart whenConnectedToTheRight() {
        return switch (this) {
            case UNCONNECTED, LEFT -> LEFT;
            case RIGHT, CENTER -> CENTER;
        };
    }

    /** 26.4 whenConnectedToTheLeft(): UNCONNECTED/RIGHT -> RIGHT, CENTER/LEFT -> CENTER. */
    public ShelfPart whenConnectedToTheLeft() {
        return switch (this) {
            case UNCONNECTED, RIGHT -> RIGHT;
            case CENTER, LEFT -> CENTER;
        };
    }

    /** 26.4 whenDisconnectedFromTheRight(): UNCONNECTED/LEFT -> UNCONNECTED, RIGHT/CENTER -> RIGHT. */
    public ShelfPart whenDisconnectedFromTheRight() {
        return switch (this) {
            case UNCONNECTED, LEFT -> UNCONNECTED;
            case RIGHT, CENTER -> RIGHT;
        };
    }

    /** 26.4 whenDisconnectedFromTheLeft(): UNCONNECTED/RIGHT -> UNCONNECTED, CENTER/LEFT -> LEFT. */
    public ShelfPart whenDisconnectedFromTheLeft() {
        return switch (this) {
            case UNCONNECTED, RIGHT -> UNCONNECTED;
            case CENTER, LEFT -> LEFT;
        };
    }
}
