package vanillabackfill.content.sulfur;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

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

    /** Card cold_sulfur_cube, IMPLEMENTED: 26.4 cold.json's
     *  location_based_effects / replace_disk, on 1.21.1's native Mob.tick,
     *  BlockState, FluidState, GameEvent.BLOCK_PLACE and setBlockAndUpdate.
     *  Exact 26.4 values: radius 3.0, height 1.0, offset (0,-1,0),
     *  frosted_ice age 0; predicate all_of(matching_block_tag air at +1Y,
     *  matching_blocks water, matching_fluids water source, unobstructed);
     *  requirements on ground AND no vehicle. The archetype registry that
     *  selects this effect in 26.4 is carried by SulfurCubeArchetypes. */
    @Override
    public void tick() {
        super.tick();
        Level level = this.level();
        if (level == null || level.isClientSide) return;
        if (!this.onGround() || this.isPassenger()) return;
        SulfurCubeArchetypes.register();
        BlockPos center = this.blockPosition().below(1);
        int radius = (int) vanillabackfill.content.boundary.ColdSulfurCube.RADIUS;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) continue;
                BlockPos pos = center.offset(dx, 0, dz);
                BlockState below = level.getBlockState(pos);
                if (!below.is(Blocks.WATER)) continue;
                if (!below.getFluidState().isSource()) continue;
                if (!level.getBlockState(pos.above()).isAir()) continue;
                if (!level.isEmptyBlock(pos.above())) continue;
                BlockState frosted = Blocks.FROSTED_ICE.defaultBlockState();
                level.setBlockAndUpdate(pos, frosted);
                level.gameEvent(GameEvent.BLOCK_PLACE, pos,
                        GameEvent.Context.of(this, frosted));
            }
        }
    }
}
