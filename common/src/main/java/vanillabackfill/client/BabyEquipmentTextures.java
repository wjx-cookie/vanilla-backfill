package vanillabackfill.client;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** Card baby_equipment_render: 26.4 ships nine baby-sized humanoid armour
 *  textures under assets/minecraft/textures/entity/equipment/humanoid_baby/
 *  (chainmail, copper, diamond, gold, iron, leather, leather_overlay,
 *  netherite, turtle_scute). 1.21.1 has no equipment-asset channel: its
 *  HumanoidArmorLayer resolves textures/models/armor/<material>_layer_<1|2>
 *  .png through ARMOR_TEXTURE_CACHE and scales the same biped model for
 *  babies. The nine exact 26.4 PNGs are injected verbatim and indexed here;
 *  the client-side switch itself is an explicit gap in known_diffs.md
 *  (no lookalike texture is substituted and no vanilla layer is replaced). */
public final class BabyEquipmentTextures {
    private BabyEquipmentTextures() {}

    /** Exact 1.21.1 field name audited as the native (non-equivalent)
     *  armour-texture carrier in HumanoidArmorLayer. */
    public static final String VANILLA_TEXTURE_CACHE_FIELD = "ARMOR_TEXTURE_CACHE";

    public static final List<String> TEXTURES = List.of(
        "textures/entity/equipment/humanoid_baby/chainmail.png",
        "textures/entity/equipment/humanoid_baby/copper.png",
        "textures/entity/equipment/humanoid_baby/diamond.png",
        "textures/entity/equipment/humanoid_baby/gold.png",
        "textures/entity/equipment/humanoid_baby/iron.png",
        "textures/entity/equipment/humanoid_baby/leather.png",
        "textures/entity/equipment/humanoid_baby/leather_overlay.png",
        "textures/entity/equipment/humanoid_baby/netherite.png",
        "textures/entity/equipment/humanoid_baby/turtle_scute.png");

    /** 1.21.1 ArmorMaterials names -> the exact 26.4 baby texture. */
    public static ResourceLocation baby(String material) {
        return ResourceLocation.withDefaultNamespace(
                "textures/entity/equipment/humanoid_baby/" + material + ".png");
    }

    public static boolean isBabyEquipmentTarget(LivingEntity entity) {
        return entity.isBaby();
    }
}
