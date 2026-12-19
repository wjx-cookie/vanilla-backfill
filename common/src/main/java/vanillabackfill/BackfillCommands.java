package vanillabackfill;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Server-side command layer, registered into the 1.21.1 Brigadier dispatcher.
 *
 * Sources: server/commands/*.txt. /fillbiome is intentionally absent: 1.21.1
 * already owns that literal, so the 26.4 additions are recorded as a conflict
 * choice in ConflictNotes instead of replacing the vanilla command.
 *
 * Every command requires game-master permission (level 2), as the specs say.
 */
public final class BackfillCommands {

    private static final SimpleCommandExceptionType INVALID_UNNAMED =
            new SimpleCommandExceptionType(Component.translatable("commands.compute.result.unnamed.invalid"));

    private BackfillCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerCompute(dispatcher);
        registerDialog(dispatcher);
        registerEnvironmentAttribute(dispatcher);
        registerPostEffect(dispatcher);
        registerRotate(dispatcher);
        registerStopwatch(dispatcher);
        registerSwing(dispatcher);
        registerVersion(dispatcher);
        registerWaypoint(dispatcher);
    }

    private static void registerCompute(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("compute").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("float")
                .then(Commands.argument("provider", StringArgumentType.word())
                        .executes(ctx -> computeFloat(ctx, 1.0F))
                        .then(Commands.argument("scale", FloatArgumentType.floatArg())
                                .executes(ctx -> computeFloat(ctx, FloatArgumentType.getFloat(ctx, "scale"))))));
        root.then(Commands.literal("integer")
                .then(Commands.argument("provider", StringArgumentType.word())
                        .executes(BackfillCommands::computeInt)));
        dispatcher.register(root);
    }

    private static int computeFloat(CommandContext<CommandSourceStack> ctx, float scale)
            throws CommandSyntaxException {
        String provider = StringArgumentType.getString(ctx, "provider");
        float value = ComputeProviders.floatValue(provider);
        if (!Float.isFinite(value)) {
            throw INVALID_UNNAMED.create(Float.toString(value));
        }
        int result = Mth.floor(value * scale);
        CommandSourceStack source = ctx.getSource();
        if (result == value) {
            source.sendSuccess(() -> Component.translatable("commands.compute.result.unnamed.exact", result), false);
        } else {
            source.sendSuccess(
                    () -> Component.translatable("commands.compute.result.unnamed.rounded", value, result), false);
        }
        return result;
    }

    private static int computeInt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String provider = StringArgumentType.getString(ctx, "provider");
        if (!ComputeProviders.hasInt(provider)) {
            throw INVALID_UNNAMED.create(provider);
        }
        int result = ComputeProviders.intValue(provider);
        ctx.getSource().sendSuccess(
                () -> Component.translatable("commands.compute.result.unnamed.exact", result), false);
        return result;
    }

    private static void registerDialog(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("dialog").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("show")
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("dialog", StringArgumentType.word())
                                .executes(ctx -> {
                                    Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                                    String id = StringArgumentType.getString(ctx, "dialog");
                                    int shown = 0;
                                    for (ServerPlayer player : players) {
                                        if (DialogService.get(id) != null) {
                                            shown++;
                                        }
                                    }
                                    String key = DialogService.responseKey("show", players.size());
                                    int finalShown = shown;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.translatable(key, finalShown), false);
                                    return shown;
                                }))));
        root.then(Commands.literal("clear")
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> {
                            Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
                            int cleared = DialogService.clearTargets(toNames(players));
                            String key = DialogService.responseKey("clear", players.size());
                            ctx.getSource().sendSuccess(() -> Component.translatable(key, cleared), false);
                            return cleared;
                        })));
        dispatcher.register(root);
    }

    private static Set<String> toNames(Collection<ServerPlayer> players) {
        Set<String> names = new HashSet<>();
        for (ServerPlayer player : players) {
            names.add(player.getGameProfile().getName());
        }
        return names;
    }

    private static void registerEnvironmentAttribute(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("environmentattribute").requires(s -> s.hasPermission(2));
        root.then(Commands.argument("attribute", StringArgumentType.word())
                .then(Commands.literal("get")
                        .executes(ctx -> environmentGet(ctx, null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> environmentGet(ctx,
                                        BlockPosArgument.getLoadedBlockPos(ctx, "pos"))))));
        dispatcher.register(root);
    }

    private static int environmentGet(CommandContext<CommandSourceStack> ctx, BlockPos pos) {
        String attribute = StringArgumentType.getString(ctx, "attribute");
        List<String> lines = EnvironmentLayerDebug.lines(attribute);
        for (String line : lines) {
            String text = pos == null ? line : line + " @" + pos.toShortString();
            ctx.getSource().sendSuccess(() -> Component.literal(text), false);
        }
        return 1;
    }

    private static void registerPostEffect(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("posteffect").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("add")
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("posteffect", ResourceLocationArgument.id())
                                .executes(ctx -> postEffect(ctx, "add", true)))));
        root.then(Commands.literal("clear")
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> postEffect(ctx, "clear", false))));
        root.then(Commands.literal("list")
                .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> {
                            ServerPlayer player = EntityArgument.getPlayer(ctx, "target");
                            String name = player.getGameProfile().getName();
                            int count = PostEffectService.count(name);
                            if (count == 0) {
                                ctx.getSource().sendSuccess(
                                        () -> Component.translatable("commands.posteffect.list.empty", name), false);
                            } else {
                                String joined = PostEffectService.joined(name);
                                ctx.getSource().sendSuccess(() -> Component.translatable(
                                        "commands.posteffect.list.success", name, count, joined), false);
                            }
                            return count;
                        })));
        root.then(Commands.literal("remove")
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(Commands.argument("posteffect", ResourceLocationArgument.id())
                                .executes(ctx -> postEffect(ctx, "remove", false)))));
        dispatcher.register(root);
    }

    private static int postEffect(CommandContext<CommandSourceStack> ctx, String action, boolean add)
            throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(ctx, "targets");
        Set<String> names = toNames(players);
        int successes;
        String effectId = "";
        if ("add".equals(action) || "remove".equals(action)) {
            ResourceLocation id = ResourceLocationArgument.getId(ctx, "posteffect");
            effectId = id.toString();
            successes = PostEffectService.successCount(names, effectId, add);
        } else {
            successes = 0;
            for (String name : names) {
                successes += PostEffectService.clear(name);
            }
        }
        String key = "commands.posteffect." + action + (players.size() == 1 ? ".single" : ".multiple");
        int finalSuccesses = successes;
        ctx.getSource().sendSuccess(() -> Component.translatable(key, players.size()), true);
        return finalSuccesses;
    }

    private static void registerRotate(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("rotate").requires(s -> s.hasPermission(2));
        root.then(Commands.argument("target", EntityArgument.entity())
                .then(Commands.argument("rotation", StringArgumentType.word())
                        .executes(ctx -> {
                            Entity entity = EntityArgument.getEntity(ctx, "target");
                            String rotation = StringArgumentType.getString(ctx, "rotation");
                            // Relative values subtract the current heading first.
                            boolean relative = rotation.startsWith("~");
                            float yaw = parseFloat(rotation, entity.getYRot());
                            float pitch = parseFloat(rotation, entity.getXRot());
                            entity.setYRot(relative ? yaw - entity.getYRot() : yaw);
                            entity.setXRot(relative ? pitch - entity.getXRot() : pitch);
                            ctx.getSource().sendSuccess(
                                    () -> Component.translatable("commands.rotate.success", entity.getName()), false);
                            return 1;
                        }))
                .then(Commands.literal("facing")
                        .then(Commands.argument("facingLocation", BlockPosArgument.blockPos())
                                .executes(ctx -> {
                                    Entity entity = EntityArgument.getEntity(ctx, "target");
                                    BlockPos pos = BlockPosArgument.getLoadedBlockPos(ctx, "facingLocation");
                                    double dx = pos.getX() - entity.getX();
                                    double dy = pos.getY() - entity.getEyeY();
                                    double dz = pos.getZ() - entity.getZ();
                                    double horizontal = Math.sqrt(dx * dx + dz * dz);
                                    entity.setYRot((float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F);
                                    entity.setXRot((float) -(Math.atan2(dy, horizontal) * 180.0D / Math.PI));
                                    ctx.getSource().sendSuccess(
                                            () -> Component.translatable("commands.rotate.success", entity.getName()),
                                            false);
                                    return 1;
                                }))));
        dispatcher.register(root);
    }

    private static float parseFloat(String raw, float current) {
        String text = raw.startsWith("~") ? raw.substring(1) : raw;
        if (text.isEmpty()) {
            return current;
        }
        try {
            return Float.parseFloat(text);
        } catch (NumberFormatException ignored) {
            return current;
        }
    }

    private static void registerStopwatch(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("stopwatch").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("create")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(ctx -> {
                            String id = ResourceLocationArgument.getId(ctx, "id").toString();
                            boolean created = StopwatchService.create(id);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    created ? "commands.stopwatch.create.success" : "commands.stopwatch.already_exists",
                                    id), false);
                            return created ? 1 : 0;
                        })));
        root.then(Commands.literal("query")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(ctx -> stopwatchQuery(ctx, 1.0D))
                        .then(Commands.argument("scale", DoubleArgumentType.doubleArg())
                                .executes(ctx -> stopwatchQuery(ctx, DoubleArgumentType.getDouble(ctx, "scale"))))));
        root.then(Commands.literal("restart")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(ctx -> {
                            String id = ResourceLocationArgument.getId(ctx, "id").toString();
                            boolean ok = StopwatchService.restart(id);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    ok ? "commands.stopwatch.restart.success" : "commands.stopwatch.does_not_exist", id),
                                    false);
                            return ok ? 1 : 0;
                        })));
        root.then(Commands.literal("remove")
                .then(Commands.argument("id", ResourceLocationArgument.id())
                        .executes(ctx -> {
                            String id = ResourceLocationArgument.getId(ctx, "id").toString();
                            boolean ok = StopwatchService.remove(id);
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    ok ? "commands.stopwatch.remove.success" : "commands.stopwatch.does_not_exist", id),
                                    false);
                            return ok ? 1 : 0;
                        })));
        dispatcher.register(root);
    }

    private static int stopwatchQuery(CommandContext<CommandSourceStack> ctx, double scale) {
        String id = ResourceLocationArgument.getId(ctx, "id").toString();
        double elapsed = StopwatchService.elapsedSeconds(id);
        if (elapsed < 0.0D) {
            ctx.getSource().sendFailure(Component.translatable("commands.stopwatch.does_not_exist", id));
            return 0;
        }
        ctx.getSource().sendSuccess(
                () -> Component.translatable("commands.stopwatch.query", id, elapsed), false);
        return StopwatchService.scaledResult(id, scale);
    }

    private static void registerSwing(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("swing").requires(s -> s.hasPermission(2));
        root.executes(ctx -> swing(ctx, List.of(ctx.getSource().getEntityOrException()),
                InteractionHand.MAIN_HAND, 6));
        root.then(Commands.argument("targets", EntityArgument.entities())
                .executes(ctx -> swing(ctx, EntityArgument.getEntities(ctx, "targets"),
                        InteractionHand.MAIN_HAND, 6)));
        dispatcher.register(root);
    }

    private static int swing(CommandContext<CommandSourceStack> ctx, Collection<? extends Entity> targets,
            InteractionHand hand, int duration) {
        int living = 0;
        for (Entity entity : targets) {
            if (entity instanceof LivingEntity mob) {
                mob.swing(hand, true);
                living++;
            }
        }
        String key = living == 0 ? "commands.swing.failed.notliving"
                : "commands.swing.success." + (living == 1 ? "single" : "multiple");
        int finalLiving = living;
        ctx.getSource().sendSuccess(() -> Component.translatable(key, finalLiving), false);
        return living;
    }

    private static void registerVersion(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("version").requires(s -> s.hasPermission(2))
                .executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    source.sendSuccess(() -> Component.literal("Vanilla Backfill report"), false);
                    for (String line : VersionReport.lines()) {
                        String text = line;
                        source.sendSuccess(() -> Component.literal(text), false);
                    }
                    return 1;
                }));
    }

    private static void registerWaypoint(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("waypoint").requires(s -> s.hasPermission(2));
        root.then(Commands.literal("list").executes(ctx -> {
            int count = WaypointService.emitterCount();
            String dimension = ctx.getSource().getLevel().dimension().location().toString();
            if (count == 0) {
                ctx.getSource().sendSuccess(
                        () -> Component.translatable("commands.waypoint.list.empty", dimension), false);
            } else {
                ctx.getSource().sendSuccess(
                        () -> Component.translatable("commands.waypoint.list", dimension, count), false);
            }
            return count;
        }));
        root.then(Commands.literal("modify")
                .then(Commands.argument("waypoint", EntityArgument.entity())
                        .then(Commands.literal("color")
                                .then(Commands.literal("reset").executes(ctx -> waypointModify(ctx, "color.reset"))
                                        .executes(ctx -> waypointModify(ctx, "color.reset")))
                                .then(Commands.argument("color", StringArgumentType.word())
                                        .executes(ctx -> waypointModify(ctx, "color")))
                                .then(Commands.literal("hex")
                                        .then(Commands.argument("color", StringArgumentType.word())
                                                .executes(ctx -> waypointModify(ctx, "hex")))))
                        .then(Commands.literal("style")
                                .then(Commands.literal("reset").executes(ctx -> waypointModify(ctx, "style.reset")))
                                .then(Commands.literal("set")
                                        .then(Commands.argument("style", StringArgumentType.word())
                                                .executes(ctx -> waypointModify(ctx, "style")))))));
        dispatcher.register(root);
    }

    private static int waypointModify(CommandContext<CommandSourceStack> ctx, String what)
            throws CommandSyntaxException {
        Entity entity = EntityArgument.getEntity(ctx, "waypoint");
        String id = entity.getStringUUID();
        WaypointService.addEmitter(id);
        WaypointService.Emitter emitter = WaypointService.emitter(id);
        String key = "commands.waypoint.modify." + what;
        switch (what) {
            case "color" -> {
                String color = StringArgumentType.getString(ctx, "color");
                emitter.setColor(WaypointService.colorFromRgb(color.hashCode()));
                ctx.getSource().sendSuccess(() -> Component.translatable(key, color), false);
            }
            case "hex" -> {
                String hex = StringArgumentType.getString(ctx, "color");
                try {
                    int value = Integer.parseUnsignedInt(hex, 16);
                    emitter.setColor(WaypointService.colorFromRgb(value));
                    ctx.getSource().sendSuccess(
                            () -> Component.translatable(key, WaypointService.colorText(value)), false);
                } catch (NumberFormatException ignored) {
                    ctx.getSource().sendFailure(Component.translatable(key, hex));
                }
            }
            case "style" -> {
                String style = StringArgumentType.getString(ctx, "style");
                emitter.setStyle(style);
                ctx.getSource().sendSuccess(() -> Component.translatable(key, style), false);
            }
            default -> {
                emitter.setColor(null);
                if ("style.reset".equals(what)) {
                    emitter.setStyle("");
                }
                ctx.getSource().sendSuccess(() -> Component.translatable(key), false);
            }
        }
        return WaypointService.modifyResult();
    }
}
