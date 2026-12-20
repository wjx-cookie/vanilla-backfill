package vanillabackfill.content.block;

import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Algebraic expansion of 26.4 SegmentableBlock.getShapeCalculator, using
 * 1.21.1 Shapes/Block.box. Equivalent to 1.21.1 PinkPetalsBlock's shape table
 * but keeps the 26.4 segment_amount property and per-block shape height.
 */
public final class SegmentShapes {

    private SegmentShapes() {}

    public static Function<BlockState, VoxelShape> calculator(EnumProperty<Direction> facing, IntegerProperty amount, double height) {
        VoxelShape[] quadrants = {
            Block.box(8.0, 0.0, 8.0, 16.0, height, 16.0),
            Block.box(8.0, 0.0, 0.0, 16.0, height, 8.0),
            Block.box(0.0, 0.0, 0.0, 8.0, height, 8.0),
            Block.box(0.0, 0.0, 8.0, 8.0, height, 16.0)
        };
        return state -> {
            VoxelShape shape = Shapes.empty();
            Direction direction = state.getValue(facing);
            int count = state.getValue(amount);
            for (int i = 0; i < count; i++) {
                shape = Shapes.or(shape, quadrants[Math.floorMod(i - direction.get2DDataValue(), 4)]);
                direction = direction.getCounterClockWise();
            }
            return shape.singleEncompassing();
        };
    }
}
