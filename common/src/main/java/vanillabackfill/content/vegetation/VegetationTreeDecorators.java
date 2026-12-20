package vanillabackfill.content.vegetation;

import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import vanillabackfill.mixin.TreeDecoratorTypeInvoker;

/** 26.4 tree decorator types 1.21.1 lacks, registered under their vanilla
 *  ids so the injected fallen_tree data files decode. Uses the same invoker
 *  as the pale garden group. */
public final class VegetationTreeDecorators {
    private VegetationTreeDecorators() {}

    @SuppressWarnings("unchecked")
    public static TreeDecoratorType<AttachedToLogsDecorator> ATTACHED_TO_LOGS;

    public static synchronized void register() {
        if (ATTACHED_TO_LOGS == null) {
            ATTACHED_TO_LOGS = (TreeDecoratorType<AttachedToLogsDecorator>)
                    TreeDecoratorTypeInvoker.backfillRegister("attached_to_logs", AttachedToLogsDecorator.CODEC);
        }
    }
}
