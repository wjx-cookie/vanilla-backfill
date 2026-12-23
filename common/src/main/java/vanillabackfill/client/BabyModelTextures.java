package vanillabackfill.client;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Card baby_mob_models: 26.4 ships dedicated baby textures for ~30 mob
 *  families; 1.21.1 scales the adult model via EntityModel.young but reads
 *  the adult texture from getTextureLocation. The native carrier is the
 *  1.21.1 renderer's getTextureLocation hook (same guarded pattern as
 *  baby_aquatic_mobs), plus the freshly injected 26.4 baby PNGs.
 *
 *  Every entry here has a corresponding adult PNG in the pinned 1.21.1
 *  asset list, so switching the texture cannot introduce a missing model. */
public final class BabyModelTextures {
    private BabyModelTextures() {}

    /** 26.4 baby PNGs whose adult texture exists in 1.21.1 (exact bytes
     *  injected by inject_assets.py). */
    public static final List<String> TEXTURES = List.of(
        "textures/entity/bear/polarbear_baby.png",
        "textures/entity/bee/bee_angry_baby.png",
        "textures/entity/bee/bee_angry_nectar_baby.png",
        "textures/entity/bee/bee_baby.png",
        "textures/entity/bee/bee_nectar_baby.png",
        "textures/entity/camel/camel_baby.png",
        "textures/entity/cat/cat_collar_baby.png",
        "textures/entity/cat/ocelot_baby.png",
        "textures/entity/fox/fox_baby.png",
        "textures/entity/fox/fox_sleep_baby.png",
        "textures/entity/goat/goat_baby.png",
        "textures/entity/hoglin/hoglin_baby.png",
        "textures/entity/hoglin/zoglin_baby.png",
        "textures/entity/horse/donkey_baby.png",
        "textures/entity/horse/horse_black_baby.png",
        "textures/entity/horse/horse_brown_baby.png",
        "textures/entity/horse/horse_chestnut_baby.png",
        "textures/entity/horse/horse_creamy_baby.png",
        "textures/entity/horse/horse_darkbrown_baby.png",
        "textures/entity/horse/horse_gray_baby.png",
        "textures/entity/horse/horse_markings_blackdots_baby.png",
        "textures/entity/horse/horse_markings_white_baby.png",
        "textures/entity/horse/horse_markings_whitedots_baby.png",
        "textures/entity/horse/horse_markings_whitefield_baby.png",
        "textures/entity/horse/horse_skeleton_baby.png",
        "textures/entity/horse/horse_white_baby.png",
        "textures/entity/horse/horse_zombie_baby.png",
        "textures/entity/horse/mule_baby.png",
        "textures/entity/panda/aggressive_panda_baby.png",
        "textures/entity/panda/brown_panda_baby.png",
        "textures/entity/panda/lazy_panda_baby.png",
        "textures/entity/panda/panda_baby.png",
        "textures/entity/panda/playful_panda_baby.png",
        "textures/entity/panda/weak_panda_baby.png",
        "textures/entity/panda/worried_panda_baby.png",
        "textures/entity/piglin/piglin_baby.png",
        "textures/entity/piglin/zombified_piglin_baby.png",
        "textures/entity/strider/strider_baby.png",
        "textures/entity/strider/strider_cold_baby.png",
        "textures/entity/villager/villager_baby.png",
        "textures/entity/wolf/wolf_angry_baby.png",
        "textures/entity/wolf/wolf_ashen_angry_baby.png",
        "textures/entity/wolf/wolf_ashen_baby.png",
        "textures/entity/wolf/wolf_ashen_tame_baby.png",
        "textures/entity/wolf/wolf_baby.png",
        "textures/entity/wolf/wolf_black_angry_baby.png",
        "textures/entity/wolf/wolf_black_baby.png",
        "textures/entity/wolf/wolf_black_tame_baby.png",
        "textures/entity/wolf/wolf_chestnut_angry_baby.png",
        "textures/entity/wolf/wolf_chestnut_baby.png",
        "textures/entity/wolf/wolf_chestnut_tame_baby.png",
        "textures/entity/wolf/wolf_collar_baby.png",
        "textures/entity/wolf/wolf_rusty_angry_baby.png",
        "textures/entity/wolf/wolf_rusty_baby.png",
        "textures/entity/wolf/wolf_rusty_tame_baby.png",
        "textures/entity/wolf/wolf_snowy_angry_baby.png",
        "textures/entity/wolf/wolf_snowy_baby.png",
        "textures/entity/wolf/wolf_snowy_tame_baby.png",
        "textures/entity/wolf/wolf_spotted_angry_baby.png",
        "textures/entity/wolf/wolf_spotted_baby.png",
        "textures/entity/wolf/wolf_spotted_tame_baby.png",
        "textures/entity/wolf/wolf_striped_angry_baby.png",
        "textures/entity/wolf/wolf_striped_baby.png",
        "textures/entity/wolf/wolf_striped_tame_baby.png",
        "textures/entity/wolf/wolf_tame_baby.png",
        "textures/entity/wolf/wolf_woods_angry_baby.png",
        "textures/entity/wolf/wolf_woods_baby.png",
        "textures/entity/wolf/wolf_woods_tame_baby.png",
        "textures/entity/zombie/husk_baby.png",
        "textures/entity/zombie/zombie_baby.png",
        "textures/entity/zombie_villager/zombie_villager_baby.png"
    );

    /** Representatives wired to 1.21.1 renderer mixins in this card. */
    public static ResourceLocation of(String path) {
        return ResourceLocation.withDefaultNamespace(path);
    }
}
