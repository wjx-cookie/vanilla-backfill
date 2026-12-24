package vanillabackfill.content.poplar;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** Card straw_bed: 26.4 StrawBedBlock.java (decompiled) extends
 *  AbstractBedBlock with BASE_SHAPE = Block.column(16,0,4), PILLOW_SHAPE =
 *  Block.box(0,0,0,16,5,8), destroyBed() plays STRAW_BED_BREAK_LEAVE and
 *  emits levelEvent 2014, and getSleptInBedStatType() = SLEEP_IN_STRAW_BED.
 *  1.21.1 HAS BedBlock(DyeColor, BlockBehaviour.Properties) with the native
 *  FACING/PART/OCCUPIED/WATERLOGGED state chain and Player.startSleeping
 *  logic, BlockBehaviour.spawnDestroyParticles (called by
 *  playerWillDestroy), Level.playSound and Level.levelEvent: real carriers for the block, its sleep behaviour, the
 *  break-leave sound and world event 2014.
 *  Explicit gaps: 1.21.1 has no AbstractBedBlock, EnvironmentAttributes.
 *  STRAW_BED_RULE or Stats.SLEEP_IN_STRAW_BED; the DyeColor.YELLOW used to
 *  satisfy BedBlock's constructor is an identity-layer stand-in. */
public final class StrawBedBlock extends BedBlock {
    public static final int WORLD_EVENT_BREAK_LEAVE = 2014;

    public StrawBedBlock(BlockBehaviour.Properties properties) {
        super(DyeColor.YELLOW, properties);
    }

    /** 1.21.1 Block.spawnDestroyParticles is called by playerWillDestroy and
     *  is the exact native carrier for 26.4 StrawBedBlock.spawnDestroyParticles
     *  (levelEvent 2014 with getId(state)); the break-leave sound from 26.4's
     *  destroyBed is played on the same chain. */
    @Override
    protected void spawnDestroyParticles(Level level, Player player, BlockPos pos, BlockState state) {
        level.playSound(null, pos, StrawBedBlocks.breakLeaveSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        level.levelEvent(WORLD_EVENT_BREAK_LEAVE, pos, Block.getId(state));
    }
}
