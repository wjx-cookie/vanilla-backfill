package vanillabackfill.content.vegetation;

import com.mojang.datafixers.types.Type;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BackfillBlockEntityBuilders;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;

/**
 * Cards test_block / test_instance_block. 26.4 Blocks.java:4708-4713:
 *   TEST_BLOCK = register(BlockItemIds.TEST_BLOCK, TestBlock::new,
 *     Properties.of().mapColor(COLOR_LIGHT_GRAY)
 *       .strength(-1.0F, 3600000.0F).noLootTable())
 *   TEST_INSTANCE_BLOCK = register(BlockItemIds.TEST_INSTANCE_BLOCK,
 *     TestInstanceBlock::new,
 *     Properties.of().noOcclusion()
 *       .strength(-1.0F, 3600000.0F).noLootTable())
 * Both ids are vanilla-namespace and never collide with 1.21.1 ids.
 *
 * MODE is 26.4 BlockStateProperties.TEST_BLOCK_MODE ("mode"), which 1.21.1
 * lacks; built here with the identical EnumProperty shape.
 *
 * BlockEntityType.validBlocks must contain the block (1.21.1
 * BlockEntityType.java:300), so the types are created after the blocks,
 * in the same register() window.
 */
public final class TestBlocks {
    private TestBlocks() {}

    public static final EnumProperty<TestBlockMode> MODE =
            EnumProperty.create("mode", TestBlockMode.class);

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static BlockEntityType<TestBlockEntity> TEST_BLOCK_ENTITY;
    public static BlockEntityType<TestInstanceBlockEntity> TEST_INSTANCE_BLOCK_ENTITY;

    private static <T extends BlockEntity> BlockEntityType<T> create(
            String id, BiFunction<BlockPos, BlockState, T> factory, Block block, String choice) {
        Type<?> type = Util.fetchChoiceType(References.BLOCK_ENTITY, choice);
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.Vegetation.vanilla(id),
                BackfillBlockEntityBuilders.create(factory, Set.of(block), type));
    }

    /** Fabric / single-window path. */
    public static synchronized void register() {
        registerBlocks();
        registerItems();
        registerEntityTypes();
    }

    /** The BLOCK registry window (one event per registry on NeoForge). */
    public static synchronized void registerBlocks() {
        if (BLOCKS.containsKey("test_block")) return;
        BlockBehaviour.Properties testProperties = BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GRAY)
                .strength(-1.0F, 3600000.0F).noLootTable();
        BlockBehaviour.Properties instanceProperties = BlockBehaviour.Properties.of()
                .noOcclusion()
                .strength(-1.0F, 3600000.0F).noLootTable();
        registerBlock("test_block", new TestBlock(testProperties));
        registerBlock("test_instance_block", new TestInstanceBlock(instanceProperties));
    }

    private static Block registerBlock(String id, Block block) {
        Block registeredBlock = Registry.register(BuiltInRegistries.BLOCK,
                vanillabackfill.content.Vegetation.vanilla(id), block);
        BLOCKS.put(id, registeredBlock);
        return registeredBlock;
    }

    /** The ITEM registry window: BlockItems for the landed blocks. */
    public static synchronized void registerItems() {
        if (ITEMS.containsKey("test_block")) return;
        ITEMS.put("test_block", Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Vegetation.vanilla("test_block"),
                new BlockItem(get("test_block"), new Item.Properties())));
        ITEMS.put("test_instance_block", Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Vegetation.vanilla("test_instance_block"),
                new BlockItem(get("test_instance_block"), new Item.Properties())));
    }

    /** The BLOCK_ENTITY_TYPE window; needs both blocks already registered. */
    public static synchronized void registerEntityTypes() {
        if (TEST_BLOCK_ENTITY != null) return;
        registerBlocks();
        TEST_BLOCK_ENTITY = create("test_block", TestBlockEntity::new, get("test_block"), "test_block");
        TEST_INSTANCE_BLOCK_ENTITY = create("test_instance_block",
                TestInstanceBlockEntity::new, get("test_instance_block"), "test_instance_block");
    }

    public static Block get(String id) {
        registerBlocks();
        return BLOCKS.get(id);
    }

    public static Item item(String id) {
        registerItems();
        return ITEMS.get(id);
    }
}
