package vanillabackfill.mixin;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackLocationInfo;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.flag.FeatureFlags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vanillabackfill.content.system.MiddleLayerPackMetadata;

/** The ONE hard gate the user's middle-layer idea had to solve:
 *  1.21.1's PackMetadataSection.CODEC (description / pack_format:int /
 *  supported_formats) rejects 26.4's min_format/max_format arrays before a
 *  pack can even be listed as incompatible. readPackMetadata is the exact
 *  point before the codec parse; we read pack.mcmeta ourselves, translate
 *  ONLY the 26.4-shaped metadata with the shared runtime rule, and hand the
 *  native chain a normal Pack.Metadata. Legacy packs are untouched. */
@Mixin(Pack.class)
public class PackReadMetadataMixin {
    @Inject(method = "readPackMetadata", at = @At("HEAD"), cancellable = true)
    private static void backfill$readMiddleLayerMetadata(
            PackLocationInfo info, Pack.ResourcesSupplier supplier,
            int currentPackFormat, CallbackInfoReturnable<Pack.Metadata> ci) {
        PackResources pr = supplier.openPrimary(info);
        if (pr == null) return;
        IoSupplier<InputStream> metaSupplier = pr.getResource(
            PackType.CLIENT_RESOURCES,
            ResourceLocation.withDefaultNamespace("pack.mcmeta"));
        if (metaSupplier == null) return;
        try (InputStream in = metaSupplier.get()) {
            if (in == null) return;
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject meta = JsonParser.parseString(text).getAsJsonObject();
            if (!meta.has("min_format") && !meta.has("max_format")) return;
            int format = MiddleLayerPackMetadata.toPackFormat(meta);
            if (format < 0) return;
            Component desc = meta.has("description")
                ? Component.literal(meta.get("description").toString())
                : Component.literal("26.4 resource pack");
            ci.setReturnValue(new Pack.Metadata(desc,
                PackCompatibility.COMPATIBLE,
                FeatureFlags.DEFAULT_FLAGS, List.of()));
        } catch (Exception ignored) {
            // Anything unexpected falls through to the vanilla codec path.
        }
    }
}
