package vanillabackfill.mixin;

import java.util.OptionalInt;
import net.minecraft.world.item.ItemStack;

/** Duck interface for the mixin-added playlist position on 1.21.1's
 *  JukeboxBlockEntity (card jukebox_playlist). */
public interface JukeboxPlaylistAccess {
    OptionalInt backfill$playlistPosition();
    void backfill$setPlaylistPosition(OptionalInt value);
    ItemStack backfill$item();
}
