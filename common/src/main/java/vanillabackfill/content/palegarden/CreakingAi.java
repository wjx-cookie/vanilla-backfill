package vanillabackfill.content.palegarden;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Card creaking, CreakingAi.txt. 1.21.1 has no Brain.provider form; the
 * activity update is expressed with the native brain memories. Values from
 * the pseudocode: 0.5 look threshold, 144.0 squared distance.
 */
public final class CreakingAi {
    private static final double LOOK_THRESHOLD = 0.5;
    private static final double ACTIVATION_DISTANCE_SQR = 144.0;
    private CreakingAi() {}

    public static void updateActivity(CreakingMob mob) {
        checkCanMove(mob);
    }

    public static boolean checkCanMove(CreakingMob mob) {
        List<Player> players = mob.getBrain().getMemory(MemoryModuleType.NEAREST_PLAYERS).orElse(List.of());
        boolean active = mob.isActive();
        if (players.isEmpty()) {
            if (active) mob.deactivate();
            return true;
        }
        boolean potentialTarget = false;
        for (Player player : players) {
            if (mob.canAttack(player) && !mob.isAlliedTo(player)) {
                potentialTarget = true;
                if ((!active || !wearsDisguise(player)) && isLookingAtMe(mob, player)) {
                    if (active) return false;
                    if (player.distanceToSqr(mob) < ACTIVATION_DISTANCE_SQR) {
                        mob.activate(player);
                        return false;
                    }
                }
            }
        }
        if (!potentialTarget && active) mob.deactivate();
        return true;
    }

    /** 26.4 LivingEntity.PLAYER_NOT_WEARING_DISGUISE_ITEM: head slot not in
     *  ItemTags.GAZE_DISGUISE_EQUIPMENT; non-players always true. */
    private static boolean wearsDisguise(Player player) {
        return player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                .is(PaleGardenTags.GAZE_DISGUISE_EQUIPMENT);
    }

    /** 26.4: isLookingAtMe(player, 0.5, false, true, getEyeY(),
     *  getY()+0.5*getScale(), (getEyeY()+getY())/2). 1.21.1 has no such
     *  overload; the three sample heights are preserved in the dot-product
     *  approximation, and the two booleans are recorded in known_diffs.md. */
    private static boolean isLookingAtMe(CreakingMob mob, Player player) {
        Vec3 eye = player.getEyePosition();
        double midY = mob.getY() + 0.5 * mob.getScale();
        double halfY = (mob.getEyeY() + mob.getY()) / 2.0;
        Vec3 look = player.getLookAngle();
        for (double sampleY : new double[]{mob.getEyeY(), midY, halfY}) {
            Vec3 to = new Vec3(mob.getX() - eye.x, sampleY - eye.y, mob.getZ() - eye.z).normalize();
            if (look.dot(to) > LOOK_THRESHOLD) return true;
        }
        return false;
    }
}
