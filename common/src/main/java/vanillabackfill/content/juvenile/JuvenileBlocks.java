package vanillabackfill.content.juvenile;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** Card golden_dandelion, block/item layer, exact 26.4 values.
 *
 *  26.4 Blocks.java:1034-1041:
 *      GOLDEN_DANDELION = register(BlockItemIds.GOLDEN_DANDELION,
 *          p -> new FlowerBlock(MobEffects.SATURATION, 0.35F, p),
 *          Properties.of().mapColor(MapColor.PLANT).noCollision().instabreak()
 *              .sound(BlockSoundSets.GRASS).offsetType(OffsetType.XZ)
 *              .pushReaction(PushReaction.POPPED));
 *  26.4 Blocks.java:2760: POTTED_GOLDEN_DANDELION = register(...,
 *          p -> new FlowerPotBlock(GOLDEN_DANDELION, p), flowerPotProperties()).
 *
 *  1.21.1 HAS FlowerBlock(MobEffect,float,Properties), FlowerPotBlock,
 *  MapColor.PLANT, OffsetType.XZ and MobEffects.SATURATION, so this is a
 *  native exact carrier. Only BlockSoundSets.GRASS -> SoundType.GRASS and
 *  PushReaction.POPPED -> DESTROY are the same documented lowerings used
 *  across the other landed block groups. */
public final class JuvenileBlocks {
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private JuvenileBlocks() {}

    public static synchronized void register() {
        if (registered) return;
        Block flower = new FlowerBlock(MobEffects.SATURATION, 0.35F,
                BlockBehaviour.Properties.of().mapColor(MapColor.PLANT)
                        .noCollission().instabreak().sound(SoundType.GRASS)
                        .offsetType(BlockBehaviour.OffsetType.XZ)
                        .pushReaction(PushReaction.DESTROY));
        BLOCKS.put("golden_dandelion", flower);
        BLOCKS.put("potted_golden_dandelion", new FlowerPotBlock(flower,
                BlockBehaviour.Properties.of().instabreak().noOcclusion()
                        .noCollission().pushReaction(PushReaction.DESTROY)));
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Registry.register(BuiltInRegistries.BLOCK,
                    vanillabackfill.content.Juvenile.vanilla(e.getKey()), e.getValue());
        }
        registered = true;
    }

    public static synchronized void registerItems() {
        register();
        for (String id : JuvenileIds.itemIds()) {
            if (BuiltInRegistries.ITEM.containsKey(
                    vanillabackfill.content.Juvenile.vanilla(id))) continue;
            ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                    vanillabackfill.content.Juvenile.vanilla(id),
                    new BlockItem(BLOCKS.get(id), new Item.Properties())));
        }
    }

    public static Item getGoldenDandelion() {
        registerItems();
        return ITEMS.get("golden_dandelion");
    }

    public static Map<String, Block> all() { register(); return BLOCKS; }
}
