package vanillabackfill;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Explicit policy for "1.21.1 implements behaviour B with A, 26.4 implements
 * the same B with C". Without this table there are two ways to go wrong:
 * replacing A with C (breaking vanilla) or running both (double execution).
 *
 * Every entry names exactly one carrier. BORROW_A means C is a specification
 * only and never registers or injects anything. GUARDED_C means the vanilla A
 * stays the default path and the mod's equivalent of C runs only when a guard
 * says the object belongs to this mod. CONFLICT means nothing is done here and
 * the entry is forwarded to ConflictNotes for the README stage.
 *
 * This is the only overlap ledger; it does not duplicate ConflictNotes, whose
 * entries describe behaviours with no 1.21.1 carrier at all.
 */
public final class OverlapPolicy {

    public enum Resolution { BORROW_A, GUARDED_C, CONFLICT }

    public record Overlap(String behaviour, String vanillaA, String backfillC,
            Resolution resolution, String guard, String landingNote) {
        public String carrier() {
            return switch (resolution) {
                case BORROW_A -> vanillaA;
                case GUARDED_C -> vanillaA + " (default) + guarded " + backfillC;
                case CONFLICT -> "recorded, not implemented";
            };
        }
    }

    private static final Map<String, Overlap> TABLE = new LinkedHashMap<>();

    private OverlapPolicy() {}

    private static void add(String behaviour, String vanillaA, String backfillC,
            Resolution resolution, String guard, String note) {
        if (TABLE.containsKey(behaviour)) {
            throw new IllegalStateException("Duplicate overlap behaviour: " + behaviour);
        }
        TABLE.put(behaviour, new Overlap(behaviour, vanillaA, backfillC, resolution, guard, note));
    }

    static {
        add("loot_number_value",
                "NumberProvider / NumberProviders / LOOT_NUMBER_PROVIDER_TYPE",
                "providers/number/ints|floats Context*Provider 注册表",
                Resolution.BORROW_A, "",
                "C 的运算与溢出/NaN 兜底降维进 LootNumberOps；不注册新 provider 类型");
        add("criterion_dispatch",
                "CriteriaTriggers 静态注册 / CriterionTrigger.codec()",
                "CriteriaTriggers.CODEC + TRIGGER_TYPES 注册表",
                Resolution.BORROW_A, "",
                "CriterionSemantics 只给判定语义，不写 BuiltInRegistries.TRIGGER_TYPES");
        add("consume_item_trigger",
                "advancements/critereon/ConsumeItemTrigger",
                "advancements/triggers/ConsumeItemTrigger",
                Resolution.BORROW_A, "",
                "同名换包；沿用 1.21.1 触发器实例，不建第二个监听器表");
        add("block_interaction_trigger",
                "advancements/critereon/AnyBlockInteractionTrigger",
                "DefaultBlockInteractionTrigger / AnyBlockInteractionTrigger",
                Resolution.BORROW_A, "",
                "default 与 any 的差别在 CriterionSemantics 里以 cancelled 参数表达");
        add("item_sub_predicate",
                "advancements/critereon/ItemSubPredicate(s)",
                "core/component/predicates 16 类 + DataComponentMatchers",
                Resolution.BORROW_A, "",
                "DataComponentPredicates 只作 16 个类型名与 64 条上限的描述符");
        add("recipe_serializer",
                "RecipeSerializer 接口 + 静态 register 助手",
                "RecipeSerializers 记录 / 映射编解码注册表",
                Resolution.BORROW_A, "",
                "RecipeSemantics 保留 1.21.1 接口形态；新增配方按 register 助手登记");
        add("dye_crafting",
                "SimpleCraftingRecipeSerializer + CraftingRecipe + RECIPE_SERIALIZER 注册表",
                "DyeRecipe",
                Resolution.BORROW_A, "",
                "26.4 的 matches/assemble 语义写成 1.21.1 原生 CraftingRecipe 实现，按 register 助手登记；配方 JSON 走 1.21.1 原生格式，不建第二套配方分派");
        add("brewing_recipe",
                "PotionBrewing.Builder.addMix / addContainerRecipe",
                "BrewingRecipe 数据驱动配方",
                Resolution.BORROW_A, "",
                "输入药水+试剂→输出药水 三元组正好是 addMix 的形状，用现成酿造表承载，不改 BrewingStandBlockEntity");
        add("brewing_item_output",
                "PotionBrewing.Builder.addMix（输出只能是 Holder<Potion>）",
                "BrewingRecipe 输出任意 ItemStack 模板",
                Resolution.GUARDED_C, "isBackfillId(potion or reagent)",
                "A 层唯一覆盖不到的子情形：输出不是药水的配方才走模组语义，其余全部借旧层");
        add("dispense_behaviour",
                "DispenseItemBehavior + DispenserBlock.registerBehavior",
                "DispenseBehaviorTypes 数据驱动注册表",
                Resolution.BORROW_A, "",
                "DispenseBehaviorCatalog.bind 只调用现有 registerBehavior，不改 DISPENSER_REGISTRY 既有项");
        add("environment_visual_audio",
                "BiomeSpecialEffects 字段 + 客户端雾/天色/环境音判定",
                "EnvironmentAttributes 注册表 + 层系统",
                Resolution.BORROW_A, "",
                "EnvironmentAttributeValues 只供本模组新增群系读取，不改原版群系 effects 值");
        add("command_argument_sync",
                "commands/synchronization/ArgumentTypeInfos",
                "SerializableArgumentTypes / SuggestionProviders",
                Resolution.BORROW_A, "",
                "新命令参数挂 1.21.1 Brigadier dispatcher，不搬运同步层");
        add("loot_condition_function_types",
                "LootItemConditions / LootItemFunctions 静态 Map",
                "LootItemConditionTypes / LootItemFunctions 注册表",
                Resolution.BORROW_A, "",
                "LootConditions 是描述符表，不改静态 Map，新增类型由守卫钩子消费");
        add("slot_access",
                "Container 直接槽位操作",
                "SlotCollection / SlotSources 六类槽源",
                Resolution.BORROW_A, "",
                "SlotSelector 只给范围/限量/计数语义，不建第二套槽集合");
        add("game_rule_storage",
                "GameRules 静态 Key 与值映射",
                "GameRule 对象 + 规则内置注册表",
                Resolution.BORROW_A, "",
                "RuleClockLayers 自建表；/gamerule 与存档仍由 1.21.1 GameRules 处理");
        add("redstone_wire_eval",
                "RedStoneWireBlock 默认求值（类内硬编码，无 evaluator 扩展点）",
                "ExperimentalRedstoneWireEvaluator 两阶段求值",
                Resolution.GUARDED_C, "isBackfillId(wire block) + opt-in switch",
                "A 类没有可挂载的求值器接口，只能守卫切换；RedstoneEvaluator 不与默认求值器同时跑，opt-in 关闭时完全不参与");
        add("block_entity_storage",
                "CompoundTag 读写 / loadAdditional / saveAdditional",
                "ValueInput / ValueOutput / TagValueInput",
                Resolution.BORROW_A, "",
                "ShelfLogic 与方块实体按 1.21.1 NBT 写法落盘，不引入 26.4 存读抽象");
        add("swing_animation",
                "LivingEntity.swing + ServerboundSwingPacket",
                "SwingAnimation 组件 + ClientboundSwingAnimationPacket",
                Resolution.BORROW_A, "",
                "挥动本身完全用旧方法；附加的动画类型与持续刻数无旧层承载，单列 swing_animation_extra 走模组网络通道，不改 1.21.1 挥动包结构");
        add("swing_animation_extra",
                "1.21.1 挥动包无类型/时长字段",
                "SwingAnimation 组件的 type 与 duration",
                Resolution.CONFLICT, "",
                "仅类型与时长走模组网络通道；README 标注");
        add("dialog_display",
                "1.21.1 屏幕 API",
                "server/dialog 服务端下发 + StreamCodec",
                Resolution.CONFLICT, "",
                "走模组网络通道，不替换 1.21.1 屏幕类；README 标注");
        add("waypoint_sync",
                "1.21.1 无路标体系（客户端仅 HUD）",
                "ServerWaypointManager + LocatorBar 同步",
                Resolution.CONFLICT, "",
                "服务端算位置/可见性，同步包走模组通道；README 标注");
        add("fillbiome",
                "已注册的 1.21.1 /fillbiome 命令",
                "26.4 /fillbiome",
                Resolution.BORROW_A, "",
                "核对 1.21.1 源码：量化坐标、包围盒体积上限 GameRules.RULE_COMMAND_MODIFICATION_BLOCK_LIMIT、BiomeResolver 解析器、resendBiomesForChunks 与 success.count 已全部存在，属零迁移条目，不重复注册");
    }

