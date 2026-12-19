package vanillabackfill;

/**
 * Spear AI, from SpearApproach.txt / SpearAttack.txt / SpearRetreat.txt and
 * SpearUseGoal.txt. Two equivalent shapes: the brain-behaviour state machine
 * and the Goal state object used by monster classes. Both are pure state
 * logic; the guarded hook drives navigation on the 1.21.1 side.
 */
public final class SpearAi {

    /** SpearAttack.txt: relocation 6..7 blocks; passenger adds 2. */
    public static final int MIN_RELOCATE_DISTANCE = 6;
    public static final int MAX_RELOCATE_DISTANCE = 7;
    public static final int PASSENGER_BONUS = 2;

    /** SpearRetreat.txt: cooldown 9..11 blocks, longest flee 100 ticks. */
    public static final int MIN_COOLDOWN_DISTANCE = 9;
    public static final int MAX_COOLDOWN_DISTANCE = 11;
    public static final int MAX_FLEE_TICKS = 100;

    /** SpearUseGoal.txt: look at target at 30/30 degrees. */
    public static final float LOOK_YAW_DEGREES = 30.0F;
    public static final float LOOK_PITCH_DEGREES = 30.0F;

    public enum State { APPROACH, WINDUP, RETREAT }

    private SpearAi() {}

    /** SpearApproach.canStillUse: attackable and far enough. */
    public static boolean approachContinues(boolean attackable, double distanceSq, double approachDistanceSq) {
        return attackable && distanceSq > approachDistanceSq;
    }

    /** SpearApproach.stop: state moves APPROACH -> WINDUP. */
    public static State afterApproach() {
        return State.WINDUP;
    }

    /** SpearAttack.checkExtraStartConditions. */
    public static boolean windupStarts(State memory, boolean attackable, boolean usingItem) {
        State state = memory == null ? State.APPROACH : memory;
        return state == State.WINDUP && attackable && !usingItem;
    }

    /** SpearAttack.canStillUse. */
    public static boolean windupContinues(int engagementTicks, boolean attackable) {
        return engagementTicks > 0 && attackable;
    }

    /** SpearAttack.tick: pick a relocation point at 6..7 blocks (+2 if passenger). */
    public static double[] relocateRange(double distance, boolean passenger) {
        double bonus = passenger ? PASSENGER_BONUS : 0.0D;
        return new double[] {
                MIN_RELOCATE_DISTANCE + bonus - distance,
                MAX_RELOCATE_DISTANCE + bonus - distance
        };
    }

    /** SpearAttack.stop: state WINDUP -> RETREAT. */
    public static State afterWindup() {
        return State.RETREAT;
    }

    /** SpearRetreat.checkExtraStartConditions: cooldown point must exist. */
    public static double[] retreatRange(double distance, boolean passenger) {
        double bonus = passenger ? PASSENGER_BONUS : 0.0D;
        return new double[] {
                Math.max(0.0D, MIN_COOLDOWN_DISTANCE + bonus - distance),
                Math.max(1.0D, MAX_COOLDOWN_DISTANCE + bonus - distance)
        };
    }

    public static boolean retreatContinues(int fleeTicks, boolean fleePosPresent,
            boolean navigationDone, boolean attackable) {
        return fleeTicks < MAX_FLEE_TICKS && fleePosPresent && !navigationDone && attackable;
    }

    /** SpearRetreat.stop erases the state memory so APPROACH can start again. */
    public static State afterRetreat() {
        return null;
    }

    /** Charge speed: root vehicle is a living entity -> its coefficient, else 1.0. */
    public static float speedScale(boolean rootVehicleLiving, float vehicleChargeSpeed) {
        return rootVehicleLiving ? vehicleChargeSpeed : 1.0F;
    }

    /** Goal state object, from SpearUseGoal.txt. */
    public static final class UseState {
        private int engagementTicks = -1;
        private int fleeTicks = 0;
        private boolean done;
        private double[] fleePos;

        public boolean notEngagedYet() {
            return engagementTicks < 0;
        }

        public void startEngagement(int chargeTicks) {
            engagementTicks = chargeTicks;
        }

        /** Returns true exactly once, when the countdown reaches zero. */
        public boolean tickAndCheckEngagement() {
            if (engagementTicks > 0) {
                engagementTicks--;
                return engagementTicks == 0;
            }
            return false;
        }

        public void setFleePos(double[] pos) {
            fleePos = pos;
        }

        public double[] fleePos() {
            return fleePos;
        }

        public void startFleeing() {
            fleeTicks = 1;
        }

        public boolean tickAndCheckFleeing() {
            if (fleeTicks > 0) {
                fleeTicks++;
                if (fleeTicks > MAX_FLEE_TICKS) {
                    done = true;
                    return true;
                }
            }
            return false;
        }

        public boolean done() {
            return done;
        }
    }
}
