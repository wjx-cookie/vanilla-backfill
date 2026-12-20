package vanillabackfill.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Normal mods need to register new tree decorator types; the vanilla
 *  TreeDecoratorType.register is private. A static invoker on an interface
 *  mixin is the standard way to reach it on both loaders without widening
 *  the vanilla class. */
@Mixin(TreeDecoratorType.class)
public interface TreeDecoratorTypeInvoker {
    @Invoker("register")
    static TreeDecoratorType<?> backfillRegister(String name, MapCodec<?> codec) {
        throw new AssertionError();
    }
}
