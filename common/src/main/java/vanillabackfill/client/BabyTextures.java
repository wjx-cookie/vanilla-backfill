package vanillabackfill.client;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import vanillabackfill.BackfillGuards;

/**
 * Card baby_aquatic_mobs. 26.4 gives aquatic mobs dedicated baby models AND
 * baby textures (checked against 26.4 SquidRenderer / AdultAndBabyModelPair
 * and the asset tree); 1.21.1 scales the adult model via EntityModel.young.
 * The normal mod-side carrier here is: inject the 26.4 baby textures into the
 * jar's vanilla namespace, and switch getTextureLocation on the client through
 * guarded client-only mixins. The 1.21.1 model geometry stays untouched, so
 * collision boxes, behaviour and drops are unchanged as the card requires.
 */
public final class BabyTextures {
    private BabyTextures() {}

    private static ResourceLocation of(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }

    public static final ResourceLocation SQUID = of("textures/entity/squid/squid_baby.png");
    public static final ResourceLocation GLOW_SQUID = of("textures/entity/squid/glow_squid_baby.png");
    public static final ResourceLocation DOLPHIN = of("textures/entity/dolphin/dolphin_baby.png");
    public static final ResourceLocation TURTLE = of("textures/entity/turtle/turtle_baby.png");
    public static final ResourceLocation DROWNED = of("textures/entity/zombie/drowned_baby.png");
    public static final ResourceLocation DROWNED_OUTER = of("textures/entity/zombie/drowned_outer_layer_baby.png");
    /** Card sheep_biome_tinting: 26.4 SheepRenderer.getTextureLocation(state)
     *  uses a dedicated baby texture; 1.21.1 uses the adult one scaled. */
    public static final ResourceLocation SHEEP_BABY = of("textures/entity/sheep/sheep_baby.png");

    /** 26.4 axolotl_<variant>_baby.png for all five variants. */
    public static final Map<Integer, ResourceLocation> AXOLOTL = Map.of(
            0, of("textures/entity/axolotl/axolotl_lucy_baby.png"),
            1, of("textures/entity/axolotl/axolotl_wild_baby.png"),
            2, of("textures/entity/axolotl/axolotl_gold_baby.png"),
            3, of("textures/entity/axolotl/axolotl_cyan_baby.png"),
            4, of("textures/entity/axolotl/axolotl_blue_baby.png"));

    public static ResourceLocation axolotl(int variantId) {
        return AXOLOTL.getOrDefault(variantId, AXOLOTL.get(0));
    }

    /** Master gate plus the client-only visual gate. */
    public static boolean active() {
        return BackfillGuards.clientVisuals();
    }
}
