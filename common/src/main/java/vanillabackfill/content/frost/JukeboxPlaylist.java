package vanillabackfill.content.frost;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.ChestType;

/** Card jukebox_playlist: 1.21.1 native carriers for 26.4's playlist mode.
 *
 *  The decompiled 26.4 JukeboxBlockEntity shows playlist_position (data slot
 *  0), NO_PLAYLIST_POS = -1, shouldLoop(), isInPlaylistMode(),
 *  findNextPlaylistPosition(), advancePlaylist() and tryToAdvancePlaylist().
 *  1.21.1 HAS JukeboxBlockEntity (tick/getSongPlayer/setTheItem/
 *  getComparatorOutput/loadAdditional/saveAdditional), Container, ChestBlock,
 *  BooleanProperty, TagKey and ContainerData, so the mode is carried on the
 *  native jukebox chain via guarded mixins rather than being "no carrier".
 *  26.4's JukeboxSongPlayer / jukebox_playable component are not recreated:
 *  1.21.1's own JukeboxSongPlayer is reused by the block entity. */
public final class JukeboxPlaylist {
    private JukeboxPlaylist() {}

    public static final BooleanProperty PLAYLIST_MODE = BooleanProperty.create("playlist_mode");
    public static final TagKey<net.minecraft.world.level.block.Block> JUKEBOX_CONTAINERS =
            TagKey.create(Registries.BLOCK,
                    ResourceLocation.withDefaultNamespace("jukebox_containers"));
    public static final int NO_PLAYLIST_POS = -1;
    public static final String PLAYLIST_POSITION_TAG = "playlist_position";

    /** 26.4 isInPlaylistMode: block above is in #jukebox_containers, has a
     *  Container block entity, and is not a double chest. */
    public static boolean isInPlaylistMode(LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState aboveState = level.getBlockState(above);
        BlockEntity aboveEntity = level.getBlockEntity(above);
        boolean chestOk = !(aboveState.getBlock() instanceof ChestBlock)
                || aboveState.getValue(ChestBlock.TYPE) == ChestType.SINGLE;
        return aboveState.is(JUKEBOX_CONTAINERS) && aboveEntity instanceof Container && chestOk;
    }

    /** 26.4 findNextPlaylistPosition: ring scan of at most one full cycle,
     *  start clamped to [-1, containerSize), -1 means from the beginning. */
    public static OptionalInt findNextPlaylistPosition(Container container, int start) {
        int size = container.getContainerSize();
        int startIndex = Math.max(-1, Math.min(start, size - 1));
        for (int offset = 1; offset <= size; offset++) {
            int slot = (startIndex + offset) % size;
            if (isMusicDisc(container.getItem(slot))) return OptionalInt.of(slot);
        }
        return OptionalInt.empty();
    }

    /** 26.4 isMusicDisc checks the jukebox_playable component; 1.21.1 HAS
     *  the SAME component (net.minecraft.world.item.JukeboxPlayable /
     *  DataComponents.JUKEBOX_PLAYABLE, confirmed in the pinned 1.21.1
     *  source-jar file list and ItemStack.addToTooltip). Exact carrier, not
     *  an item-tag approximation. */
    public static boolean isMusicDisc(ItemStack stack) {
        return stack.getComponents().has(net.minecraft.core.component.DataComponents.JUKEBOX_PLAYABLE)
                || isBackfillDisc(stack);
    }

    private static boolean isBackfillDisc(ItemStack stack) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getPath().startsWith("music_disc_");
    }

    /** 26.4 advancePlaylist: swap the container slot with the jukebox item,
     *  old disc goes back into the container first. */
    public static void advancePlaylist(Container container, int slot, ItemStack jukeboxItem,
                                       java.util.function.Consumer<ItemStack> setJukeboxItem) {
        ItemStack newDisc = container.getItem(slot);
        container.setItem(slot, jukeboxItem);
        setJukeboxItem.accept(newDisc);
    }
}
