package vanillabackfill.content.palegarden;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Items for cards pale_oak_boats / creaking_spawn_egg / resin_armor_trim
 *  and the BlockItems of every landed block. */
public final class PaleGardenItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private PaleGardenItems() {}

    public static void register() {
        if (registered) return;
        for (String id : PaleGardenIds.itemIds()) {
            Item item;
            switch (id) {
                case "pale_oak_boat" -> item = new PaleGardenBoatItem(false);
                case "pale_oak_chest_boat" -> item = new PaleGardenBoatItem(true);
                case "resin_brick" -> item = new Item(new Item.Properties());
                case "creaking_spawn_egg" -> item = new SpawnEggItem(
                        PaleGardenEntityTypes.CREAKING, 16545810, 6250335, new Item.Properties());
                default -> item = new BlockItem(PaleGardenBlocks.get(id), new Item.Properties());
            }
            ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.PaleGarden.vanilla(id), item));
        }
        registered = true;
    }

    public static Item get(String id) {
        register();
        Item item = ITEMS.get(id);
        if (item == null) throw new IllegalArgumentException("unknown pale garden item: " + id);
        return item;
    }

    /** 26.4 BoatItem holds a "spawns(EntityType)" component tied to
     *  EntityTypes.PALE_OAK_BOAT / PALE_OAK_CHEST_BOAT and Boat.Type.PALE_OAK.
     *  1.21.1 Boat.Type is a closed enum and BoatItem binds it, so the new
     *  ids are carried by a native Boat/ChestBoat subclass whose drop item is
     *  ours and whose variant remains OAK (see docs/known_diffs.md). */
    public static final class PaleOakBoat extends Boat {
        public PaleOakBoat(Level level, double x, double y, double z) { super(level, x, y, z); }
        @Override public Item getDropItem() { return PaleGardenItems.get("pale_oak_boat"); }
        @Override public void setVariant(Boat.Type type) { super.setVariant(Boat.Type.OAK); }
    }

    public static final class PaleOakChestBoat extends ChestBoat {
        public PaleOakChestBoat(Level level, double x, double y, double z) { super(level, x, y, z); }
        @Override public Item getDropItem() { return PaleGardenItems.get("pale_oak_chest_boat"); }
        @Override public void setVariant(Boat.Type type) { super.setVariant(Boat.Type.OAK); }
    }

    /** 1.21.1 BoatItem.use, verbatim except for the boat instance. */
    public static final class PaleGardenBoatItem extends Item {
        private static final Predicate<Entity> ENTITY_PREDICATE =
                EntitySelector.NO_SPECTATORS.and(Entity::isPickable);
        private final boolean hasChest;

        public PaleGardenBoatItem(boolean hasChest) {
            super(new Item.Properties().stacksTo(1));
            this.hasChest = hasChest;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
            if (hit.getType() == HitResult.Type.MISS) return InteractionResultHolder.pass(stack);
            Vec3 view = player.getViewVector(1.0F);
            List<Entity> entities = level.getEntities(player,
                    player.getBoundingBox().expandTowards(view.scale(5.0)).inflate(1.0), ENTITY_PREDICATE);
            if (!entities.isEmpty()) {
                Vec3 eye = player.getEyePosition();
                for (Entity entity : entities) {
                    AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
                    if (box.contains(eye)) return InteractionResultHolder.pass(stack);
                }
            }
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(stack);
            Vec3 at = hit.getLocation();
            Boat boat = this.hasChest
                    ? new PaleOakChestBoat(level, at.x, at.y, at.z)
                    : new PaleOakBoat(level, at.x, at.y, at.z);
            boat.setVariant(Boat.Type.OAK);
            boat.setYRot(player.getYRot());
            if (!level.noCollision(boat, boat.getBoundingBox())) return InteractionResultHolder.fail(stack);
            if (!level.isClientSide) {
                level.addFreshEntity(boat);
                level.gameEvent(player, GameEvent.ENTITY_PLACE, hit.getLocation());
                stack.consume(1, player);
            }
            player.awardStat(Stats.ITEM_USED.get(this));
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
    }
}
