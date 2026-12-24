package vanillabackfill.content.sulfur;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Cards potent_sulfur / sulfur_cube / sulfur_cube_bucket: registration on
 *  1.21.1's native BLOCK, ITEM, BLOCK_ENTITY_TYPE, ENTITY_TYPE and
 *  SOUND_EVENT registries. Every id is guarded by RegistrationPlan. */
public final class SulfurRegistries {
    public static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
    public static BlockEntityType<PotentSulfurBlockEntity> POTENT_SULFUR_BLOCK_ENTITY;
    public static PotentSulfurBlock POTENT_SULFUR_BLOCK;
    public static final EntityType<SulfurCube> SULFUR_CUBE = EntityType.Builder
            .<SulfurCube>of((type, level) -> new SulfurCube(type, level), MobCategory.MONSTER)
            .sized(0.6F, 0.6F)
            .clientTrackingRange(8)
            .build("sulfur_cube");
    private static boolean registered;
    private static boolean blockEntityRegistered;
    private SulfurRegistries() {}

    public static synchronized void registerSounds() {
        if (!SOUNDS.isEmpty()) return;
        for (String path : SulfurIds.soundIds()) {
            var id = vanillabackfill.content.Sulfurs.vanilla(path);
            SOUNDS.put(path, Registry.register(BuiltInRegistries.SOUND_EVENT, id,
                    SoundEvent.createVariableRangeEvent(id)));
        }
    }

    public static synchronized void registerBlocks() {
        if (registered) return;
        POTENT_SULFUR_BLOCK = new PotentSulfurBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_YELLOW).sound(SoundType.STONE)
                .strength(1.5F, 3.0F));
        Registry.register(BuiltInRegistries.BLOCK,
                vanillabackfill.content.Sulfurs.vanilla("potent_sulfur"), POTENT_SULFUR_BLOCK);
        registered = true;
    }

    /** NeoForge fires a separate BLOCK_ENTITY_TYPE window. */
    public static synchronized void registerBlockEntityTypes() {
        if (blockEntityRegistered) return;
        registerBlocks();
        POTENT_SULFUR_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
                vanillabackfill.content.Sulfurs.vanilla("potent_sulfur"),
                BlockEntityType.Builder.of(PotentSulfurBlockEntity::new, POTENT_SULFUR_BLOCK).build(null));
        blockEntityRegistered = true;
    }

    public static void registerItems() {
        registerBlocks();
        Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.Sulfurs.vanilla("potent_sulfur"),
                new BlockItem(POTENT_SULFUR_BLOCK, new Item.Properties()));
        SulfurCubeBucket.registerItem();
    }

    public static void registerEntityTypes() {
        Registry.register(BuiltInRegistries.ENTITY_TYPE,
                vanillabackfill.content.Sulfurs.vanilla("sulfur_cube"), SULFUR_CUBE);
    }

    public static void registerComponents() {
        SulfurCubeBucket.registerComponent();
    }

    public static SoundEvent sound(String path) {
        registerSounds();
        SoundEvent event = SOUNDS.get(path);
        if (event == null) throw new IllegalArgumentException("unknown sulfur sound: " + path);
        return event;
    }
}
