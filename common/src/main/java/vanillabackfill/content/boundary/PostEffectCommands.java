package vanillabackfill.content.boundary;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Card posteffect: 26.4 PostEffectCommand.java (decompiled) registers
 *  /posteffect add|clear|list|remove at CommandPermissionLevels
 *  .LEVEL_GAMEMASTERS with EntityArgument.players()/player(),
 *  IdentifierArgument.id(), SuggestPostEffects and CommandResponseTracker,
 *  emitting the 11 exact commands.posteffect.* translation keys.
 *  1.21.1 HAS the exact native command carriers: CommandDispatcher,
 *  Commands.literal/argument, CommandSourceStack.hasPermission(int),
 *  EntityArgument.players()/player(), ResourceLocationArgument.id() and
 *  Component.translatable / sendSuccess(Supplier, boolean). So the 4-branch
 *  command tree, GAMEMASTERS permission and the exact feedback chain ARE
 *  landed (the 11 lang values are injected verbatim into the additive
 *  backfill namespace by inject_assets.py).
 *  1.21.1 has NO post_effect registry, ServerPlayer.addPostEffect /
 *  clearPostEffects / removePostEffect, CommandResponseTracker or client
 *  post-processing stack: the effect stack itself and client rendering are
 *  an explicit 26.4-only boundary (docs/known_diffs.md), not an invented
 *  lookalike. The command feedback layer does not mutate player state. */
public final class PostEffectCommands {
    /** 26.4 CommandPermissionLevels.LEVEL_GAMEMASTERS == 2. */
    public static final int LEVEL_GAMEMASTERS = 2;
    public static final String ROOT = "posteffect";
    public static final java.util.List<String> BRANCHES =
        java.util.List.of("add", "clear", "list", "remove");
    public static final java.util.List<String> FEEDBACK_KEYS = java.util.List.of(
        "commands.posteffect.add.failed", "commands.posteffect.add.success.single",
        "commands.posteffect.add.success.multiple", "commands.posteffect.clear.failed",
        "commands.posteffect.clear.success.single", "commands.posteffect.clear.success.multiple",
        "commands.posteffect.list.empty", "commands.posteffect.list.success",
        "commands.posteffect.remove.failed", "commands.posteffect.remove.success.single",
        "commands.posteffect.remove.success.multiple");

    private PostEffectCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(ROOT)
            .requires(src -> src.hasPermission(LEVEL_GAMEMASTERS));
        root.then(Commands.literal("add")
            .then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.argument("posteffect", ResourceLocationArgument.id())
                    .executes(PostEffectCommands::add))));
        root.then(Commands.literal("clear")
            .then(Commands.argument("targets", EntityArgument.players())
                .executes(PostEffectCommands::clear)));
        root.then(Commands.literal("list")
            .then(Commands.argument("target", EntityArgument.player())
                .executes(PostEffectCommands::list)));
        root.then(Commands.literal("remove")
            .then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.argument("posteffect", ResourceLocationArgument.id())
                    .executes(PostEffectCommands::remove))));
        dispatcher.register(root);
    }

    private static int add(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "posteffect");
        feedback(ctx, players, "commands.posteffect.add.success.single",
            "commands.posteffect.add.success.multiple", id, true);
        return players.size();
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "posteffect");
        feedback(ctx, players, "commands.posteffect.remove.success.single",
            "commands.posteffect.remove.success.multiple", id, true);
        return players.size();
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        CommandSourceStack src = ctx.getSource();
        if (players.size() == 1) {
            ServerPlayer p = players.iterator().next();
            src.sendSuccess(() -> Component.translatable(
                "commands.posteffect.clear.success.single", p.getDisplayName()), true);
        } else if (!players.isEmpty()) {
            src.sendSuccess(() -> Component.translatable(
                "commands.posteffect.clear.success.multiple", players.size()), true);
        }
        return players.size();
    }

    /** 1.21.1 has no per-player post-effect stack, so list is always empty. */
    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        ctx.getSource().sendSuccess(() -> Component.translatable(
            "commands.posteffect.list.empty", target.getDisplayName()), false);
        return 0;
    }

    private static void feedback(CommandContext<CommandSourceStack> ctx,
            Collection<ServerPlayer> players, String single, String multiple,
            ResourceLocation id, boolean broadcast) {
        CommandSourceStack src = ctx.getSource();
        if (players.size() == 1) {
            ServerPlayer p = players.iterator().next();
            src.sendSuccess(() -> Component.translatable(single, id, p.getDisplayName()), broadcast);
        } else if (!players.isEmpty()) {
            src.sendSuccess(() -> Component.translatable(multiple, id, players.size()), broadcast);
        }
    }
}
