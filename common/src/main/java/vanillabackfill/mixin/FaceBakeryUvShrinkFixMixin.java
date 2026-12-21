package vanillabackfill.mixin;

import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vanillabackfill.BackfillGuards;

/** MC-73186 (initial fix 25w44a) + MC-303702 (26.4: "Small gaps still
 *  appear in item models") + MC-307065 side-face optimisation: the vanilla
 *  texture-zooming bug.
 *
 *  1.21.1 FaceBakery.bakeQuad:
 *      float f = textureAtlasSprite.uvShrinkRatio();
 *      blockFaceUV.uvs[k] = Mth.lerp(f, uvs[k], centre);
 *  shrinks every model face's UVs to hide atlas bleeding, leaving the outer
 *  pixels unused so faces no longer meet flush: the pixel-sized gaps.
 *
 *  26.4 FaceBakery has no uvShrinkRatio anywhere; it packs UVs with
 *      materialInfo.sprite().getU(transformedU)
 *  i.e. the full 0..16 UV range, and its ItemModelGenerator builds one quad
 *  per row of solid pixels so side faces never cover a transparent pixel.
 *
 *  A->B on 1.21.1 natives: return 0.0F for uvShrinkRatio so the lerp keeps
 *  the original UVs (identical to 26.4's "no zoom"), using the native
 *  bakeQuad carrier instead of replacing the whole 26.4 model pipeline
 *  (which would require the new items/ definitions, UVPair packing and
 *  renderpearl backend, i.e. a giant incompatibility). 1.21.1's
 *  ItemModelGenerator already uses the span algorithm that skips
 *  transparent pixels, so MC-307065's side-face condition is already met.
 *
 *  Known side effect (same as 26.4 / Model Gap Fix): without zoom, atlas
 *  bleeding can show on some hardware. Guarded, so it is one toggle away. */
@Mixin(FaceBakery.class)
public class FaceBakeryUvShrinkFixMixin {
    @Redirect(
        method = "bakeQuad",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;uvShrinkRatio()F"))
    private float backfill$removeTextureZoom(TextureAtlasSprite sprite) {
        return BackfillGuards.active() ? 0.0F : sprite.uvShrinkRatio();
    }
}
