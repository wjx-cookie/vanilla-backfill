package vanillabackfill;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.ItemLike;

/**
 * 26.4 core/dispenser behaviour names folded onto the 1.21.1 existing
 * DispenserBlock behaviour table (DispenseBehaviorIds.txt, DispenseBehaviorTypes.txt).
 *
 * Nothing removes or replaces an entry of DISPENSER_REGISTRY. bind() is called
 * only for items this mod adds, so the vanilla A path stays byte-for-byte.
 */
public final class DispenseBehaviorCatalog {

    private static final Map<String, String> BEHAVIORS = new LinkedHashMap<>();

    private DispenseBehaviorCatalog() {}

    static {
        BEHAVIORS.put("brush_armadillo", "刷犰狳掉落物");
        BEHAVIORS.put("charge_respawn_anchor", "给重生锚充能");
        BEHAVIORS.put("convert_to_mud", "水瓶把泥土变成泥");
        BEHAVIORS.put("drop_item", "按默认散布精度丢出一个物品");
        BEHAVIORS.put("empty_bucket", "倒空桶并留桶");
        BEHAVIORS.put("equip_chest", "给可装箱生物装箱");
        BEHAVIORS.put("equip", "给可装备实体穿戴");
        BEHAVIORS.put("equip_sulfur_cube", "给硫方怪装备");
        BEHAVIORS.put("fill_bottle", "装瓶");
        BEHAVIORS.put("fill_bucket", "装桶");
        BEHAVIORS.put("grow_plant", "骨粉催长");
        BEHAVIORS.put("ignite", "点火");
        BEHAVIORS.put("insert_into_container", "插入容器");
        BEHAVIORS.put("place_armor_stand", "放置盔甲架");
        BEHAVIORS.put("place_block", "放置方块");
        BEHAVIORS.put("place_boat", "放置船");
        BEHAVIORS.put("place_minecart", "放置矿车");
        BEHAVIORS.put("shear", "剪羊毛类");
        BEHAVIORS.put("shoot_projectile", "发射抛射物");
        BEHAVIORS.put("spawn_golem_from_carved_pumpkin", "雕刻南瓜生成傀儡");
        BEHAVIORS.put("spawn_mob", "生成生物");
        BEHAVIORS.put("spawn_tnt", "生成点燃的 TNT");
        BEHAVIORS.put("spawn_wither_from_wither_skeleton_skull", "凋灵骷髅头生成凋灵");
        BEHAVIORS.put("transform_block", "转化方块");
        BEHAVIORS.put("glowstone_charge", "荧石充能类");
        BEHAVIORS.put("tipped_arrow", "药箭");
    }

    /** Install performs no registry mutation; content calls bind() explicitly. */
    public static void install() {}

    public static Set<String> names() {
        return BEHAVIORS.keySet();
    }

    public static int count() {
        return BEHAVIORS.size();
    }

    public static String description(String name) {
        return BEHAVIORS.get(name);
    }

    /**
     * DropItemDispenseBehavior semantics: the 1.21.1 default behaviour already
     * splits one item, spawns it with accuracy 6 and plays sound/animation.
     * Other names share this shell until their own content unit lands; the
     * per-unit execute() body is taken from the corresponding .txt.
     */
    public static boolean bind(ItemLike item, String behaviorName) {
        if (item == null || !BEHAVIORS.containsKey(behaviorName)) {
            return false;
        }
        DispenserBlock.registerBehavior(item, new DefaultDispenseItemBehavior());
        return true;
    }
}
