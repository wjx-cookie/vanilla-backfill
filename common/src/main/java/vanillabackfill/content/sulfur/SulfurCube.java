package vanillabackfill.content.sulfur;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/** Card sulfur_cube: 26.4 SulfurCube.java (decompiled) + SulfurCubeArchetype
 *  / SulfurCubeArchetypes. The 26.4 constants are pinned here on the exact
 *  1.21.1 native carrier for a new vanilla-namespace mob: EntityType.Builder
 *  + Mob (1.21.1 has no AbstractCubeMob, no SulfurCubeArchetype registry,
 *  no SynchedEntityData-based size/fuse chain or cube Brain).
 *  26.4: SPLIT_COUNT 2, MIN_SIZE 1, MAX_SIZE 2, PICKUP_TIMER_DURATION 100,
 *  PUSH_DISTANCE_THRESHOLD 1.3, MAX_PLAYER_PUSH_SPEED 0.5,
 *  PLAYER_PUSH_SPEED_SCALE_MULTIPLIER 0.3, VEHICLE_PUSH_SPEED_SCALE_MULTIPLIER
 *  0.16, VERTICAL_PUSH_MULTIPLIER 0.3, HORIZONTAL_HIT_ANGLE_SCALE 1.6,
 *  VERTICAL_HIT_ANGLE_SCALE 0.5, VERTICAL_POSITION_ANGLE_SCALE 0.8,
 *  EXTRA_KNOCKBACK_DAMPENING 0.25; floating amplitude 0.2*sin(tick*0.4). */
public final class SulfurCube extends Mob {
    public static final int SPLIT_COUNT = 2;
    public static final int MIN_SIZE = 1;
    public static final int MAX_SIZE = 2;
    public static final int PICKUP_TIMER_DURATION = 100;
    public static final double PUSH_DISTANCE_THRESHOLD = 1.3D;
    public static final double MAX_PLAYER_PUSH_SPEED = 0.5D;
    public static final float PLAYER_PUSH_SPEED_SCALE_MULTIPLIER = 0.3F;
    public static final float VEHICLE_PUSH_SPEED_SCALE_MULTIPLIER = 0.16F;
    public static final float VERTICAL_PUSH_MULTIPLIER = 0.3F;
    public static final float HORIZONTAL_HIT_ANGLE_SCALE = 1.6F;
    public static final float VERTICAL_HIT_ANGLE_SCALE = 0.5F;
    public static final float VERTICAL_POSITION_ANGLE_SCALE = 0.8F;
    public static final float EXTRA_KNOCKBACK_DAMPENING = 0.25F;
    public static final float FLOATING_AMPLITUDE = 0.2F;
    public static final float FLOATING_FREQUENCY = 0.4F;

    public SulfurCube(EntityType<? extends SulfurCube> type, Level level) {
        super(type, level);
    }
}
