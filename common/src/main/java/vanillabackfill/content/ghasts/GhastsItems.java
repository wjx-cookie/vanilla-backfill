package vanillabackfill.content.ghasts;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;
import vanillabackfill.BackfillGuards;

/**
 * Cards music_disc_tears / ghast_harness.
 *
 * music_disc_tears: 26.4 Items.java:2606-2608 registers a stack-to-1
 * UNCOMMON item with jukeboxPlayable(JukeboxSongs.TEARS). 1.21.1 HAS the
 * JukeboxSong datapack registry and Item.Properties.jukeboxPlayable
 * (Item.java:378), so this is exact: the injected
 * data/minecraft/jukebox_song/tears.json supplies the holder with the
 * 26.4 values (comparator 10, 175.0 s, sound minecraft:music_disc.tears).
 * The pseudo-code's 落地注意 claiming 1.21.1 has no such registry is
 * wrong; verified against 1.21.1 sources and recorded in known_diffs.md.
 *
 * ghast_harness: 26.4 Items.java:1511-1520 registers a ColorCollection of
 * 16 dyed harnesses with EQUIPPABLE + DispenseBehaviorIds.EQUIPMENT.
 * 1.21.1 has no EQUIPPABLE component and no DispenseBehaviorIds, so the
 * equip path is carried by a mod-owned Item subclass plus a mod-owned
 * dispenser behavior (EquipDispenseBehavior.txt, 8 steps), both guarded.
 * The equipment/ asset channel (rendered harness layers) is NOT read by
 * 1.21.1 and is documented as a gap.
 */
public final class GhastsItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private GhastsItems() {}

    /** 26.4 JukeboxSongs.TEARS / data/minecraft/jukebox_song/tears.json. */
    public static final ResourceKey<JukeboxSong> TEARS =
            ResourceKey.create(Registries.JUKEBOX_SONG,
                    vanillabackfill.content.Ghasts.vanilla("tears"));

    public static synchronized void register() {
        if (registered) return;
        ITEMS.put("music_disc_tears", net.minecraft.core.Registry.register(
                BuiltInRegistries.ITEM,
                vanillabackfill.content.Ghasts.vanilla("music_disc_tears"),
                new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)
                        .jukeboxPlayable(TEARS))));
        for (DyeColor color : DyeColor.values()) {
            String id = color.getName() + "_harness";
            ITEMS.put(id, net.minecraft.core.Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Ghasts.vanilla(id),
                    new HarnessItem(color)));
        }
        registerDispenseBehaviors();
        registered = true;
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }

    /** Item ids whose card has landed; the injector reads itemIds() directly. */
    public static Map<String, Item> landed() {
        register();
        return ITEMS;
    }

    /** 26.4 EquipDispenseBehavior.txt, carried as a mod-owned behavior on
     *  1.21.1's DispenserBlock.registerBehavior (DispenserBlock.java:58). */
    private static void registerDispenseBehaviors() {
        for (Item item : ITEMS.values()) {
            if (item instanceof HarnessItem) {
                DispenserBlock.registerBehavior(item, new EquipDispenseBehavior());
            }
        }
    }

    /** Equips the harness onto a HappyGhast's BODY slot on player right-click.
     *  1.21.1 has EquipmentSlot.BODY (EquipmentSlot.java:13) and
     *  Item.interactLivingEntity (Item.java:211); 26.4 does this through the
     *  EQUIPPABLE component instead. Guard miss leaves vanilla untouched. */
    public static final class HarnessItem extends Item {
        private final DyeColor color;

        HarnessItem(DyeColor color) {
            super(new Item.Properties().stacksTo(1));
            this.color = color;
        }

        public DyeColor color() { return this.color; }

        @Override
        public InteractionResult interactLivingEntity(ItemStack stack, Player player,
                                                      LivingEntity target, InteractionHand hand) {
            if (!BackfillGuards.active() || !(target instanceof HappyGhast ghast)
                    || ghast.isBaby() || !ghast.canUseSlot(EquipmentSlot.BODY)
                    || !ghast.getItemBySlot(EquipmentSlot.BODY).isEmpty()) {
                return super.interactLivingEntity(stack, player, target, hand);
            }
            ItemStack single = stack.consumeAndReturn(1, player);
            ghast.setItemSlot(EquipmentSlot.BODY, single);
            ghast.playSound(GhastsSounds.get("entity.happy_ghast.equip"), 1.0F, 1.0F);
            return InteractionResult.sidedSuccess(target.level().isClientSide());
        }
    }

    /** EquipDispenseBehavior.txt on 1.21.1's OptionalDispenseItemBehavior:
     *  target pos = dispenser pos + facing, AABB at that pos, first LivingEntity
     *  that accepts BODY, split(1), setItemSlot, mark drop chance/persistence. */
    public static final class EquipDispenseBehavior extends OptionalDispenseItemBehavior {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            if (!BackfillGuards.active()) {
                this.setSuccess(false);
                return stack;
            }
            BlockPos pos = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
            AABB box = new AABB(pos);
            Mob target = null;
            for (Mob mob : source.level().getEntitiesOfClass(Mob.class, box)) {
                if (mob instanceof HappyGhast && mob.canUseSlot(EquipmentSlot.BODY)
                        && mob.getItemBySlot(EquipmentSlot.BODY).isEmpty()) {
                    target = mob;
                    break;
                }
            }
            if (target == null) {
                this.setSuccess(false);
                return stack;
            }
            ItemStack single = stack.split(1);
            target.setItemSlot(EquipmentSlot.BODY, single);
            // 26.4 step [8]: if the target is a Monster, force the slot drop
            // chance and persistence. A HappyGhast is an Animal, so 1.21.1
            // keeps its normal drop/persistence behaviour; no fake flags.
            this.setSuccess(true);
            return stack;
        }
    }
}
