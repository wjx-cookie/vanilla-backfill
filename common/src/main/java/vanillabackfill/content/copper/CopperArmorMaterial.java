package vanillabackfill.content.copper;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** 1.21.1-native Holder<ArmorMaterial> carrying the exact 26.4
 *  ArmorMaterials.COPPER values (26.4 ArmorMaterials.java:12-14):
 *    durability multiplier 11,
 *    defense (boots 1, leggings 3, chestplate 4, helmet 2, body 4),
 *    enchantment 8, equip sound item.armor.equip_copper,
 *    toughness 0.0, knockbackResistance 0.0,
 *    repair ingredient copper_ingot, asset id copper.
 *
 *  1.21.1 ArmorMaterial is a record registered in
 *  BuiltInRegistries.ARMOR_MATERIAL (ArmorMaterials.java:112), and
 *  ArmorItem.Type.getDurability(multiplier) uses the SAME unit durabilities
 *  as 26.4 ArmorType (11/16/15/13/16), so durability is exact:
 *  helmet 121, chestplate 176, leggings 165, boots 143.
 *
 *  26.4 stores the equip sound and asset id inside the EQUIPPABLE component;
 *  1.21.1 stores them in the ArmorMaterial record (equipSound + layers).
 *  The 26.4 equipment/ textures are in a channel 1.21.1 does not read, so
 *  the copper armour's worn appearance remains a documented gap. */
public final class CopperArmorMaterial {
    public static final Holder<ArmorMaterial> COPPER = register();
    private CopperArmorMaterial() {}

    private static Holder<ArmorMaterial> register() {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, 1);
        defense.put(ArmorItem.Type.LEGGINGS, 3);
        defense.put(ArmorItem.Type.CHESTPLATE, 4);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.BODY, 4);
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL,
                vanillabackfill.content.CopperAge.vanilla("copper"),
                new ArmorMaterial(defense, 8,
                        BuiltInRegistries.SOUND_EVENT.wrapAsHolder(
                                vanillabackfill.content.copper.CopperSounds.get("item.armor.equip_copper")),
                        () -> Ingredient.of(Items.COPPER_INGOT),
                        List.of(new ArmorMaterial.Layer(
                                vanillabackfill.content.CopperAge.vanilla("copper"))),
                        0.0F, 0.0F));
    }

    /** Called from the ITEM registration window so the static holder is
     *  created after the sound event it depends on exists. */
    public static void touch() {}
}
