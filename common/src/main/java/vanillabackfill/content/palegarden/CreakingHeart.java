package vanillabackfill.content.palegarden;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** State properties of card creaking_heart, shared with the creaking card. */
public final class CreakingHeart {
    public static final EnumProperty<net.minecraft.core.Direction.Axis> AXIS = BlockStateProperties.AXIS;
    public static final EnumProperty<CreakingHeartState> STATE =
            EnumProperty.create("state", CreakingHeartState.class);
    public static final BooleanProperty NATURAL = BlockStateProperties.NATURAL;
    private CreakingHeart() {}
}
