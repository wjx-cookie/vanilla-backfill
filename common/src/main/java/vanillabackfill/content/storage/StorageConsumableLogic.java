package vanillabackfill.content.storage;

import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.core.component.DataComponents;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.storage.StorageComponents.ConsumableValue;
import vanillabackfill.mixin.LivingEntityInvoker;

/**
 * Card item_components_1_21_2, behaviour of Consumable.txt checked line by
 * line against 26.4 Consumable.java. Called from guarded injections in
 * ItemConsumableMixin; no 1.21.1 class is overwritten.
 *
 * The 4-tick / 0.21875 constants are NOT reimplemented here: 1.21.1
 * LivingEntity.shouldTriggerItemUseEffects() already is the exact same
 * predicate (itemUsedForTicks > (int)(duration*0.21875F), remaining % 4 == 0),
 * and updateUsingItem() calls triggerItemUseEffects(stack, 5) on that tick.
 * That is the old method doing 26.4's work, so only the component's own
 * onConsume-time emission (16 particles + sound) is added here.
 */
public final class StorageConsumableLogic {
    private StorageConsumableLogic() {}

    public static final int CONSUME_EFFECTS_INTERVAL = 4;
    public static final float CONSUME_EFFECTS_START_FRACTION = 0.21875F;

    /** Guarded read: only stacks carrying our component enter this behaviour. */
    public static ConsumableValue component(ItemStack stack) {
        if (!BackfillGuards.active() || StorageComponents.CONSUMABLE == null || stack.isEmpty()) return null;
        return stack.get(StorageComponents.CONSUMABLE);
    }

    /** 26.4 startConsuming: FAIL / startUsingItem / immediate consume. */
    public static InteractionResultHolder<ItemStack> startConsuming(LivingEntity user, ItemStack stack, InteractionHand hand) {
        ConsumableValue value = component(stack);
        if (value == null || !canConsume(value, user, stack)) {
            return InteractionResultHolder.fail(stack);
        }
        if (value.consumeTicks() > 0) {
            user.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        ItemStack result = onConsume(value, user.level(), user, stack);
        // 1.21.1 InteractionResult is an enum with no heldItemTransformedTo();
        // transform the held stack explicitly (docs/known_diffs.md).
        user.setItemInHand(hand, result);
        return InteractionResultHolder.consume(result);
    }

    /** 26.4 onConsume, in source order. emitParticlesAndSounds(..., 16) sits
     *  immediately before this in 26.4; 1.21.1 LivingEntity.completeUsingItem()
     *  calls triggerItemUseEffects(useItem, 16) before finishUsingItem, so the
     *  guarded LivingEntityUseEffectsMixin emits at exactly that point. */
    public static ItemStack onConsume(ConsumableValue value, Level level, LivingEntity user, ItemStack stack) {
        if (user instanceof ServerPlayer serverPlayer) {
            serverPlayer.awardStat(Stats.ITEM_USED.get(stack.getItem()), 1);
            CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
        }
        // 26.4 stack.getAllOfType(ConsumableListener.class): 1.21.1 has no
        // component-listener hook; registered ids below are the carried form.
        if (!level.isClientSide()) {
            for (ResourceLocation effect : value.onConsumeEffects()) {
                applyConsumeEffect(level, user, stack, effect);
            }
        }
        user.gameEvent(value.animation() == UseAnim.DRINK ? GameEvent.DRINK : GameEvent.EAT);
        stack.consume(1, user);
        return stack;
    }

    /** 26.4 emitParticlesAndSounds: 16 particles + one randomised sound. */
    public static void emitParticlesAndSounds(ConsumableValue value, RandomSource random,
                                             LivingEntity user, ItemStack stack, int particleCount) {
        if (value.hasConsumeParticles()) {
            ((LivingEntityInvoker) user).backfill$spawnItemParticles(stack, particleCount);
        }
        Optional<ResourceLocation> soundId = value.sound();
        if (soundId.isEmpty()) return;
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(soundId.get());
        // No 1.21.1 lookalike substitution: an unregistered 26.4 event id is
        // reported by the audio gate in the build, never replaced here.
        if (sound == null) return;
        float volume;
        float pitch;
        if (value.animation() == UseAnim.DRINK) {
            volume = 0.5F;
            pitch = Mth.randomBetween(random, 0.9F, 1.0F);
        } else {
            volume = random.nextBoolean() ? 0.5F : 1.0F;
            pitch = (float) random.triangle(1.0, 0.2);
        }
        user.playSound(sound, volume, pitch);
    }

    /** 26.4 canConsume: food's canAlwaysEat bypasses the hunger check. */
    public static boolean canConsume(ConsumableValue value, LivingEntity user, ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null && user instanceof Player player ? player.canEat(food.canAlwaysEat()) : true;
    }

    /** 26.4 shouldEmitParticlesAndSounds, kept for the component-side check. */
    public static boolean shouldEmitParticlesAndSounds(ConsumableValue value, int useItemRemainingTicks) {
        int itemUsedForTicks = value.consumeTicks() - useItemRemainingTicks;
        int waitTicksBeforeUseEffects = (int) (value.consumeTicks() * CONSUME_EFFECTS_START_FRACTION);
        return itemUsedForTicks > waitTicksBeforeUseEffects
                && useItemRemainingTicks % CONSUME_EFFECTS_INTERVAL == 0;
    }

    /** PlaySoundConsumeEffect is the only 26.4 consume effect with a 1.21.1
     *  equivalent path; other effect ids are registered and left inert. */
    private static void applyConsumeEffect(Level level, LivingEntity user, ItemStack stack, ResourceLocation id) {
        if (id.equals(SoundEvents.GENERIC_EAT.getLocation())) {
            user.playSound(SoundEvents.GENERIC_EAT, 1.0F, 1.0F);
        }
    }

    public static List<ResourceLocation> effectIds(ConsumableValue value) {
        return value.onConsumeEffects();
    }
}
