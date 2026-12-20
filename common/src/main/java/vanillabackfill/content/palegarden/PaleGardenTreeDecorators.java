package vanillabackfill.content.palegarden;

import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import vanillabackfill.mixin.TreeDecoratorTypeInvoker;

/** The two 26.4 tree decorator types 1.21.1 lacks. They are registered in
 *  the same vanilla registry under their vanilla ids, so the injected
 *  configured features can reference minecraft:pale_moss and
 *  minecraft:creaking_heart exactly as 26.4 does. */
public final class PaleGardenTreeDecorators {
    public static TreeDecoratorType<PaleMossDecorator> PALE_MOSS;
    public static TreeDecoratorType<CreakingHeartDecorator> CREAKING_HEART;
    private static boolean registered;
    private PaleGardenTreeDecorators() {}

    public static void register() {
        if (registered) return;
        // The vanilla private register() already does Registry.register under
        // its vanilla id; the invoker only makes it reachable.
        PALE_MOSS = cast(TreeDecoratorTypeInvoker.backfillRegister("pale_moss", PaleMossDecorator.CODEC));
        CREAKING_HEART = cast(TreeDecoratorTypeInvoker.backfillRegister("creaking_heart", CreakingHeartDecorator.CODEC));
        registered = true;
    }

    @SuppressWarnings("unchecked")
    private static <P extends net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator>
            TreeDecoratorType<P> cast(TreeDecoratorType<?> type) {
        return (TreeDecoratorType<P>) type;
    }
}
