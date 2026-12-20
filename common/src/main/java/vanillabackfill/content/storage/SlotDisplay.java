package vanillabackfill.content.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.BinaryOperator;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Card item_components_1_21_2: SlotDisplay.txt. The 26.4 interface and its
 * two demo transformations, checked against 26.4 SlotDisplay.java (446 lines).
 *
 * 1.21.1 has no SLOT_DISPLAY registry, ContextMap or DisplayContentsFactory,
 * so the smallest native-shaped carrier is used: an id-keyed type table, a
 * map-based display context and a ForStacks factory. Reductions are itemised
 * in docs/known_diffs.md. No 1.21.1 class is replaced.
 */
public interface SlotDisplay {

    <T> Stream<T> resolve(Map<ResourceLocation, Object> context, DisplayContentsFactory<T> factory);

    Type<? extends SlotDisplay> type();

    /** 26.4 isEnabled(FeatureFlagSet): default true; flags have no 1.21.1 twin. */
    default boolean isEnabled() {
        return true;
    }

    default List<ItemStack> resolveForStacks(Map<ResourceLocation, Object> context) {
        return this.resolve(context, DisplayContentsFactory.ForStacks.<ItemStack>instance()).toList();
    }

    default ItemStack resolveForFirstStack(Map<ResourceLocation, Object> context) {
        return this.resolve(context, DisplayContentsFactory.ForStacks.<ItemStack>instance()).findFirst().orElse(ItemStack.EMPTY);
    }

    /** 26.4 random demo transformation: 256 generated, 16 shown. */
    static <T> Stream<T> applyDemoTransformation(Map<ResourceLocation, Object> context,
                                                  DisplayContentsFactory<T> factory,
                                                  SlotDisplay firstDisplay, SlotDisplay secondDisplay,
                                                  Random random, BinaryOperator<ItemStack> operation) {
        if (factory instanceof DisplayContentsFactory.ForStacks<T> stacks) {
            List<ItemStack> firstItems = firstDisplay.resolveForStacks(context);
            if (firstItems.isEmpty()) return Stream.empty();
            List<ItemStack> secondItems = secondDisplay.resolveForStacks(context);
            if (secondItems.isEmpty()) return Stream.empty();
            return Stream.<ItemStack>generate(() -> {
                ItemStack first = firstItems.get(random.nextInt(firstItems.size()));
                ItemStack second = secondItems.get(random.nextInt(secondItems.size()));
                return operation.apply(first, second);
            }).limit(256L).filter(s -> !s.isEmpty()).limit(16L).map(stacks::forStack);
        }
        return Stream.empty();
    }

    /** 26.4 deterministic demo transformation: cartesian product by index.
     *  SlotDisplay.txt omits the last three steps (filter / limit 16 / map);
     *  the 26.4 source has them and they are kept here. */
    static <T> Stream<T> applyDemoTransformation(Map<ResourceLocation, Object> context,
                                                  DisplayContentsFactory<T> factory,
                                                  SlotDisplay firstDisplay, SlotDisplay secondDisplay,
                                                  BinaryOperator<ItemStack> operation) {
        if (factory instanceof DisplayContentsFactory.ForStacks<T> stacks) {
            List<ItemStack> firstItems = firstDisplay.resolveForStacks(context);
            if (firstItems.isEmpty()) return Stream.empty();
            List<ItemStack> secondItems = secondDisplay.resolveForStacks(context);
            if (secondItems.isEmpty()) return Stream.empty();
            int cycle = firstItems.size() * secondItems.size();
            return IntStream.range(0, cycle).mapToObj(index -> {
                int firstItemCount = firstItems.size();
                int firstItemIndex = index % firstItemCount;
                int secondItemIndex = index / firstItemCount;
                ItemStack first = firstItems.get(firstItemIndex);
                ItemStack second = secondItems.get(secondItemIndex);
                return operation.apply(first, second);
            }).filter(s -> !s.isEmpty()).limit(16L).map(stacks::forStack);
        }
        return Stream.empty();
    }

    interface DisplayContentsFactory<T> {
        T forStack(ItemStack stack);

        final class ForStacks<T> implements DisplayContentsFactory<T> {
            @SuppressWarnings("rawtypes")
            static final ForStacks INSTANCE = new ForStacks();

            @SuppressWarnings("unchecked")
            public static <T> ForStacks<T> instance() {
                return INSTANCE;
            }

            @SuppressWarnings("unchecked")
            @Override
            public T forStack(ItemStack stack) {
                return (T) stack;
            }
        }
    }

    record Type<T extends SlotDisplay>(ResourceLocation id) {}

    /** 26.4 SlotDisplay.Empty / AnyFuel style minimal carriers. */
    final class Empty implements SlotDisplay {
        public static final Empty INSTANCE = new Empty();
        private Empty() {}
        @Override public <T> Stream<T> resolve(Map<ResourceLocation, Object> context, DisplayContentsFactory<T> factory) {
            return Stream.empty();
        }
        @Override public Type<? extends SlotDisplay> type() { return SlotDisplayTypes.EMPTY; }
        @Override public String toString() { return "<empty>"; }
    }

    /** 26.4 SlotDisplay.Composite: flatMap in declared order. */
    record Composite(List<SlotDisplay> contents) implements SlotDisplay {
        @Override public <T> Stream<T> resolve(Map<ResourceLocation, Object> context, DisplayContentsFactory<T> factory) {
            return this.contents.stream().flatMap(d -> d.resolve(context, factory));
        }
        @Override public boolean isEnabled() {
            return this.contents.stream().allMatch(SlotDisplay::isEnabled);
        }
        @Override public Type<? extends SlotDisplay> type() { return SlotDisplayTypes.COMPOSITE; }
    }

    record ItemStackSlot(ItemStack stack) implements SlotDisplay {
        @Override public <T> Stream<T> resolve(Map<ResourceLocation, Object> context, DisplayContentsFactory<T> factory) {
            return Stream.of(factory.forStack(this.stack));
        }
        @Override public Type<? extends SlotDisplay> type() { return SlotDisplayTypes.ITEM_STACK; }
    }

    static List<ItemStack> copyOf(List<ItemStack> stacks) {
        return new ArrayList<>(stacks);
    }

    static Optional<ItemStack> first(List<ItemStack> stacks) {
        return stacks.isEmpty() ? Optional.empty() : Optional.of(stacks.get(0));
    }
}
