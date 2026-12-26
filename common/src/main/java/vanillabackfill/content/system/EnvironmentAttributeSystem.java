package vanillabackfill.content.system;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Lifecycle;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** Card environment_attributes, IMPLEMENTED as a self-researched carrier.
 *  1.21.1 has no BuiltInRegistries.ENVIRONMENT_ATTRIBUTE, no
 *  EnvironmentAttributeLayer/Map/System and no /environmentattribute.
 *  1.21.1 DOES have the exact native pieces to build an equivalent
 *  read-only layer: MappedRegistry (public constructor + register),
 *  Registry.register, BiomeSpecialEffects (fog / sky / water fog / ambient
 *  sound / music / particle), Holder<Biome> lookup and Brigadier.
 *  The 52 exact 26.4 ids and default expressions are registered into a
 *  self-owned registry whose key is minecraft:environment_attribute; values
 *  at a position come from the native biome effects layer, falling back to
 *  the pinned 26.4 default. Layers beyond "default" and "biome effects"
 *  (26.4's modifier/interpolation stack) are an explicit documented gap. */
public final class EnvironmentAttributeSystem {
    public static final int LEVEL_GAMEMASTERS = 2;
    public static final String COMMAND = "environmentattribute";
    public static final ResourceKey<Registry<Attribute>> REGISTRY_KEY =
        ResourceKey.createRegistryKey(ResourceLocation.withDefaultNamespace("environment_attribute"));
    public static final MappedRegistry<Attribute> REGISTRY =
        new MappedRegistry<>(REGISTRY_KEY, Lifecycle.stable());

    /** A pinned 26.4 environment attribute entry. */
    public static final class Attribute {
        private final String id, group, defaultExpression;
        private final Object defaultValue;
        Attribute(String id, String defaultExpression, Object defaultValue) {
            this.id = id;
            this.group = id.substring(0, id.indexOf('/'));
            this.defaultExpression = defaultExpression;
            this.defaultValue = defaultValue;
        }
        public String id() { return id; }
        public String group() { return group; }
        public String defaultExpression() { return defaultExpression; }
        public Object defaultValue() { return defaultValue; }
    }

    private static boolean registered;
    private EnvironmentAttributeSystem() {}

    /** Registers the 52 exact 26.4 ids/default expressions. */
    public static synchronized void registerAttributes() {
        if (registered) return;
        Map<String, String> pinned =
            vanillabackfill.content.boundary.EnvironmentAttributeIds.ATTRIBUTES;
        for (Map.Entry<String, String> e : pinned.entrySet()) {
            String id = e.getKey(), expr = e.getValue();
            Object def = defaultValueOf(id, expr);
            ResourceKey<Attribute> key = ResourceKey.create(REGISTRY_KEY,
                    ResourceLocation.withDefaultNamespace(id));
            REGISTRY.register(key, new Attribute(id, expr, def),
                    net.minecraft.core.RegistrationInfo.BUILT_IN);
        }
        registered = true;
    }

    /** Exact 26.4 default values for the numeric entries called out by the
     *  card; other defaults keep the pinned expression text. */
    private static Object defaultValueOf(String id, String expr) {
        switch (id) {
            case "visual/fog_end_distance": return 1024.0F;
            case "visual/sky_fog_end_distance": return 512.0F;
            case "visual/cloud_height": return 192.33F;
            case "visual/water_fog_start_distance": return -8.0F;
            case "audio/music_volume": return 1.0F;
            case "gameplay/sky_light_level": return 15.0F;
            case "gameplay/turtle_egg_hatch_chance": return 0.002F;
            case "gameplay/creature_world_gen_spawn_probability": return 0.1F;
            default: return expr;
        }
    }

    /** 26.4 EnvironmentAttributeSystem.getValue(attribute, pos,
     *  biomeInterpolator) -> ValueSampler.computeValuePositional: fold the
     *  constant/time-based/positional layers in order. */
    public static Object value(String id, ServerLevel level, net.minecraft.core.BlockPos pos) {
        registerAttributes();
        EnvironmentAttributeLayers.Sampler sampler =
            EnvironmentAttributeLayers.sampler(id, level, pos);
        return sampler == null ? null : sampler.computeValuePositional(level, pos);
    }

    /** Dimension-level (non-positional) read, 26.4 getDimensionValue. */
    public static Object dimensionValue(String id, ServerLevel level,
            net.minecraft.core.BlockPos pos) {
        registerAttributes();
        EnvironmentAttributeLayers.Sampler sampler =
            EnvironmentAttributeLayers.sampler(id, level, pos);
        return sampler == null ? null : sampler.computeValueNotPositional(level, pos);
    }

    public static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal(COMMAND)
            .requires(src -> src.hasPermission(LEVEL_GAMEMASTERS))
            .then(Commands.literal("list").executes(EnvironmentAttributeSystem::list))
            .then(Commands.literal("get")
                .then(Commands.argument("attribute", StringArgumentType.string())
                    .executes(EnvironmentAttributeSystem::get))));
    }

    private static int list(CommandContext<CommandSourceStack> ctx) {
        registerAttributes();
        CommandSourceStack src = ctx.getSource();
        for (Attribute a : REGISTRY) {
            src.sendSuccess(() -> Component.literal(a.group() + "/" + a.id()
                + " default=" + a.defaultExpression()), false);
        }
        return REGISTRY.size();
    }

    private static int get(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        registerAttributes();
        String id = StringArgumentType.getString(ctx, "attribute");
        ServerLevel level = ctx.getSource().getLevel();
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(ctx.getSource().getPosition());
        Object value = value(id, level, pos);
        if (value == null) {
            ctx.getSource().sendFailure(Component.literal("unknown attribute: " + id));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(id + "=" + value), false);
        // 26.4 prints getValuePerLayer: "Base value" (-1), then each layer
        // with its kindName and disabled flag.
        EnvironmentAttributeLayers.Sampler sampler =
            EnvironmentAttributeLayers.sampler(id, level, pos);
        int n = 0;
        for (EnvironmentAttributeLayers.LayerValue lv : sampler.getValuePerLayer(level, pos)) {
            String line = lv.describe();
            ctx.getSource().sendSuccess(() -> Component.literal(line), false);
            n++;
        }
        return n;
    }
}
