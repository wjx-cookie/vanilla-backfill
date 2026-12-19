package vanillabackfill;

import java.util.function.BiConsumer;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The mod's actual content objects. Each field is a real 1.21.1 Block / Item /
 * particle / sound instance, held exactly like Blocks.PINK_PETALS in vanilla,
 * and handed to a loader registrar so both loaders register the same instance.
 *
 * No loader API is referenced here; the common sourceset stays vanilla-only.
 */
public final class BackfillContent {

    public static final Block LEAF_LITTER = new LeafLitterBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_BROWN)
        .replaceable()
        .noCollission()
        .sound(SoundType.PINK_PETALS)
        .pushReaction(PushReaction.DESTROY));

    public static final Block BUSH = new BackfillBushBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.PLANT)
        .replaceable()
        .noCollission()
        .instabreak()
        .sound(SoundType.GRASS)
        .ignitedByLava()
        .pushReaction(PushReaction.DESTROY));

    public static final Block FIREFLY_BUSH = new BackfillFireflyBushBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.PLANT)
        .ignitedByLava()
        .lightLevel(state -> 2)
        .noCollission()
        .instabreak()
        .sound(SoundType.SWEET_BERRY_BUSH)
        .pushReaction(PushReaction.DESTROY));

    /** 26.4 ParticleTypes.FIREFLY: same id, native SimpleParticleType. */
    public static final SimpleParticleType FIREFLY = new SimpleParticleType(false) {};

    /** 26.4 SoundEvents.FIREFLY_BUSH_IDLE: same id, native SoundEvent. */
    public static final SoundEvent FIREFLY_BUSH_IDLE = SoundEvent.createVariableRangeEvent(
        ResourceLocation.withDefaultNamespace("block.firefly_bush.idle"));

    public static final Item LEAF_LITTER_ITEM = new BlockItem(LEAF_LITTER, new Item.Properties());
    public static final Item BUSH_ITEM = new BlockItem(BUSH, new Item.Properties());
    public static final Item FIREFLY_BUSH_ITEM = new BlockItem(FIREFLY_BUSH, new Item.Properties());

    private BackfillContent() {}

    /** Registers every block through a loader-supplied vanilla registrar. */
    public static void registerBlocks(BiConsumer<String, Block> registrar) {
        registrar.accept("leaf_litter", LEAF_LITTER);
        registrar.accept("bush", BUSH);
        registrar.accept("firefly_bush", FIREFLY_BUSH);
    }

    /** Registers every item through a loader-supplied vanilla registrar. */
    public static void registerItems(BiConsumer<String, Item> registrar) {
        registrar.accept("leaf_litter", LEAF_LITTER_ITEM);
        registrar.accept("bush", BUSH_ITEM);
        registrar.accept("firefly_bush", FIREFLY_BUSH_ITEM);
    }

    public static void registerParticleTypes(BiConsumer<String, SimpleParticleType> registrar) {
        registrar.accept("firefly", FIREFLY);
    }

    public static void registerSoundEvents(BiConsumer<String, SoundEvent> registrar) {
        registrar.accept("block.firefly_bush.idle", FIREFLY_BUSH_IDLE);
    }
}
