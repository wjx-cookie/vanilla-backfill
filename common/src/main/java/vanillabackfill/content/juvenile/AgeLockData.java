package vanillabackfill.content.juvenile;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Source-checked data side of the 26.4 golden-dandelion age lock.
 *
 *  26.4 AgeableMob.class (pinned client.jar bytecode):
 *    defineSynchedData: AGE_LOCKED (BOOLEAN) = false
 *    canAgeUp()        = isBaby() && !isAgeLocked()
 *    canUseGoldenDandelion(stack, isBaby, particleTimer, mob)
 *                      = stack.getItem() == Items.GOLDEN_DANDELION
 *                        && isBaby && particleTimer == 0
 *                        && !mob.is(EntityTypeTags.CANNOT_BE_AGE_LOCKED)
 *    setAgeLockedData(): setAgeLocked(!isAgeLocked());
 *                        setAge(getBabyStartAge()); ageLockParticleTimer = 40
 *    addAdditionalSaveData / readAdditionalSaveData: "AgeLocked" boolean
 *    makeAgeLockedParticle: PAUSE_MOB_GROWTH / RESET_MOB_GROWTH every 40
 *                        ticks on a ServerLevel, sprite-defined particles.
 *
 *  1.21.1 has no AGE_LOCKED accessor, no ageLockParticleTimer field and no
 *  CANNOT_BE_AGE_LOCKED tag; the mixin supplies all three via native hooks. */
public final class AgeLockData {
    private AgeLockData() {}

    /** 26.4 AgeableMob.AGE_LOCKED, EntityDataSerializers.BOOLEAN. */
    public static final EntityDataAccessor<Boolean> AGE_LOCKED =
            SynchedEntityData.defineId(AgeableMob.class, EntityDataSerializers.BOOLEAN);

    /** 26.4 data/minecraft/tags/entity_type/cannot_be_age_locked.json
     *  (zombie_horse, skeleton_horse, villager); all three ids exist in
     *  1.21.1, so the tag is injected verbatim. */
    public static final TagKey<EntityType<?>> CANNOT_BE_AGE_LOCKED =
            TagKey.create(Registries.ENTITY_TYPE,
                    ResourceLocation.withDefaultNamespace("cannot_be_age_locked"));

    /** 26.4 AgeableMob.getBabyStartAge() default; Tadpole overrides it in
     *  26.4 (Tadpole.class), recorded as an explicit boundary. */
    public static final int BABY_START_AGE = -24000;

    /** 26.4 AgeableMob.canUseGoldenDandelion, exact four-part condition. */
    public static boolean canUse(ItemStack stack, boolean isBaby, int particleTimer, Mob mob) {
        return stack.getItem() == JuvenileBlocks.getGoldenDandelion()
                && isBaby && particleTimer == 0
                && !mob.getType().is(CANNOT_BE_AGE_LOCKED);
    }

    /** 26.4 AgeableMob.setAgeLockedData, carried on 1.21.1 natives.
     *  Returns the 26.4 ageLockParticleTimer value (40). */
    public static int setAgeLockedData(AgeableMob mob, SynchedEntityData data) {
        boolean locked = !data.get(AGE_LOCKED);
        data.set(AGE_LOCKED, locked);
        mob.setAge(BABY_START_AGE);
        return 40;
    }

    /** 26.4 AgeableMob.makeAgeLockedParticle, observable particle channel:
     *  every 40 ticks while the timer runs, one PAUSE/RESET particle above
     *  the mob; the timer then decrements. The sprite is minecraft:glint
     *  (assets/minecraft/particles/*.json is injected verbatim). */
    public static int makeParticle(Level level, Mob mob, int timer, boolean locked) {
        // 1.21.1 has no Level.sendParticles and no Entity.getRandomY(double):
        // the native carriers are ServerLevel.sendParticles and getRandomY().
        // 26.4's getRandomY(0.2) is a small vertical offset on the random
        // point; 1.21.1's no-arg version is the nearest native equivalent,
        // recorded as a particle-position approximation in known_diffs.md.
        if (timer % 40 == 0 && level instanceof net.minecraft.server.level.ServerLevel server) {
            double d = locked ? 0.2 : 0.0;
            net.minecraft.world.phys.Vec3 vec = new net.minecraft.world.phys.Vec3(
                    mob.getRandomX(1.0), mob.getRandomY() + mob.getBbHeight() + d,
                    mob.getRandomZ(1.0));
            server.sendParticles(locked
                            ? JuvenileRegistries.particle("pause_mob_growth")
                            : JuvenileRegistries.particle("reset_mob_growth"),
                    vec.x, vec.y, vec.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        return Math.max(0, timer - 1);
    }
}
