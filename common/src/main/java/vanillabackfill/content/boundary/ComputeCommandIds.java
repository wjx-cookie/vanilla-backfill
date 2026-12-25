package vanillabackfill.content.boundary;

import java.util.List;

/** Card compute_command: 26.4 ComputeCommand.java (decompiled) registers
 *  /compute float|integer with ContextFloatProviderArgument /
 *  ContextIntProviderArgument, LootContextSources.addContextSources,
 *  ContextKeySet, ValidationWrapper and CommandPermissionLevels
 *  .LEVEL_GAMEMASTERS, and emits commands.compute.result.* feedback.
 *  1.21.1 HAS CommandDispatcher / Commands.literal / Commands.argument /
 *  CommandSourceStack.sendSuccess and the LootContext chain, but NONE of
 *  the 26.4 argument types, LootContextSources, ContextKeySet or
 *  CommandResponseTracker exist in its 20611-class source tree. A /compute
 *  command whose provider argument cannot be parsed is not a landing; the
 *  exact command shape, exception keys and the "integer builds the loot
 *  context first / float reads the provider first" ordering are pinned here
 *  and audited in the 5p axis instead. */
public final class ComputeCommandIds {
    private ComputeCommandIds() {}

    public static final String COMMAND = "compute";
    public static final List<String> BRANCHES = List.of("float", "integer");
    public static final List<String> FEEDBACK_KEYS = List.of(
        "commands.compute.result.named.invalid",
        "commands.compute.result.unnamed.invalid",
        "commands.compute.result.named.exact",
        "commands.compute.result.unnamed.exact",
        "commands.compute.result.named.rounded",
        "commands.compute.result.unnamed.rounded");
    public static final List<String> ABSENT_26_4_ARGUMENTS = List.of(
        "ContextFloatProviderArgument", "ContextIntProviderArgument",
        "ContextFloatProvider", "ContextIntProvider",
        "LootContextSources", "ContextKeySet", "ValidationWrapper",
        "CommandPermissionLevels", "CommandResponseTracker");
    /** Exact 26.4 computeAsFloat: floor(original * scale). */
    public static final float DEFAULT_SCALE = 1.0F;
    public static final String ORDER_NOTE =
        "integer: LootContext first then provider; float: provider first then LootContext";
}
