package vanillabackfill.content;

import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * 26.4 wood types absent from 1.21.1. Both classes have public constructors in
 * 1.21.1, so no vanilla class is modified; the private register() helpers are
 * deliberately not called (they only affect codec lookup, which signs/fences
 * do not need at runtime).
 */
public final class BackfillWoodTypes {

    public static final BlockSetType PALE_OAK_SET = new BlockSetType("pale_oak");
    public static final WoodType PALE_OAK = new WoodType("pale_oak", PALE_OAK_SET);
    public static final BlockSetType POPLAR_SET = new BlockSetType("poplar");
    public static final WoodType POPLAR = new WoodType("poplar", POPLAR_SET);

    private BackfillWoodTypes() {}
}
