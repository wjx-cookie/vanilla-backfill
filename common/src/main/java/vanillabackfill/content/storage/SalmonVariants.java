package vanillabackfill.content.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.storage.SalmonSize.Variant;

/** Card salmon_size_variants, behaviour checked against 26.4 Salmon.java (187 lines). */
public final class SalmonVariants {
    private SalmonVariants() {}

    public static final String TAG_TYPE = "type";
    /** 26.4 DATA_TYPE = SynchedEntityData.defineId(Salmon.class, INT). */
    public static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(Salmon.class, EntityDataSerializers.INT);

    public static boolean isSalmon(Object entity) {
        return BackfillGuards.active() && entity instanceof Salmon;
    }

    /** 26.4 defineSynchedData: define(DATA_TYPE, DEFAULT.id()). */
    public static void define(SynchedEntityData.Builder builder) {
        builder.define(DATA_TYPE, Variant.DEFAULT.id());
    }

    public static void setVariant(Salmon salmon, Variant variant) {
        salmon.getEntityData().set(DATA_TYPE, variant.id());
    }

    public static Variant getVariant(Salmon salmon) {
        return Variant.byId(salmon.getEntityData().get(DATA_TYPE));
    }

    /** 26.4 getSalmonScale(): boundingBoxScale of the current variant. */
    public static float scale(Salmon salmon) {
        return getVariant(salmon).boundingBoxScale();
    }

    /**
     * 26.4 finalizeSpawn: WeightedList SMALL 30, MEDIUM 50, LARGE 15 then
     * getRandom(this.random). 1.21.1 has no WeightedList, so the same 30/50/15
     * weight partition is implemented with one nextInt(95) draw; documented as
     * an explicit approximation in docs/known_diffs.md.
     */
    public static void pickSpawnVariant(Salmon salmon, RandomSource random) {
        int roll = random.nextInt(30 + 50 + 15);
        Variant variant = roll < 30 ? Variant.SMALL : (roll < 80 ? Variant.MEDIUM : Variant.LARGE);
        setVariant(salmon, variant);
    }

    /** 26.4 addAdditionalSaveData stores "type" with Variant.CODEC. */
    public static void save(Salmon salmon, CompoundTag tag) {
        tag.putString(TAG_TYPE, getVariant(salmon).getSerializedName());
    }

    /** 26.4 readAdditionalSaveData: read("type", CODEC).orElse(DEFAULT). */
    public static void load(Salmon salmon, CompoundTag tag) {
        setVariant(salmon, Variant.byName(tag.getString(TAG_TYPE)));
    }

    /** 26.4 saveToBucketTag: Bucketable.saveDefaultDataToBucketTag then
     *  bucket.copyFrom(SALMON_SIZE, this). 1.21.1 has no entity component
     *  getter, so the variant is written both as the new component AND in the
     *  native BUCKET_ENTITY_DATA channel that loadFromBucketTag reads. */
    public static void saveToBucket(Salmon salmon, ItemStack bucket) {
        Variant variant = getVariant(salmon);
        if (SalmonSize.SALMON_SIZE != null) bucket.set(SalmonSize.SALMON_SIZE, variant);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, bucket,
                tag -> tag.putString(TAG_TYPE, variant.getSerializedName()));
    }

    /** Native counterpart of the bucket channel above. */
    public static void loadFromBucket(Salmon salmon, CompoundTag tag) {
        if (tag.contains(TAG_TYPE)) setVariant(salmon, Variant.byName(tag.getString(TAG_TYPE)));
    }
}
