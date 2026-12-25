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
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;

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

    /** Native-carrier read: biome effects at a position, else pinned default. */
    public static Object value(String id, ServerLevel level, net.minecraft.core.BlockPos pos) {
        registerAttributes();
        Attribute attr = REGISTRY.get(ResourceLocation.parse(id));
        if (attr == null) return null;
        BiomeSpecialEffects fx = level.getBiome(pos).value().getSpecialEffects();
        switch (id) {
            case "visual/fog_color": return Integer.toHexString(fx.getFogColor());
            case "visual/water_fog_color": return Integer.toHexString(fx.getWaterFogColor());
            case "visual/sky_color": return Integer.toHexString(fx.getSkyColor());
            case "audio/background_music":
                return fx.getBackgroundMusic().map(m -> m.getEvent().value().getLocation().toString()).orElse("none");
            case "audio/ambient_sounds":
                return fx.getAmbientLoopSoundEvent().map(h -> h.value().getLocation().toString()).orElse("none");
            case "visual/ambient_particles":
                return fx.getAmbientParticleSettings().map(p -> p.toString()).orElse("[]");
            default: return attr.defaultValue();
        }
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
        // 26.4 prints per-layer entries; 1.21.1 has the default and the
        // native biome-effects layer only.
        ctx.getSource().sendSuccess(() -> Component.literal(
            "0 default -> " + REGISTRY.get(ResourceLocation.parse(id)).defaultExpression()), false);
        ctx.getSource().sendSuccess(() -> Component.literal("1 biome_effects -> " + value), false);
        return 1;
    }
}
