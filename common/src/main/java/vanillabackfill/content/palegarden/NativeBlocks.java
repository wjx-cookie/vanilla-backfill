package vanillabackfill.content.palegarden;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.grower.TreeGrower;

/**
 * 1.21.1 vanilla block constructors that are protected. Plain public
 * subclasses expose them the normal mod way; no vanilla class is touched and
 * no behaviour is overridden except where a card needs a block entity type.
 */
public final class NativeBlocks {
    private NativeBlocks() {}

    public static final class Button extends ButtonBlock {
        public Button(BlockSetType type, int ticks, BlockBehaviour.Properties properties) { super(type, ticks, properties); }
    }
    public static final class Door extends DoorBlock {
        public Door(BlockSetType type, BlockBehaviour.Properties properties) { super(type, properties); }
    }
    public static final class PressurePlate extends PressurePlateBlock {
        public PressurePlate(BlockSetType type, BlockBehaviour.Properties properties) { super(type, properties); }
    }
    public static final class TrapDoor extends TrapDoorBlock {
        public TrapDoor(BlockSetType type, BlockBehaviour.Properties properties) { super(type, properties); }
    }
    public static final class Stairs extends StairBlock {
        public Stairs(BlockState baseState, BlockBehaviour.Properties properties) { super(baseState, properties); }
    }
    public static final class Sapling extends SaplingBlock {
        public Sapling(TreeGrower grower, BlockBehaviour.Properties properties) { super(grower, properties); }
    }
    public static final class Leaves extends LeavesBlock {
        public Leaves(BlockBehaviour.Properties properties) { super(properties); }
    }
    public static final class ParticleLeaves extends LeavesBlock {
        private final float particleChance;
        private final SimpleParticleType particle;
        public ParticleLeaves(float chance, SimpleParticleType particle, BlockBehaviour.Properties properties) {
            super(properties);
            this.particleChance = chance;
            this.particle = particle;
        }
        public float particleChance() { return particleChance; }
        public SimpleParticleType particle() { return particle; }
    }
}
