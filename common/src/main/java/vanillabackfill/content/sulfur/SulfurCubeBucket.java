package vanillabackfill.content.sulfur;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Card sulfur_cube_bucket: 26.4 SulfurCubeContent.java is a record
 *  SulfurCubeContent(ItemStackTemplate absorbedBlockItemStack) with a Codec
 *  and a tooltip key entity.minecraft.sulfur_cube.content. 1.21.1 HAS
 *  Registries.DATA_COMPONENT_TYPE, DataComponentType.builder().persistent and
 *  ItemStack.CODEC: the native carrier for the "sulfur_cube_content"
 *  component identity (ItemStackTemplate has no 1.21.1 twin, so ItemStack
 *  is the documented reduction). The bucket item identity and the two exact
 *  26.4 bucket sound events are registered on the same chain. */
public final class SulfurCubeBucket {
    public static final String ITEM_ID = "sulfur_cube_bucket";
    public static final String COMPONENT_ID = "sulfur_cube_content";
    public static final String TOOLTIP_KEY = "entity.minecraft.sulfur_cube.content";
    public static DataComponentType<ItemStack> CONTENT;
    private static boolean componentRegistered;
    private static boolean itemRegistered;
    private SulfurCubeBucket() {}

    /** 1.21.1 ItemStack.SIMPLE_ITEM_CODEC is the native non-recursive codec
     *  for a serialized item stack (the 26.4 ItemStackTemplate has no twin). */
    public static synchronized void registerComponent() {
        if (componentRegistered) return;
        CONTENT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
                vanillabackfill.content.Sulfurs.vanilla(COMPONENT_ID),
                DataComponentType.<ItemStack>builder()
                        .persistent(ItemStack.SIMPLE_ITEM_CODEC).build());
        componentRegistered = true;
    }

    public static synchronized void registerItem() {
        if (itemRegistered) return;
        registerComponent();
        Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Sulfurs.vanilla(ITEM_ID),
                new Item(new Item.Properties()));
        itemRegistered = true;
    }
}
