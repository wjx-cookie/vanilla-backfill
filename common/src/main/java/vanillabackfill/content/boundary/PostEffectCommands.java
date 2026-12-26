package vanillabackfill.content.boundary;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import vanillabackfill.content.system.PostEffectStack;

/** Card posteffect: 26.4 PostEffectCommand.java (decompiled) registers
 *  /posteffect add|clear|list|remove at CommandPermissionLevels
 *  .LEVEL_GAMEMASTERS with EntityArgument.players()/player(),
 *  IdentifierArgument.id() and CommandResponseTracker, emitting
 *  commands.posteffect.* feedback (add/clear/remove broadcast true,
 *  list broadcast false, list returns the effect count).
 *  1.21.1 HAS the exact native Brigadier carriers and additive lang; the
 *  per-player effect stack and CommandResponseTracker are supplied by our
 *  own PostEffectStack + duck instead of replacing vanilla classes.
 *  Client-side post-effect rendering is still an explicit gap. */
public final class PostEffectCommands {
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

    private static final SimpleCommandExceptionType ERROR_ADD_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.posteffect.add.failed"));
    private static final SimpleCommandExceptionType ERROR_CLEAR_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.posteffect.clear.failed"));
    private static final SimpleCommandExceptionType ERROR_REMOVE_FAILED =
        new SimpleCommandExceptionType(Component.translatable("commands.posteffect.remove.failed"));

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
        int changed = 0;
        for (ServerPlayer p : players) if (PostEffectStack.add(p, id)) changed++;
        if (changed == 0) throw ERROR_ADD_FAILED.create();
        for (ServerPlayer p2 : players) vanillabackfill.content.system.PostEffectStack.sync(p2);
        feedback(ctx, "commands.posteffect.add.success.single",
            "commands.posteffect.add.success.multiple", players, id, changed, true);
        return changed;
    }

    private static int remove(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "posteffect");
        int changed = 0;
        for (ServerPlayer p : players) if (PostEffectStack.remove(p, id)) changed++;
        if (changed == 0) throw ERROR_REMOVE_FAILED.create();
        for (ServerPlayer p2 : players) vanillabackfill.content.system.PostEffectStack.sync(p2);
        feedback(ctx, "commands.posteffect.remove.success.single",
            "commands.posteffect.remove.success.multiple", players, id, changed, true);
        return changed;
    }

    private static int clear(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        int changed = 0;
        for (ServerPlayer p : players) if (PostEffectStack.clear(p)) changed++;
        if (changed == 0) throw ERROR_CLEAR_FAILED.create();
        for (ServerPlayer p2 : players) vanillabackfill.content.system.PostEffectStack.sync(p2);
        CommandSourceStack src = ctx.getSource();
        if (changed == 1) {
            ServerPlayer p = players.iterator().next();
            src.sendSuccess(() -> Component.translatable(
                "commands.posteffect.clear.success.single", p.getDisplayName()), true);
        } else {
            int finalChanged = changed;
            src.sendSuccess(() -> Component.translatable(
                "commands.posteffect.clear.success.multiple", finalChanged), true);
        }
        return changed;
    }

    /** 26.4: empty text or "size + comma-joined names", returns count,
     *  broadcast false. */
    private static int list(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
        Set<ResourceLocation> effects = PostEffectStack.list(target);
        if (effects.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.translatable(
                "commands.posteffect.list.empty", target.getDisplayName()), false);
            return 0;
        }
        String names = effects.stream().map(ResourceLocation::toString)
            .collect(Collectors.joining(", "));
        ctx.getSource().sendSuccess(() -> Component.translatable(
            "commands.posteffect.list.success", target.getDisplayName(), effects.size(), names), false);
        return effects.size();
    }

    private static void feedback(CommandContext<CommandSourceStack> ctx,
            String single, String multiple, Collection<ServerPlayer> players,
            ResourceLocation id, int changed, boolean broadcast) {
        CommandSourceStack src = ctx.getSource();
        if (changed == 1) {
            ServerPlayer p = players.iterator().next();
            src.sendSuccess(() -> Component.translatable(single, id, p.getDisplayName()), broadcast);
        } else {
            src.sendSuccess(() -> Component.translatable(multiple, id, changed), broadcast);
        }
    }
}
