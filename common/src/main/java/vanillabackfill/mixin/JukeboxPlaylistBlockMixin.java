package vanillabackfill.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.JukeboxBlock;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.frost.JukeboxPlaylist;

/** Card jukebox_playlist: 26.4 JukeboxBlock.createBlockStateDefinition adds
 *  HAS_RECORD + PLAYLIST_MODE. 1.21.1's Block.createBlockStateDefinition is
 *  the native carrier; only the extra property is added by this injection. */
@Mixin(JukeboxBlock.class)
public class JukeboxPlaylistBlockMixin {
    @Inject(method = "createBlockStateDefinition", at = @At("HEAD"))
    private void backfill$playlistState(StateDefinition.Builder<Block, BlockState> builder,
                                        CallbackInfo ci) {
        builder.add(JukeboxPlaylist.PLAYLIST_MODE);
    }
}
