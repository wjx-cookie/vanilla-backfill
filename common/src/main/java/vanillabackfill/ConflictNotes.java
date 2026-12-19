package vanillabackfill;

import java.util.List;

/**
 * Conflicts that must be resolved by choice, not by code. Per the project
 * rule, a 1.21.1 A is never deleted to make room for a 26.4 B; the entry is
 * recorded here and will be written into the README at the documentation
 * stage. Keeping this list in code prevents a silent decision.
 */
public final class ConflictNotes {

    public record Note(String unit, String vanillaA, String backfillB, String resolution) {}

    private static final List<Note> NOTES = List.of(
            new Note("fillbiome",
                    "1.21.1 已注册 /fillbiome",
                    "26.4 增加 GameRules.MAX_BLOCK_MODIFICATIONS 上限与重发群系",
                    "不重复注册命令；体积上限与重发语义按 1.21.1 游戏规则 API 表达， README 标注"),
            new Note("version",
                    "1.21.1 引擎版本常量",
                    "26.4 /version 输出的 data/protocol/pack 版本",
                    "命令输出注明是模组报告值，不是引擎真实版本，README 标注"),
            new Note("dialog",
                    "1.21.1 屏幕 API",
                    "26.4 服务端下发对话框与 StreamCodec",
                    "走模组网络通道，不改 1.21.1 屏幕类，README 标注"),
            new Note("swing",
                    "1.21.1 ServerboundSwingPacket / LivingEntity.swing",
                    "26.4 挥动动画类型与持续刻数、ClientboundSwingAnimationPacket",
                    "服务端挥动用现有 API，动画类型与时长走模组通道，README 标注"),
            new Note("waypoint",
                    "1.21.1 无路标体系",
                    "26.4 路标管理器与定位栏同步",
                    "走模组网络通道，不改 1.21.1 网络包结构，README 标注")
    );

    private ConflictNotes() {}

    public static List<Note> notes() {
        return NOTES;
    }

    public static int count() {
        return NOTES.size();
    }
}
