package vanillabackfill;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * ShelfBlock.txt + ShelfBlockEntity.txt + SideChainPartBlock.txt, written as
 * 1.21.1-native logic inside the mod. No vanilla class is extended or
 * replaced: the guarded hook owns the shelf block entity and delegates here.
 *
 * The view interfaces keep the logic independent of the container API naming
 * while still operating on real 1.21.1 ItemStack objects.
 */
public final class ShelfLogic {

    public static final int ROWS = 1;
    public static final int COLUMNS = 3;
    public static final int MAX_ITEMS = 3;
    public static final int MAX_CHAIN_LENGTH = 3;
    public static final int COMPARATOR_MIN = 0;
    public static final int COMPARATOR_MAX = 7;
    public static final String ALIGN_TAG = "align_items_to_bottom";
    public static final int UPDATE_FLAG = 3;
    public static final double[][] SHAPE_BOXES = {
            {0.0, 12.0, 11.0, 16.0, 16.0, 13.0},
            {0.0, 0.0, 13.0, 16.0, 16.0, 16.0},
            {0.0, 0.0, 11.0, 16.0, 4.0, 13.0}
    };

    /** Three-slot shelf entity surface, implemented by the mod's block entity. */
    public interface ShelfView {
        ItemStack get(int slot);
        void set(int slot, ItemStack stack);
        void setChangedWithGameEvent(String event);
    }

    /** Hotbar-like inventory surface for the batch swap. */
    public interface InventoryView {
        int size();
        ItemStack get(int slot);
        void set(int slot, ItemStack stack);
        void setChanged();
        boolean creative();
    }

    private ShelfLogic() {}

    /** 取比较器信号: bits 0..2 give 0..7; client / wrong side / wrong entity give 0. */
    public static int comparatorSignal(boolean clientSide, boolean oppositeFacing, ShelfView shelf) {
        if (clientSide || !oppositeFacing || shelf == null) {
            return 0;
        }
        int bit0 = shelf.get(0).isEmpty() ? 0 : 1;
        int bit1 = shelf.get(1).isEmpty() ? 0 : 1;
        int bit2 = shelf.get(2).isEmpty() ? 0 : 1;
        return bit0 + bit1 * 2 + bit2 * 4;
    }

    public static boolean hasComparatorOutput() {
        return true;
    }

    /** 换物品不通知: returns the previous stack after replacing the slot. */
    public static ItemStack swapWithoutNotifying(ShelfView shelf, int slot, ItemStack held) {
        ItemStack previous = shelf.get(slot);
        shelf.set(slot, held);
        return previous;
    }

    /** 换单个物品: creative keeps the held copy when nothing was taken out. */
    public static boolean swapSingle(ItemStack held, boolean creative, ShelfView shelf,
            int slot, InventoryView inventory, int selectedSlot) {
        ItemStack taken = swapWithoutNotifying(shelf, slot, held);
        ItemStack replacement = creative && taken.isEmpty() ? held.copy() : taken;
        inventory.set(selectedSlot, replacement);
        inventory.setChanged();
        shelf.setChangedWithGameEvent(replacement.isEmpty() ? "" : "item_interact_finish");
        return !taken.isEmpty();
    }

    /** 命中槽 from hit position and facing: 0..2, or -1 when outside. */
    public static int hitSlot(double horizontalHit, boolean facingNorthOrSouth, boolean reversed) {
        double v = reversed ? 1.0D - horizontalHit : horizontalHit;
        if (v < 0.0D || v > 1.0D) {
            return -1;
        }
        if (!facingNorthOrSouth) {
            return -1;
        }
        int slot = (int) (v * COLUMNS);
        return slot > 2 ? 2 : slot;
    }

    /**
     * 换快捷栏: connected shelves are ordered "left end ... center ... right end".
     * inventorySlot = 9 - (chainLength - chainIndex) * containerSize + slot.
     */
    public static boolean swapHotbar(List<ShelfView> connected, InventoryView inventory) {
        if (connected.isEmpty()) {
            return false;
        }
        boolean swapped = false;
        for (int chainIndex = 0; chainIndex < connected.size(); chainIndex++) {
            ShelfView shelf = connected.get(chainIndex);
            if (shelf == null) {
                continue;
            }
            for (int slot = 0; slot < MAX_ITEMS; slot++) {
                int inventorySlot = 9 - (connected.size() - chainIndex) * MAX_ITEMS + slot;
                if (inventorySlot < 0 || inventorySlot > inventory.size()) {
                    continue;
                }
                ItemStack put = inventory.get(inventorySlot);
                ItemStack taken = swapWithoutNotifying(shelf, slot, put);
                if (!put.isEmpty() || !taken.isEmpty()) {
                    inventory.set(inventorySlot, taken);
                    swapped = true;
                }
            }
            inventory.setChanged();
            shelf.setChangedWithGameEvent("entity_interact");
        }
        return swapped;
    }

    /** 侧链: connectable requires the powered state and the shelf tag. */
    public static boolean connectable(boolean powered, boolean inShelfTag) {
        return inShelfTag && powered;
    }

    public static int maxChainLength() {
        return MAX_CHAIN_LENGTH;
    }

    /** 断电后 SIDE_CHAIN_PART is reset to unconnected. */
    public static String sideChainPartAfterPowerLoss() {
        return "unconnected";
    }

    /** SideChainPartBlock: left end ... center ... right end, max 3. */
    public static List<Integer> connectedSlots(int center, int leftSteps, int rightSteps) {
        List<Integer> out = new ArrayList<>();
        for (int step = leftSteps; step >= 1; step--) {
            out.add(center - step);
        }
        out.add(center);
        for (int step = 1; step <= rightSteps && out.size() < MAX_CHAIN_LENGTH; step++) {
            out.add(center + step);
        }
        return out;
    }
}
