package vanillabackfill.content.poplar;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Card straw_bed: registration layer on 1.21.1's native BLOCK/ITEM/
 *  SOUND_EVENT registries, plus the exact 26.4 break-leave sound id. */
public final class StrawBedBlocks {
    public static final String BLOCK_ID = "straw_bed";
    public static final String SOUND_ID = "block.straw_bed.break_leave";
    private static boolean registered;
    private static SoundEvent breakLeave;
    private static StrawBedBlock block;
    private StrawBedBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        breakLeave = Registry.register(BuiltInRegistries.SOUND_EVENT,
                vanillabackfill.content.ContentSets.vanilla(SOUND_ID),
                SoundEvent.createVariableRangeEvent(
                        vanillabackfill.content.ContentSets.vanilla(SOUND_ID)));
        block = new StrawBedBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_YELLOW).sound(SoundType.GRASS).strength(0.2F));
        Registry.register(BuiltInRegistries.BLOCK,
                vanillabackfill.content.ContentSets.vanilla(BLOCK_ID), block);
        registered = true;
    }

    public static synchronized void registerItems() {
        register();
        Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.ContentSets.vanilla(BLOCK_ID),
                new BlockItem(block(), new Item.Properties()));
    }

    public static StrawBedBlock block() {
        register();
        return block;
    }

    public static SoundEvent breakLeaveSound() {
        register();
        return breakLeave;
    }
}
