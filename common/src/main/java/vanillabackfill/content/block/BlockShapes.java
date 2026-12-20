package vanillabackfill.content.block;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Algebraic expansion of 26.4 shape helpers that 1.21.1 does not have:
 * Block.column(horizontalWidth, minY, maxY) and Block.boxZ(...).
 * The centred-square result is identical to the 26.4 box maths.
 */
public final class BlockShapes {

    private BlockShapes() {}

    public static VoxelShape column(double horizontal, double minY, double maxY) {
        double half = (16.0 - horizontal) / 2.0;
        return Shapes.box(half, minY, half, 16.0 - half, maxY, 16.0 - half);
    }

    public static VoxelShape boxCentered(double width, double height, double depth) {
        double x = (16.0 - width) / 2.0;
        double z = (16.0 - depth) / 2.0;
        return Shapes.box(x, 0.0, z, 16.0 - x, height, 16.0 - z);
    }
}
