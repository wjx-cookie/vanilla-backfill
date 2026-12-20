package vanillabackfill.content.vegetation;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;

/**
 * 26.4 TestBlockEntity.java (127 lines), line for line on 1.21.1's
 * CompoundTag + HolderLookup.Provider save/load contract.
 * 26.4 uses ValueOutput/ValueInput (store/read with codecs); the 1.21.1
 * equivalents putString/getString + putBoolean/getBoolean preserve the same
 * keys and defaults (mode fallback FAIL, message "", powered false).
 *
 * All 26.4 lines are reproduced, including
 * level.getBlockTicks().willTickThisTick(pos, block) (1.21.1's
 * LevelTickAccess has the same method).
 */
public class TestBlockEntity extends BlockEntity {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String DEFAULT_MESSAGE = "";
    private static final boolean DEFAULT_POWERED = false;

    private TestBlockMode mode;
    private String message = DEFAULT_MESSAGE;
    private boolean powered = DEFAULT_POWERED;
    private boolean triggered;

    public TestBlockEntity(BlockPos pos, BlockState state) {
        super(TestBlocks.TEST_BLOCK_ENTITY, pos, state);
        this.mode = state.getValue(TestBlocks.MODE);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("mode", this.mode.getSerializedName());
        tag.putString("message", this.message);
        tag.putBoolean("powered", this.powered);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        String name = tag.getString("mode");
        TestBlockMode read = TestBlockMode.FAIL;
        for (TestBlockMode m : TestBlockMode.values()) {
            if (m.getSerializedName().equals(name)) { read = m; break; }
        }
        this.mode = read;
        this.message = tag.getString("message");
        this.powered = tag.getBoolean("powered");
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    private void updateBlockState() {
        if (this.level != null) {
            BlockPos pos = this.getBlockPos();
            BlockState state = this.level.getBlockState(pos);
            if (state.is(TestBlocks.get("test_block"))) {
                this.level.setBlock(pos, state.setValue(TestBlocks.MODE, this.mode), 2);
            }
        }
    }

    public boolean isPowered() { return this.powered; }
    public void setPowered(boolean powered) { this.powered = powered; }
    public TestBlockMode getMode() { return this.mode; }
    public void setMode(TestBlockMode mode) { this.mode = mode; this.updateBlockState(); }

    private Block getBlockType() { return this.getBlockState().getBlock(); }

    public void reset() {
        this.triggered = false;
        if (this.mode == TestBlockMode.START && this.level != null) {
            this.setPowered(false);
            this.level.updateNeighborsAt(this.getBlockPos(), this.getBlockType());
        }
    }

    public void trigger() {
        if (this.mode == TestBlockMode.START && this.level != null) {
            this.setPowered(true);
            BlockPos pos = this.getBlockPos();
            this.level.updateNeighborsAt(pos, this.getBlockType());
            // 1.21.1 LevelTickAccess.willTickThisTick exists (net/minecraft/world/ticks/
            // LevelTickAccess.java:6); verified, so this 26.4 line is exact,
            // not an approximation.
            this.level.getBlockTicks().willTickThisTick(pos, this.getBlockType());
            this.log();
        } else {
            if (this.mode == TestBlockMode.LOG) this.log();
            this.triggered = true;
        }
    }

    public void log() {
        if (!this.message.isBlank()) {
            LOGGER.info("Test {} (at {}): {}", this.mode.getSerializedName(), this.getBlockPos(), this.message);
        }
    }

    public boolean hasTriggered() { return this.triggered; }
    public String getMessage() { return this.message; }
    public void setMessage(String message) { this.message = message; }
}
