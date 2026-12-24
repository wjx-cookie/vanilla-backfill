package vanillabackfill.content.mounts;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.level.Level;

/** Card nautilus: 26.4 Nautilus.java (decompiled) pins
 *      NAUTILUS_TOTAL_AIR_SUPPLY = 300; getMaxAirSupply() -> 300;
 *      handleAirSupply: alive && !inWater -> air-1, <= -20 -> 0 + dryOut 2.0;
 *      else -> setAirSupply(300). baseTick calls it with the pre-tick value.
 *  1.21.1 HAS WaterAnimal.handleAirSupply(int), Entity.getAirSupply() /
 *  setAirSupply(int) / getMaxAirSupply() / damageSources().dryOut() and
 *  Entity.hurt(DamageSource, float): the exact native carrier, not "no
 *  carrier". The 26.4 BABY_DIMENSIONS scale(0.5F) and Brain provider have
 *  no 1.21.1 equivalent (explicit gap in known_diffs.md). */
public class Nautilus extends WaterAnimal {
    public static final int TOTAL_AIR_SUPPLY = 300;
    public static final float BABY_SCALE = 0.5F;

    public Nautilus(EntityType<? extends Nautilus> type, Level level) {
        super(type, level);
    }

    @Override
    public int getMaxAirSupply() {
        return TOTAL_AIR_SUPPLY;
    }

    @Override
    protected void handleAirSupply(int preTickAirSupply) {
        if (this.isAlive() && !this.isInWater()) {
            this.setAirSupply(preTickAirSupply - 1);
            if (this.getAirSupply() <= -20) {
                this.setAirSupply(0);
                this.hurt(this.damageSources().dryOut(), 2.0F);
            }
        } else {
            this.setAirSupply(TOTAL_AIR_SUPPLY);
        }
    }
}
