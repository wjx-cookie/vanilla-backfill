package vanillabackfill.mixin;

import java.util.Set;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Card posteffect, client rendering wiring. 26.4's five post_effect ids are
 *  minecraft:blur / creeper / entity_outline / invert / spider; 1.21.1's
 *  GameRenderer.loadEffect(ResourceLocation) reads
 *  shaders/post/<id>.json from the id's namespace. The inject_assets.py
 *  post_effect lowering writes the exact 26.4 definitions into the additive
 *  assets/backfill/shaders/post/ namespace (vanilla minecraft table
 *  untouched), so this one-argument redirect makes 26.4 ids resolve to the
 *  real 1.21.1 PostChain files. No shader or engine class is replaced. */
@Mixin(GameRenderer.class)
public class GameRendererPostEffectMixin {
    private static final Set<String> BACKFILL_EFFECTS = Set.of(
        "blur", "creeper", "entity_outline", "invert", "spider");

    @ModifyVariable(method = "loadEffect", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation backfill$lowerPostEffect(ResourceLocation id) {
        if (id != null && "minecraft".equals(id.getNamespace())
                && BACKFILL_EFFECTS.contains(id.getPath())) {
            return ResourceLocation.fromNamespaceAndPath("backfill", id.getPath());
        }
        return id;
    }
}
