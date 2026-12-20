package vanillabackfill.content.ghasts;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Cards ghastling / happy_ghast, foundation for the dried_ghast spawn chain.
 *
 * Verified against 26.4 HappyGhast.java (662 lines): extends Animal,
 * BABY_SCALE 0.2375F, BABY_DIMENSIONS = HAPPY_GHAST.getDimensions()
 *   .scale(0.2375F).withEyeHeight(0.46875F),
 * createAttributes, getAmbientSoundInterval (vehicle -> *6),
 * getAmbientSound/getHurtSound/getDeathSound (baby vs adult),
 * getSoundVolume (1.0F / 4.0F), getMaxSpawnClusterSize 1,
 * getDefaultDimensions (baby -> BABY_DIMENSIONS),
 * canFallInLove false, isFood(ItemTags.HAPPY_GHAST_FOOD).
 *
 * 1.21.1 lacks Attributes.TEMPT_RANGE and Attributes.CAMERA_DISTANCE;
 * those two additions are omitted and documented in known_diffs.md.
 * The 26.4 Brain/AI, harness, riding and equipment state machine are the
 * later cards in this group, not invented here.
 */
public class HappyGhast extends Animal {
    public static final float BABY_SCALE = 0.2375F;
    private static final EntityDimensions BABY_DIMENSIONS =
            GhastsEntityTypes.HAPPY_GHAST.getDimensions().scale(BABY_SCALE).withEyeHeight(0.46875F);

    /** 26.4 ItemTags.HAPPY_GHAST_FOOD; injected by the asset layer. */
    public static final TagKey<Item> HAPPY_GHAST_FOOD = TagKey.create(Registries.ITEM,
            vanillabackfill.content.Ghasts.vanilla("happy_ghast_food"));

    public HappyGhast(EntityType<? extends HappyGhast> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.FLYING_SPEED, 0.05)
                .add(Attributes.MOVEMENT_SPEED, 0.05)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    public int getAmbientSoundInterval() {
        int interval = super.getAmbientSoundInterval();
        return this.isVehicle() ? interval * 6 : interval;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.ambient" : "entity.happy_ghast.ambient");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.hurt" : "entity.happy_ghast.hurt");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GhastsSounds.get(this.isBaby() ? "entity.ghastling.death" : "entity.happy_ghast.death");
    }

    @Override
    protected float getSoundVolume() {
        return this.isBaby() ? 1.0F : 4.0F;
    }

    /** 26.4 returns SoundSource.NEUTRAL for happy ghasts. */
    public SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return this.isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(HAPPY_GHAST_FOOD);
    }

    @Override
    public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return GhastsEntityTypes.HAPPY_GHAST.create(level);
    }
}
