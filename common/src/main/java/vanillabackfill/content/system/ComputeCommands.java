package vanillabackfill.content.system;

import com.google.gson.JsonParser;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/** Card compute_command, IMPLEMENTED (not boundary-registered).
 *  26.4 ComputeCommand.java uses ContextFloatProviderArgument /
 *  ContextIntProviderArgument + LootContextSources + ContextKeySet, none of
 *  which exist in 1.21.1. 1.21.1 DOES have the exact native numeric-provider
 *  chain: NumberProviders.CODEC (Codec<NumberProvider>),
 *  NumberProvider.getFloat/getInt(LootContext), LootParams.Builder(ServerLevel)
 *  .create(LootContextParamSet), LootContext.Builder(LootParams)
 *  .create(Optional<ResourceLocation>), LootContextParamSets.EMPTY,
 *  Brigadier + FloatArgument + CommandSourceStack.sendSuccess.
 *
 *  The 26.4 provider argument is carried as a StringArgumentType holding
 *  a NumberProviders.CODEC-shaped JSON string (or an inline constant): an
 *  explicit A->B reduction, documented in known_diffs.md, that keeps the
 *  command usable instead of pinning it as dead evidence. Feedback keys,
 *  branch structure, ordering (integer builds the loot context first; float
 *  reads the provider first), floor(original*scale), exact/rounded and both
 *  invalid-value exceptions follow 26.4 ComputeCommand.java exactly. */
public final class ComputeCommands {
    public static final int LEVEL_GAMEMASTERS = 2;
    public static final String COMMAND = "compute";
    public static final float DEFAULT_SCALE = 1.0F;

    private static final Dynamic2CommandExceptionType INVALID_NAMED_VALUE =
        new Dynamic2CommandExceptionType((provider, value) ->
            Component.translatableEscape("commands.compute.result.named.invalid", provider, value));
    private static final DynamicCommandExceptionType INVALID_UNNAMED_VALUE =
        new DynamicCommandExceptionType(value ->
            Component.translatableEscape("commands.compute.result.unnamed.invalid", value));

    private ComputeCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(COMMAND)
            .requires(src -> src.hasPermission(LEVEL_GAMEMASTERS))
            .then(Commands.literal("integer")
                .then(Commands.argument("provider", StringArgumentType.greedyString())
                    .executes(ComputeCommands::computeInt)))
            .then(Commands.literal("float")
                .then(Commands.argument("provider", StringArgumentType.string())
                    .executes(ctx -> computeFloat(ctx, DEFAULT_SCALE))
                    .then(Commands.argument("scale", FloatArgumentType.floatArg())
                        .executes(ctx -> computeFloat(ctx, FloatArgumentType.getFloat(ctx, "scale")))))));
    }

    /** 1.21.1 NumberProviders.CODEC is the native carrier of 26.4's
     *  Context*Provider argument: a full numeric provider with getInt /
     *  getFloat(LootContext), including constant/uniform/binomial/score/
     *  storage/enchantment_level types. */
    private static NumberProvider provider(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        String raw = StringArgumentType.getString(ctx, "provider");
        var json = JsonParser.parseString(raw);
        try {
            return NumberProviders.CODEC.parse(JsonOps.INSTANCE, json)
                    .getOrThrow(msg -> INVALID_UNNAMED_VALUE.create(raw));
        } catch (CommandSyntaxException e) {
            throw e;
        } catch (RuntimeException e) {
            throw INVALID_NAMED_VALUE.create(raw, e.getMessage());
        }
    }

    private static LootContext lootContext(CommandSourceStack source) {
        ServerLevel level = source.getLevel();
        LootParams params = new LootParams.Builder(level).create(LootContextParamSets.EMPTY);
        return new LootContext.Builder(params).create(Optional.empty());
    }

    private static int computeInt(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        // 26.4: integer branch builds the loot context first, then reads provider.
        LootContext context = lootContext(ctx.getSource());
        NumberProvider provider = provider(ctx);
        int result;
        try {
            result = provider.getInt(context);
        } catch (RuntimeException e) {
            throw INVALID_UNNAMED_VALUE.create(String.valueOf(e.getMessage()));
        }
        ctx.getSource().sendSuccess(() -> Component.translatableEscape(
                "commands.compute.result.unnamed.exact", result), false);
        return result;
    }

    private static int computeFloat(CommandContext<CommandSourceStack> ctx, float scale)
            throws CommandSyntaxException {
        // 26.4: float branch reads the provider first, then builds loot context.
        NumberProvider provider = provider(ctx);
        LootContext context = lootContext(ctx.getSource());
        float original;
        try {
            original = provider.getFloat(context);
        } catch (RuntimeException e) {
            throw INVALID_NAMED_VALUE.create("provider", String.valueOf(e.getMessage()));
        }
        if (!Float.isFinite(original) || !Float.isFinite(original * scale)) {
            throw INVALID_UNNAMED_VALUE.create(String.valueOf(original));
        }
        int result = Mth.floor(original * scale);
        if (result == original) {
            ctx.getSource().sendSuccess(() -> Component.translatableEscape(
                    "commands.compute.result.unnamed.exact", result), false);
        } else {
            float shown = original;
            ctx.getSource().sendSuccess(() -> Component.translatableEscape(
                    "commands.compute.result.unnamed.rounded", shown, result), false);
        }
        return result;
    }
}
