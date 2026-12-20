package vanillabackfill.content.storage;

import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.StringRepresentable;

/**
 * Card salmon_size_variants. 26.4 registers DataComponents.SALMON_SIZE with
 * value Salmon.Variant (net.minecraft.world.entity.animal.fish.Salmon, a
 * package move from 1.21.1's net.minecraft.world.entity.animal.Salmon).
 * 1.21.1 has neither the component nor the enum, so both are ordinary
 * minecraft: mod-side entries; the vanilla Salmon class is left untouched
 * apart from guarded injections.
 */
public final class SalmonSize {
    private SalmonSize() {}

    public static DataComponentType<Variant> SALMON_SIZE;
    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        SALMON_SIZE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.StorageBasics.vanilla("salmon_size"),
                DataComponentType.<Variant>builder().persistent(Variant.CODEC).build());
        registered = true;
    }

    /** 26.4 Salmon.Variant: SMALL(0,0.5F) / MEDIUM(1,1.0F) / LARGE(2,1.5F). */
    public enum Variant implements StringRepresentable {
        SMALL("small", 0, 0.5F),
        MEDIUM("medium", 1, 1.0F),
        LARGE("large", 2, 1.5F);

        public static final Variant DEFAULT = MEDIUM;
        public static final Codec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);
        private final String name;
        private final int id;
        private final float boundingBoxScale;

        Variant(String name, int id, float boundingBoxScale) {
            this.name = name;
            this.id = id;
            this.boundingBoxScale = boundingBoxScale;
        }

        @Override public String getSerializedName() { return this.name; }
        public int id() { return this.id; }
        public float boundingBoxScale() { return this.boundingBoxScale; }

        /** 26.4 Variant.byId uses the stream codec's CLAMP-by-id mapping. */
        public static Variant byId(int id) {
            return switch (id) {
                case 0 -> SMALL;
                case 2 -> LARGE;
                default -> MEDIUM;
            };
        }

        public static Variant byName(String name) {
            for (Variant v : values()) if (v.name.equals(name)) return v;
            return DEFAULT;
        }
    }
}
