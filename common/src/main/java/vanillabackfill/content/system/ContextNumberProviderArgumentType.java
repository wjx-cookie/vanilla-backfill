package vanillabackfill.content.system;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.serialization.JsonOps;
import java.util.Collection;
import java.util.List;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.level.storage.loot.providers.number.NumberProviders;

/** Card compute_command: 26.4's ContextFloatProviderArgument /
 *  ContextIntProviderArgument argument types, on 1.21.1's exact native
 *  carriers (Brigadier ArgumentType + ArgumentTypeInfo + SingletonArgument
 *  Info + BuiltInRegistries.COMMAND_ARGUMENT_TYPE + NumberProviders.CODEC).
 *
 *  The command dispatcher now receives a real NumberProvider object instead
 *  of a String that the command body parses itself. 26.4's provider argument
 *  is context-aware (CommandBuildContext); this one is context-free but
 *  resolves the same Codec<NumberProvider> with the same six provider types,
 *  so the client-side argument synchronisation works natively. */
public final class ContextNumberProviderArgumentType implements ArgumentType<NumberProvider> {
    public static final String ID = "backfill:compute_provider";
    private static final DynamicCommandExceptionType INVALID_PROVIDER =
        new DynamicCommandExceptionType(raw -> Component.translatableEscape(
            "commands.compute.result.named.invalid", "provider", raw));

    private static boolean registered;
    private ContextNumberProviderArgumentType() {}

    public static ContextNumberProviderArgumentType instance() {
        return new ContextNumberProviderArgumentType();
    }

    /** 1.21.1's argument-type registry + synchronisation info. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static synchronized void register() {
        if (registered) return;
        Registry.register(BuiltInRegistries.COMMAND_ARGUMENT_TYPE,
                net.minecraft.resources.ResourceLocation.parse(ID),
                (net.minecraft.commands.synchronization.ArgumentTypeInfo)
                    SingletonArgumentInfo.contextFree(ContextNumberProviderArgumentType::instance));
        registered = true;
    }

    @Override
    public NumberProvider parse(StringReader reader) throws CommandSyntaxException {
        String raw;
        if (reader.canRead() && reader.peek() == '"') {
            raw = reader.readQuotedString();
        } else {
            raw = reader.readUnquotedString();
        }
        JsonElement json;
        try {
            json = JsonParser.parseString(raw);
        } catch (RuntimeException e) {
            throw INVALID_PROVIDER.create(raw);
        }
        try {
            return NumberProviders.CODEC.parse(JsonOps.INSTANCE, json)
                    .getOrThrow(msg -> INVALID_PROVIDER.create(raw));
        } catch (CommandSyntaxException e) {
            throw e;
        } catch (RuntimeException e) {
            throw INVALID_PROVIDER.create(raw);
        }
    }

    @Override
    public Collection<String> getExamples() {
        return List.of("5", "{\"type\":\"minecraft:uniform\",\"min\":1,\"max\":5}",
            "{\"type\":\"minecraft:constant\",\"value\":3}");
    }
}
