package vanillabackfill.content.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/**
 * Card item_components_1_21_2: the four component types 26.4 added and 1.21.1
 * lacks (Consumable.txt, UseCooldown.txt, UseRemainder.txt,
 * TooltipDisplay.txt). Registered as ordinary minecraft: entries in the
 * existing built-in registry; no 1.21.1 class is replaced.
 *
 * Values mirror the 26.4 records field-for-field. Two documented reductions
 * (docs/known_diffs.md): ItemUseAnimation -> UseAnim is an enum rename, and
 * ItemStackTemplate/ConsumeEffect have no 1.21.1 counterpart, so the sound is
 * a ResourceLocation and consume effects are registered ids.
 */
public final class StorageComponents {
    private StorageComponents() {}

    /** 26.4 ItemUseAnimation.CODEC has no 1.21.1 twin. */
    private static final Codec<UseAnim> USE_ANIM = Codec.STRING.xmap(
            s -> UseAnim.valueOf(s.toUpperCase(Locale.ROOT)),
            a -> a.name().toLowerCase(Locale.ROOT));

    private static final Codec<Set<DataComponentType<?>>> HIDDEN_COMPONENTS =
            DataComponentType.CODEC.listOf().xmap(LinkedHashSet::new, ArrayList::new);

    public static DataComponentType<ConsumableValue> CONSUMABLE;
    public static DataComponentType<UseCooldownValue> USE_COOLDOWN;
    public static DataComponentType<UseRemainderValue> USE_REMAINDER;
    public static DataComponentType<TooltipDisplayValue> TOOLTIP_DISPLAY;

    private static boolean registered;

    public static synchronized void register() {
        if (registered) return;
        CONSUMABLE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.StorageBasics.vanilla("consumable"),
                DataComponentType.<ConsumableValue>builder().persistent(ConsumableValue.CODEC).build());
        USE_COOLDOWN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.StorageBasics.vanilla("use_cooldown"),
                DataComponentType.<UseCooldownValue>builder().persistent(UseCooldownValue.CODEC).build());
        USE_REMAINDER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.StorageBasics.vanilla("use_remainder"),
                DataComponentType.<UseRemainderValue>builder().persistent(UseRemainderValue.CODEC).build());
        TOOLTIP_DISPLAY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.StorageBasics.vanilla("tooltip_display"),
                DataComponentType.<TooltipDisplayValue>builder().persistent(TooltipDisplayValue.CODEC).build());
        registered = true;
    }

    /** 26.4 Consumable record: 1.6F / EAT / optional sound / particles / effects. */
    public record ConsumableValue(float consumeSeconds, UseAnim animation,
                                  Optional<ResourceLocation> sound,
                                  boolean hasConsumeParticles,
                                  List<ResourceLocation> onConsumeEffects) {
        public static final float DEFAULT_CONSUME_SECONDS = 1.6F;
        public static final Codec<ConsumableValue> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("consume_seconds", 1.6F).forGetter(ConsumableValue::consumeSeconds),
                USE_ANIM.optionalFieldOf("animation", UseAnim.EAT).forGetter(ConsumableValue::animation),
                ResourceLocation.CODEC.optionalFieldOf("sound").forGetter(ConsumableValue::sound),
                Codec.BOOL.optionalFieldOf("has_consume_particles", true).forGetter(ConsumableValue::hasConsumeParticles),
                ResourceLocation.CODEC.listOf().optionalFieldOf("on_consume_effects", List.of()).forGetter(ConsumableValue::onConsumeEffects)
        ).apply(i, ConsumableValue::new));

        public int consumeTicks() {
            return (int) (this.consumeSeconds * 20.0F);
        }
    }

    /** 26.4 UseCooldown: seconds must be positive, cooldown group optional. */
    public record UseCooldownValue(float seconds, Optional<ResourceLocation> cooldownGroup) {
        public static final Codec<UseCooldownValue> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(UseCooldownValue::seconds),
                ResourceLocation.CODEC.optionalFieldOf("cooldown_group").forGetter(UseCooldownValue::cooldownGroup)
        ).apply(i, UseCooldownValue::new));

        public UseCooldownValue(float seconds) {
            this(seconds, Optional.empty());
        }

        public int ticks() {
            return (int) (this.seconds * 20.0F);
        }
    }

    /** 26.4 UseRemainder carries an ItemStackTemplate; 1.21.1 has no template. */
    public record UseRemainderValue(ItemStack convertInto) {
        public static final Codec<UseRemainderValue> CODEC =
                ItemStack.SIMPLE_ITEM_CODEC.xmap(UseRemainderValue::new, UseRemainderValue::convertInto);
    }

    /** 26.4 TooltipDisplay: split_lines / hide_tooltip / hidden_components. */
    public record TooltipDisplayValue(boolean splitLines, boolean hideTooltip,
                                      Set<DataComponentType<?>> hiddenComponents) {
        public static final TooltipDisplayValue DEFAULT =
                new TooltipDisplayValue(true, false, new LinkedHashSet<>());
        public static final Codec<TooltipDisplayValue> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("split_lines", true).forGetter(TooltipDisplayValue::splitLines),
                Codec.BOOL.optionalFieldOf("hide_tooltip", false).forGetter(TooltipDisplayValue::hideTooltip),
                HIDDEN_COMPONENTS.optionalFieldOf("hidden_components", new LinkedHashSet<>()).forGetter(TooltipDisplayValue::hiddenComponents)
        ).apply(i, TooltipDisplayValue::new));

        /** 26.4 withHidden: no copy when the state already matches. */
        public TooltipDisplayValue withHidden(DataComponentType<?> type, boolean hidden) {
            if (this.hiddenComponents.contains(type) == hidden) return this;
            Set<DataComponentType<?>> copy = new LinkedHashSet<>(this.hiddenComponents);
            if (hidden) copy.add(type); else copy.remove(type);
            return new TooltipDisplayValue(this.splitLines, this.hideTooltip, copy);
        }

        public boolean shows(DataComponentType<?> type) {
            return !this.hideTooltip && !this.hiddenComponents.contains(type);
        }
    }
}
