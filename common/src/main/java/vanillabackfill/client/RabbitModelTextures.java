package vanillabackfill.client;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Rabbit;

/** Card rabbit_model: 26.4 reworks the rabbit model/texture set with a
 *  dedicated baby texture per variant (assets/minecraft/textures/entity/rabbit/
 *  rabbit_<variant>_baby.png, 8 files). 1.21.1's RabbitRenderer.getTextureLocation
 *  reads only the adult texture and scales the model via EntityModel.young,
 *  so the native carrier is that renderer hook plus the injected 26.4 PNGs.
 *  Variant names are 1.21.1 Rabbit.Variant.getSerializedName() values, with
 *  the 26.4-only "caerbannog" (= 1.21.1 EVIL) and "toast" (= named Toast)
 *  aliases. */
public final class RabbitModelTextures {
    private RabbitModelTextures() {}

    public static final List<String> TEXTURES = List.of(
        "textures/entity/rabbit/rabbit_black_baby.png",
        "textures/entity/rabbit/rabbit_brown_baby.png",
        "textures/entity/rabbit/rabbit_caerbannog_baby.png",
        "textures/entity/rabbit/rabbit_gold_baby.png",
        "textures/entity/rabbit/rabbit_salt_baby.png",
        "textures/entity/rabbit/rabbit_toast_baby.png",
        "textures/entity/rabbit/rabbit_white_baby.png",
        "textures/entity/rabbit/rabbit_white_splotched_baby.png");

    public static ResourceLocation baby(Rabbit rabbit) {
        String name = rabbit.getVariant().getSerializedName();
        if (name.equals("evil")) name = "caerbannog";
        if (rabbit.hasCustomName() && rabbit.getName().getString().equals("Toast")) {
            name = "toast";
        }
        return ResourceLocation.withDefaultNamespace(
                "textures/entity/rabbit/rabbit_" + name + "_baby.png");
    }
}