    public static Overlap get(String behaviour) {
        return TABLE.get(behaviour);
    }

    public static Map<String, Overlap> table() {
        return TABLE;
    }

    public static int count() {
        return TABLE.size();
    }

    public static List<Overlap> of(Resolution resolution) {
        List<Overlap> out = new ArrayList<>();
        for (Overlap overlap : TABLE.values()) {
            if (overlap.resolution() == resolution) {
                out.add(overlap);
            }
        }
        return out;
    }

    /** Conflicts are forwarded, not maintained in a second ledger. */
    public static List<String> conflictBehaviours() {
        List<String> out = new ArrayList<>();
        for (Overlap overlap : of(Resolution.CONFLICT)) {
            out.add(overlap.behaviour());
        }
        return out;
    }

    /**
     * Invariant check: one carrier per behaviour, a guarded C always declares
     * its guard, and a borrowed A or a conflict never carries a stray guard.
     */
    public static List<String> violations() {
        List<String> out = new ArrayList<>();
        for (Overlap overlap : TABLE.values()) {
            if (overlap.carrier() == null || overlap.carrier().isEmpty()) {
                out.add("empty carrier: " + overlap.behaviour());
            }
            if (overlap.vanillaA() == null || overlap.backfillC() == null) {
                out.add("missing A or C: " + overlap.behaviour());
            }
            boolean guarded = overlap.resolution() == Resolution.GUARDED_C;
            boolean hasGuard = overlap.guard() != null && !overlap.guard().isEmpty();
            if (guarded != hasGuard) {
                out.add("guard mismatch: " + overlap.behaviour());
            }
            if (overlap.resolution() != Resolution.BORROW_A) {
                String note = overlap.landingNote();
                if (note == null || note.isEmpty()) {
                    out.add("no reason for avoiding A: " + overlap.behaviour());
                }
            }
        }
        return out;
    }

    /** Old-method-first: every non-BORROW_A row must be the exception, not the rule. */
    public static boolean oldMethodPreferred() {
        return consistent()
                && of(Resolution.BORROW_A).size() > of(Resolution.GUARDED_C).size() + of(Resolution.CONFLICT).size();
    }

    public static boolean consistent() {
        return violations().isEmpty();
    }
}
