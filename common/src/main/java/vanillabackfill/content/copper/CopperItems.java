package vanillabackfill.content.copper;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;

/** Cards copper_nugget / copper_tools / copper_armor / copper_horse_armor.
 *
 *  26.4 Items.java uses ToolMaterial.COPPER + Item.Properties.sword/shovel/
 *  pickaxe/axe/hoe and ArmorMaterials.COPPER + humanoidArmor/horseArmor.
 *  Those 26.4-only constructors are replaced by 1.21.1's native
 *  Tier-based tool classes and Holder<ArmorMaterial>-based armour classes;
 *  every numeric value is the exact 26.4 one (see CopperTier /
 *  CopperArmorMaterial). Constructors verified against 1.21.1 Items.java
 *  939-953 (tools), 1069-1079 (armour), 1590-1599 (horse armour). */
public final class CopperItems {
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static boolean registered;
    private CopperItems() {}

    public static synchronized void register() {
        if (registered) return;
        CopperSounds.register();
        CopperArmorMaterial.touch();

        put("copper_nugget", new Item(new Item.Properties()));

        put("copper_sword", new SwordItem(CopperTier.COPPER,
                new Item.Properties().attributes(SwordItem.createAttributes(CopperTier.COPPER, 3, -2.4F))));
        put("copper_shovel", new ShovelItem(CopperTier.COPPER,
                new Item.Properties().attributes(ShovelItem.createAttributes(CopperTier.COPPER, 1.5F, -3.0F))));
        put("copper_pickaxe", new PickaxeItem(CopperTier.COPPER,
                new Item.Properties().attributes(PickaxeItem.createAttributes(CopperTier.COPPER, 1.0F, -2.8F))));
        put("copper_axe", new AxeItem(CopperTier.COPPER,
                new Item.Properties().attributes(AxeItem.createAttributes(CopperTier.COPPER, 7.0F, -3.2F))));
        put("copper_hoe", new HoeItem(CopperTier.COPPER,
                new Item.Properties().attributes(HoeItem.createAttributes(CopperTier.COPPER, -1.0F, -2.0F))));

        put("copper_helmet", new ArmorItem(CopperArmorMaterial.COPPER, ArmorItem.Type.HELMET,
                new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(11))));
        put("copper_chestplate", new ArmorItem(CopperArmorMaterial.COPPER, ArmorItem.Type.CHESTPLATE,
                new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(11))));
        put("copper_leggings", new ArmorItem(CopperArmorMaterial.COPPER, ArmorItem.Type.LEGGINGS,
                new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(11))));
        put("copper_boots", new ArmorItem(CopperArmorMaterial.COPPER, ArmorItem.Type.BOOTS,
                new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(11))));

        put("copper_horse_armor", new AnimalArmorItem(CopperArmorMaterial.COPPER,
                AnimalArmorItem.BodyType.EQUESTRIAN, false, new Item.Properties().stacksTo(1)));

        // Card copper_golem: 26.4 Items.java:2197 registerSpawnEgg has no
        // Java colour constants (the 26.4 item model is generated with an
        // injected layer0 texture). 1.21.1's SpawnEggItem requires two int
        // colours for its BY_ID/tint helpers; the injected generated model
        // does not read them, so copper-ish placeholders carry no observable
        // difference (known_diffs).
        CopperEntityTypes.register();
        put("copper_golem_spawn_egg", new SpawnEggItem(CopperEntityTypes.COPPER_GOLEM,
                0xB87333, 0x4A2E14, new Item.Properties()));
        registered = true;
    }

    private static void put(String id, Item item) {
        ITEMS.put(id, Registry.register(BuiltInRegistries.ITEM,
                vanillabackfill.content.CopperAge.vanilla(id), item));
    }

    public static Item get(String id) {
        register();
        return ITEMS.get(id);
    }
}
