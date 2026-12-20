package vanillabackfill.content.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import vanillabackfill.content.storage.StorageComponents.UseCooldownValue;
import vanillabackfill.content.storage.StorageComponents.UseRemainderValue;

/** Cards item_components_1_21_2 (UseCooldown.txt / UseRemainder.txt) and bundle. */
public final class StorageUseLogic {
    private StorageUseLogic() {}

    private static final Map<ResourceLocation, Item> COOLDOWN_GROUP_KEYS = new HashMap<>();

    /**
     * 26.4 UseCooldown.apply: ticks() then player.getCooldowns().addCooldown.
     * 1.21.1 ItemCooldowns is keyed by Item and has no group parameter, so a
     * group is represented by one stable representative Item per group (the
     * first member seen). All members of a group therefore share the cooldown,
     * which is 26.4's semantics; documented in docs/known_diffs.md.
     */
    public static void applyCooldown(UseCooldownValue value, ItemStack stack, LivingEntity user) {
        if (!(user instanceof Player player)) return;
        Item key = value.cooldownGroup()
                .map(group -> COOLDOWN_GROUP_KEYS.computeIfAbsent(group, g -> stack.getItem()))
                .orElse(stack.getItem());
        player.getCooldowns().addCooldown(key, value.ticks());
    }

    public static boolean isOnCooldown(UseCooldownValue value, ItemStack stack, Player player) {
        Item key = value.cooldownGroup().map(COOLDOWN_GROUP_KEYS::get).orElse(stack.getItem());
        if (key == null) key = stack.getItem();
        return player.getCooldowns().isOnCooldown(key);
    }

    /** 26.4 UseRemainder.convertIntoRemainder, six steps in source order. */
    public static ItemStack convertIntoRemainder(UseRemainderValue value, ItemStack usedStack,
                                                 int stackCountBeforeUsing, boolean hasInfiniteMaterials,
                                                 Consumer<ItemStack> onExtraCreatedRemainder) {
        if (hasInfiniteMaterials) return usedStack;
        if (usedStack.getCount() >= stackCountBeforeUsing) return usedStack;
        ItemStack remainderStack = value.convertInto().copy();
        if (usedStack.isEmpty()) return remainderStack;
        onExtraCreatedRemainder.accept(remainderStack);
        return usedStack;
    }

    /** 26.4 ItemStack.applyAfterUseComponentSideEffects, three steps in order:
     *  remainder conversion, then cooldown, then return the (possibly new) stack. */
    public static ItemStack applyAfterUseComponentSideEffects(ItemStack result, ItemStack stackBeforeUsing,
                                                              net.minecraft.world.entity.LivingEntity user) {
        UseRemainderValue remainder = StorageComponents.USE_REMAINDER == null ? null : stackBeforeUsing.get(StorageComponents.USE_REMAINDER);
        UseCooldownValue cooldown = StorageComponents.USE_COOLDOWN == null ? null : stackBeforeUsing.get(StorageComponents.USE_COOLDOWN);
        int countBefore = stackBeforeUsing.getCount();
        if (remainder != null) {
            result = convertIntoRemainder(remainder, result, countBefore, user.hasInfiniteMaterials(),
                    extra -> handleExtraItemsCreatedOnUse(user, extra));
        }
        if (cooldown != null) {
            applyCooldown(cooldown, stackBeforeUsing, user);
        }
        return result;
    }

    /** 26.4 ServerPlayer.handleExtraItemsCreatedOnUse: inventory first, then drop. */
    private static void handleExtraItemsCreatedOnUse(LivingEntity user, ItemStack extra) {
        if (extra.isEmpty() || !(user instanceof Player player)) return;
        if (!player.getInventory().add(extra)) {
            player.drop(extra, false);
        }
    }

    /** Guard helper used by the mixin: is this item one of ours? */
    public static boolean hasRemainder(ItemStack stack) {
        return StorageComponents.USE_REMAINDER != null && stack.has(StorageComponents.USE_REMAINDER);
    }

    public static Optional<Item> lookupItem(ResourceLocation id) {
        return Optional.ofNullable(BuiltInRegistries.ITEM.get(id));
    }

    public static Item fallbackItem() {
        return Items.AIR;
    }
}
