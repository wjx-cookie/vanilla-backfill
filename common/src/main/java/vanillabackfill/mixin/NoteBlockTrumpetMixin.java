package vanillabackfill.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.BackfillGuards;
import vanillabackfill.content.juvenile.TrumpetInstruments;

/** Card note_block_trumpet: the 26.4 copper-block trumpet instruments.
 *
 *  26.4 NoteBlock.setInstrument reads the block BELOW the note block's
 *  BlockState.instrument() and stores it in the INSTRUMENT property; the
 *  four copper weathering states carry TRUMPET* because
 *  Blocks.java:5095-5099 sets the instrument on the COPPER_BLOCK
 *  collection and five cut/chiseled/stairs/slab collections copy it.
 *  26.4 NoteBlock.triggerEvent then plays instrument.getSoundEvent() with
 *  SoundSource.RECORDS, volume 3.0F, pitch getPitchFromNote(note), and
 *  spawns a NOTE particle at (x+0.5, y+1.2, z+0.5) with note/24.0.
 *
 *  1.21.1 has no TRUMPET enum values and a final instrument field, so the
 *  native triggerEvent hook is the carrier: for the exact 40 copper-family
 *  ids below the note block, play the exact 26.4 sound event with the same
 *  source/volume/pitch/particle; everything else stays 100% vanilla.
 *  The INSTRUMENT BlockState property remains HARP on 1.21.1 (cannot
 *  express trumpet) - recorded in docs/known_diffs.md. */
@Mixin(NoteBlock.class)
public class NoteBlockTrumpetMixin {
    @Inject(method = "triggerEvent", at = @At("HEAD"), cancellable = true)
    private void backfill$trumpetInstrument(BlockState state, Level level, BlockPos pos,
                                            int type, int data,
                                            CallbackInfoReturnable<Boolean> cir) {
        if (!BackfillGuards.active() || type != 0) return;
        SoundEvent sound = TrumpetInstruments.forBlock(
                level.getBlockState(pos.below()).getBlock());
        if (sound == null) return;
        int note = state.getValue(NoteBlock.NOTE);
        // 26.4 NoteBlock.getPitchFromNote: (float)Math.pow(2.0, (note-12)/12.0)
        float pitch = (float) Math.pow(2.0, (note - 12) / 12.0);
        level.addParticle(ParticleTypes.NOTE,
                pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                note / 24.0, 0.0, 0.0);
        // 26.4 uses playSeededSound(..., 3.0F, pitch, random.nextLong());
        // 1.21.1's playSound carrier has the same observable source/volume/pitch.
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                sound, SoundSource.RECORDS, 3.0F, pitch);
        cir.setReturnValue(true);
    }
}
