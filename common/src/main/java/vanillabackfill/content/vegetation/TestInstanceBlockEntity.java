package vanillabackfill.content.vegetation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Card test_instance_block, deliberately downgraded as the card's own
 * 落地注意 permits ("测试框架内容可降级").
 *
 * 26.4 TestInstanceBlockEntity.java is 498 lines built on the 26.4-only
 * GameTestInstance registry, StructureTemplate placement,
 * BoundingBoxRenderable, BeaconBeamOwner, error markers and a CLEARED/
 * RUNNING/FINISHED state machine. 1.21.1 has none of those, so writing a
 * look-alike state machine would be inventing behaviour. This class carries
 * only the block-entity identity and one persisted string key, so the
 * registered type is valid and save/load cannot corrupt a world.
 *
 * NOT reproduced (explicitly, see known_diffs.md): the "data"/"errors"
 * codecs, test lookup, structure placement, beacon beams, bounding-box
 * rendering, status transitions and the openTestInstanceBlock GUI.
 */
public class TestInstanceBlockEntity extends BlockEntity {
    private String testName = "";

    public TestInstanceBlockEntity(BlockPos pos, BlockState state) {
        super(TestBlocks.TEST_INSTANCE_BLOCK_ENTITY, pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("test", this.testName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.testName = tag.getString("test");
    }

    public String getTestName() { return this.testName; }
    public void setTestName(String name) { this.testName = name; this.setChanged(); }
}
