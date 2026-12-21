package vanillabackfill.content.poplar;

import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** 26.4 registers WoodType.POPLAR and uses BlockSetType.DEFAULT_WOOD for
 *  poplar buttons/plates/trapdoors. 1.21.1 has no poplar entries; both
 *  constructors are public, so a native-shaped pair is created here (the
 *  same approach PaleOakWood.java took and CI verified).
 *
 *  Approximation recorded in docs/known_diffs.md: a self-built
 *  BlockSetType("poplar") gives the default door/button sound set instead of
 *  26.4's DEFAULT_WOOD alias, and WoodType("poplar") has no 26.4 sign atlas
 *  entry because the sign cards are not landed. */
public final class PoplarWood {
    public static final BlockSetType POPLAR_SET = new BlockSetType("poplar");
    public static final WoodType POPLAR = new WoodType("poplar", POPLAR_SET);
    private PoplarWood() {}
}
