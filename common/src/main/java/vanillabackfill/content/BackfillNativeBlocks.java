package vanillabackfill.content;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/**
 * Several 1.21.1 vanilla block constructors are protected (usable only from
 * net.minecraft.world.level.block). Plain public subclasses expose them the
 * normal mod way; no behaviour is overridden and no vanilla class is touched.
 */
public final class BackfillNativeBlocks {

    private BackfillNativeBlocks() {}

    public static final class Button extends ButtonBlock {
        public Button(BlockSetType type, int ticks, BlockBehaviour.Properties properties) {
            super(type, ticks, properties);
        }
    }

    public static final class Door extends DoorBlock {
        public Door(BlockSetType type, BlockBehaviour.Properties properties) {
            super(type, properties);
        }
    }

    public static final class PressurePlate extends PressurePlateBlock {
        public PressurePlate(BlockSetType type, BlockBehaviour.Properties properties) {
            super(type, properties);
        }
    }

    public static final class TrapDoor extends TrapDoorBlock {
        public TrapDoor(BlockSetType type, BlockBehaviour.Properties properties) {
            super(type, properties);
        }
    }

    public static final class Torch extends TorchBlock {
        public Torch(SimpleParticleType particle, BlockBehaviour.Properties properties) {
            super(particle, properties);
        }
    }

    public static final class WallTorch extends WallTorchBlock {
        public WallTorch(SimpleParticleType particle, BlockBehaviour.Properties properties) {
            super(particle, properties);
        }
    }
}
