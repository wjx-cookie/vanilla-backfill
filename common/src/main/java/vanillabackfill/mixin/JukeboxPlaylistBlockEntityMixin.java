package vanillabackfill.mixin;

import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vanillabackfill.content.frost.JukeboxPlaylist;

/** Card jukebox_playlist: 1.21.1's JukeboxBlockEntity.tick(Level, BlockPos,
 *  BlockState, JukeboxBlockEntity) is the native carrier for 26.4's
 *  tickWithoutRecord -> tryToAdvancePlaylist(false) chain. The playlist
 *  position is stored in the same "playlist_position" NBT key and data slot 0
 *  semantics, read by the container's ContainerData in 1.21.1. */
@Mixin(JukeboxBlockEntity.class)
public abstract class JukeboxPlaylistBlockEntityMixin implements JukeboxPlaylistAccess {
    @Unique private OptionalInt backfill$playlistPosition = OptionalInt.empty();

    @Shadow private ItemStack item;

    @Override
    public OptionalInt backfill$playlistPosition() { return this.backfill$playlistPosition; }

    @Override
    public void backfill$setPlaylistPosition(OptionalInt value) {
        this.backfill$playlistPosition = value == null ? OptionalInt.empty() : value;
    }

    @Override
    public ItemStack backfill$item() { return this.item; }

    @Inject(method = "tick", at = @At("TAIL"))
    private static void backfill$tickPlaylist(Level level, BlockPos pos, BlockState state,
                                              JukeboxBlockEntity entity, CallbackInfo ci) {
        if (level.isClientSide() || !JukeboxPlaylist.isInPlaylistMode(level, pos)) return;
        BlockEntity above = level.getBlockEntity(pos.above());
        if (!(above instanceof Container container)) return;
        boolean hasRecord = state.getValue(net.minecraft.world.level.block.JukeboxBlock.HAS_RECORD);
        boolean playing = entity.getSongPlayer().isPlaying();
        if (hasRecord && playing) return;
        JukeboxPlaylistAccess access = (JukeboxPlaylistAccess) (Object) entity;
        OptionalInt next = JukeboxPlaylist.findNextPlaylistPosition(container,
                access.backfill$playlistPosition().orElse(JukeboxPlaylist.NO_PLAYLIST_POS));
        if (next.isEmpty()) return;
        access.backfill$setPlaylistPosition(next);
        ItemStack current = access.backfill$item();
        JukeboxPlaylist.advancePlaylist(container, next.getAsInt(), current, entity::setTheItem);
        entity.setChanged();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void backfill$savePlaylist(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        if (this.backfill$playlistPosition.isPresent()) {
            tag.putInt(JukeboxPlaylist.PLAYLIST_POSITION_TAG, this.backfill$playlistPosition.getAsInt());
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void backfill$loadPlaylist(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        this.backfill$playlistPosition = tag.contains(JukeboxPlaylist.PLAYLIST_POSITION_TAG)
                ? OptionalInt.of(tag.getInt(JukeboxPlaylist.PLAYLIST_POSITION_TAG))
                : OptionalInt.empty();
    }
}
