package vanillabackfill.content.vegetation;

import java.util.function.BiFunction;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 26.4 SegmentableBlock.getShapeCalculator / Shapes.rotateHorizontal,
 * expressed with 1.21.1 primitives. Verified two ways:
 *
 *  1) 26.4 rotateHorizontal(north) maps NORTH->IDENTITY, EAST->Y90,
 *     SOUTH->Y180, WEST->Y270 around BLOCK_CENTER; north is
 *     Block.box(0,0,0,8,height,8) (the -x,-z quadrant). So the four
 *     direction shapes are NW, NE, SE, SW respectively.
 *  2) 26.4's loop starts at FACING and calls getCounterClockWise() each
 *     round; with 1.21.1 Direction data2d (NORTH=2/SOUTH=0/WEST=1/EAST=3)
 *     that is floorMod(d0 - i, 4). 1.21.1 PinkPetalsBlock's own table uses
 *     exactly Math.floorMod(i - direction.get2DDataValue(), 4) over
 *     [SE, NE, NW, SW]. The two produce the same quadrant sequence for all
 *     4 FACING x 4 AMOUNT combinations; this is the old method doing 26.4's
 *     job, so no extra rotation inside the loop.
 *
 * A previous implementation added
 * "direction = direction.getCounterClockWise()" inside an index loop, giving
 * floorMod(2i - d0, 4) (step 2, repeated quadrants). That line is absent
 * here by construction: the index itself carries the rotation.
 */
public final class SegmentShapes {
    private SegmentShapes() {}

    /** Quadrants in 1.21.1 PinkPetalsBlock order, parameterised by height. */
    private static VoxelShape[] quadrants(double height) {
        return new VoxelShape[]{
            Shapes.box(8.0, 0.0, 8.0, 16.0, height, 16.0),  // SE
            Shapes.box(8.0, 0.0, 0.0, 16.0, height, 8.0),   // NE
            Shapes.box(0.0, 0.0, 0.0, 8.0, height, 8.0),    // NW
            Shapes.box(0.0, 0.0, 8.0, 8.0, height, 16.0)    // SW
        };
    }

    /** 26.4 getShapeForEachState(getShapeCalculator(FACING, AMOUNT)). */
    public static BiFunction<Direction, Integer, VoxelShape> calculator(double height) {
        VoxelShape[] shapes = quadrants(height);
        return Util.memoize((direction, amount) -> {
            int d0 = direction.get2DDataValue();
            VoxelShape shape = Shapes.empty();
            for (int i = 0; i < amount; i++) {
                int j = Math.floorMod(i - d0, 4);
                shape = Shapes.or(shape, shapes[j]);
            }
            return shape.singleEncompassing();
        });
    }
}
