package vanillabackfill.middle;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import vanillabackfill.content.system.MiddleLayerPackMetadata;

/** The user's "insert a step before all packs load, force-convert to a
 *  middle layer, then let our self-researched parts act on top" idea,
 *  implemented on 1.21.1's native PackResources interface.
 *
 *  1.21.1 has PackRepository.openAllSelected() -> List<PackResources> ->
 *  MultiPackResourceManager, CompositePackResources (primary + overlays),
 *  and a stack-ordered getResource/getResourceStack. No loader is replaced:
 *  this class WRAPS an already-selected pack and translates on demand.
 *
 *  Two lazy translations, both done in getResource/listResources so no
 *  build-time materialisation is needed:
 *   - pack.mcmeta: 26.4 min_format/max_format -> 1.21.1 pack_format int
 *     (exact rule shared with MiddleLayerPackMetadata and the verify fixture)
 *   - assets/<ns>/items/<id>.json -> assets/<ns>/models/item/<id>.json
 *     (26.4 item model definitions -> 1.21.1 model path). The JSON body is
 *     passed through the injector's own lowering rule shape: a 26.4
 *     "model" definition is a 1.21.1 model with parent/generated fallback.
 *
 *  Every other method delegates byte for byte, so the user's own pack,
 *  Via, Iris and the vanilla stack keep their own chains. */
public final class MiddleLayerPackResources implements PackResources {
    private final PackResources delegate;

    public MiddleLayerPackResources(PackResources delegate) {
        this.delegate = delegate;
    }

    public PackResources delegate() {
        return this.delegate;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        String path = location.getPath();
        if (path.equals("pack.mcmeta")) {
            return translateMetadata(type, location);
        }
        if (type == PackType.CLIENT_RESOURCES && path.startsWith("models/item/")) {
            // 26.4 packs put item definitions in items/<id>.json; 1.21.1
            // looks them up as models/item/<id>.json. Lazy, on demand.
            String id = path.substring("models/item/".length());
            if (id.endsWith(".json")) {
                id = id.substring(0, id.length() - 5);
                IoSupplier<InputStream> upstream = this.delegate.getResource(
                    type, ResourceLocation.fromNamespaceAndPath(
                        location.getNamespace(), "items/" + id + ".json"));
                if (upstream != null) {
                    return () -> lowerItemModel(upstream.get());
                }
            }
        }
        return this.delegate.getResource(type, location);
    }

    private IoSupplier<InputStream> translateMetadata(PackType type, ResourceLocation location) {
        IoSupplier<InputStream> upstream = this.delegate.getResource(type, location);
        if (upstream == null) return null;
        return () -> {
            byte[] raw;
            try (InputStream in = upstream.get()) {
                if (in == null) return null;
                raw = in.readAllBytes();
            }
            String text = new String(raw, StandardCharsets.UTF_8);
            JsonObject meta;
            try {
                meta = JsonParser.parseString(text).getAsJsonObject();
            } catch (RuntimeException e) {
                return new ByteArrayInputStream(raw);
            }
            if (!meta.has("min_format") && !meta.has("max_format")) {
                return new ByteArrayInputStream(raw); // legacy: untouched
            }
            int format = MiddleLayerPackMetadata.toPackFormat(meta);
            if (format < 0) return new ByteArrayInputStream(raw);
            meta.addProperty("pack_format", format);
            meta.remove("min_format");
            meta.remove("max_format");
            return new ByteArrayInputStream(
                meta.toString().getBytes(StandardCharsets.UTF_8));
        };
    }

    /** 26.4 items/<id>.json -> 1.21.1 models/item/<id>.json shape.
     *  The injector already implements the full lowering (select/base/
     *  special cases); this runtime path applies the same deterministic
     *  rule for the common "model" definition so player-installed 26.4
     *  packs work without being materialised into the mod jar. */
    static InputStream lowerItemModel(InputStream in) throws java.io.IOException {
        if (in == null) return null;
        String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        in.close();
        JsonObject d;
        try {
            d = JsonParser.parseString(text).getAsJsonObject();
        } catch (RuntimeException e) {
            return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        }
        JsonObject out = new JsonObject();
        if (d.has("model") && d.get("model").isJsonObject()) {
            JsonObject m = d.getAsJsonObject("model");
            if (m.has("type") && "minecraft:model".equals(m.get("type").getAsString())) {
                if (m.has("parent")) out.addProperty("parent", m.get("parent").getAsString());
                else out.addProperty("parent", "minecraft:item/generated");
                if (m.has("textures")) out.add("textures", m.get("textures"));
                return new ByteArrayInputStream(
                    out.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void listResources(PackType type, String namespace, String prefix,
                              ResourceOutput output) {
        Set<String> seen = new HashSet<>();
        ResourceOutput wrapped = (loc, supplier) -> {
            seen.add(loc.getPath());
            output.accept(loc, supplier);
        };
        this.delegate.listResources(type, namespace, prefix, wrapped);
        if (type == PackType.CLIENT_RESOURCES
                && (prefix.isEmpty() || "models".equals(prefix)
                    || prefix.startsWith("models/item"))) {
            // Advertise the 26.4 items/ definitions under their 1.21.1 path.
            this.delegate.listResources(type, namespace, "items", (loc, supplier) -> {
                String p = loc.getPath();
                if (!p.startsWith("items/") || !p.endsWith(".json")) return;
                String id = p.substring("items/".length(), p.length() - 5);
                ResourceLocation dest = ResourceLocation.fromNamespaceAndPath(
                    namespace, "models/item/" + id + ".json");
                if (seen.contains(dest.getPath())) return; // stack order: delegate wins
                output.accept(dest, () -> lowerItemModel(supplier.get()));
            });
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return this.delegate.getNamespaces(type);
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer)
            throws java.io.IOException {
        return this.delegate.getMetadataSection(serializer);
    }

    @Override
    public String packId() {
        return this.delegate.packId();
    }

    /** 1.21.1's PackResources.location() is an abstract native hook. */
    @Override
    public PackLocationInfo location() {
        return this.delegate.location();
    }

    /** 1.21.1's PackResources.getRootResource(String...) is an abstract
     *  native hook (root-level files such as pack.png / pack.mcmeta). */
    @Override
    public IoSupplier<InputStream> getRootResource(String... segments) {
        return this.delegate.getRootResource(segments);
    }

    @Override
    public void close() {
        this.delegate.close();
    }
}
