package vanillabackfill.content.palegarden;

import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Wood type for the new biome. Both constructors are public in 1.21.1. */
public final class PaleOakWood {
    public static final BlockSetType PALE_OAK_SET = new BlockSetType("pale_oak");
    public static final WoodType PALE_OAK = new WoodType("pale_oak", PALE_OAK_SET);
    private PaleOakWood() {}
}
