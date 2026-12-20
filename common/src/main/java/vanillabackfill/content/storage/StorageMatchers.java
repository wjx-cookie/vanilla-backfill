package vanillabackfill.content.storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponentHolder;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;

/**
 * Cards item_components_1_21_2 (DataComponentMatchers.txt) and bundle
 * (BundlePredicate.txt / ContainerComponent.txt), checked against the 26.4
 * sources. 1.21.1 has DataComponentPredicate (exact expected components) but
 * no DataComponentExactPredicate, DataComponentGetter, DataComponentPredicate
 * partial types, ItemInstance, CollectionPredicate, ItemStackTemplate or
 * SlotCollection. Those are carried here as ordinary mod-side registration
 * entries keyed by minecraft: ids; docs/known_diffs.md lists each reduction.
 */
public final class StorageMatchers {
    private StorageMatchers() {}

    /** 26.4 DataComponentPredicate.Type<?> key, in 1.21.1 form. */
    public interface PartialPredicate extends Predicate<DataComponentHolder> {
        ResourceLocation id();
    }

    /** 26.4 DataComponentMatchers: exact first, then every partial (AND). */
    public record DataComponentMatchers(DataComponentPredicate exact,
                                        Map<ResourceLocation, PartialPredicate> partial)
            implements Predicate<DataComponentHolder> {
        public static final DataComponentMatchers ANY =
                new DataComponentMatchers(DataComponentPredicate.EMPTY, Map.of());

        @Override
        public boolean test(DataComponentHolder values) {
            if (!this.exact.test(values)) return false;
            for (PartialPredicate predicate : this.partial.values()) {
                if (!predicate.test(values)) return false;
            }
            return true;
        }

        public boolean isEmpty() {
            return this.exact.alwaysMatches() && this.partial.isEmpty();
        }

        public static Builder components() {
            return new Builder();
        }

        /** 26.4 Builder: buildOrThrow on duplicate keys, never deduplicate. */
        public static final class Builder {
            private DataComponentPredicate exact = DataComponentPredicate.EMPTY;
            private final Map<ResourceLocation, PartialPredicate> partial = new LinkedHashMap<>();

            private Builder() {}

            public Builder any(ResourceLocation componentId) {
                return partial(componentId, new PartialPredicate() {
                    @Override public ResourceLocation id() { return componentId; }
                    @Override public boolean test(DataComponentHolder holder) {
                        return holder.has(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE.get(componentId));
                    }
                });
            }

            public Builder partial(ResourceLocation id, PartialPredicate predicate) {
                if (this.partial.putIfAbsent(id, predicate) != null) {
                    throw new IllegalArgumentException("duplicate partial predicate: " + id);
                }
                return this;
            }

            public Builder exact(DataComponentPredicate predicate) {
                this.exact = predicate;
                return this;
            }

            public DataComponentMatchers build() {
                return new DataComponentMatchers(this.exact, Map.copyOf(this.partial));
            }
        }
    }

    /** 26.4 BundlePredicate: componentType=BUNDLE_CONTENTS, matches(items). */
    public record BundlePredicate(Optional<Predicate<Iterable<ItemStack>>> items) implements PartialPredicate {
        public static final ResourceLocation ID =
                vanillabackfill.content.StorageBasics.vanilla("bundle_contents");

        @Override public ResourceLocation id() { return ID; }

        @Override
        public boolean test(DataComponentHolder holder) {
            BundleContents contents = holder.get(DataComponents.BUNDLE_CONTENTS);
            if (contents == null) return false;
            return this.items.isEmpty() || this.items.get().test(contents.items());
        }

        public boolean matches(BundleContents value) {
            return this.items.isEmpty() || this.items.get().test(value.items());
        }
    }

    /** 26.4 ContainerComponent<T> and its Mutable extends SlotCollection. */
    public interface ContainerComponent<T extends ContainerComponent<T>> {
        Stream<ItemStack> itemCopies();
        int size();
        T copyWithContents(Stream<ItemStack> newContents);
        Mutable<T> asMutable();

        interface Mutable<T extends ContainerComponent<T>> extends SlotCollectionLike {
            T toImmutable();
        }
    }

    /** 1.21.1 has no world.item.slot.SlotCollection; smallest native shape. */
    public interface SlotCollectionLike {
        int slotCount();
        ItemStack getStack(int slot);
    }

    /** Adapter for 1.21.1 BundleContents, which cannot implement our interface. */
    public record BundleContentsAdapter(BundleContents contents) implements ContainerComponent<BundleContentsAdapter> {
        @Override public Stream<ItemStack> itemCopies() { return this.contents.itemCopyStream(); }
        @Override public int size() { return (int) this.contents.itemCopyStream().count(); }
        @Override public BundleContentsAdapter copyWithContents(Stream<ItemStack> newContents) {
            return new BundleContentsAdapter(new BundleContents(newContents.toList()));
        }
        @Override public Mutable<BundleContentsAdapter> asMutable() { return new BundleMutable(this); }

        public static final class BundleMutable implements Mutable<BundleContentsAdapter> {
            private final List<ItemStack> items = new ArrayList<>();
            BundleMutable(BundleContentsAdapter source) {
                source.itemCopies().forEach(this.items::add);
            }
            @Override public int slotCount() { return this.items.size(); }
            @Override public ItemStack getStack(int slot) { return this.items.get(slot); }
            @Override public BundleContentsAdapter toImmutable() {
                return new BundleContentsAdapter(new BundleContents(List.copyOf(this.items)));
            }
        }
    }
}
