package vanillabackfill.content.copper;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** 1.21.1 Tier carrying the exact 26.4 ToolMaterial.COPPER values.
 *
 *  26.4 ToolMaterial.java:23 =
 *    new ToolMaterial(BlockTags.INCORRECT_FOR_COPPER_TOOL, 190, 5.0F, 1.0F,
 *                     13, ItemTags.COPPER_TOOL_MATERIALS)
 *  (incorrectBlocksForDrops, durability, speed, attackDamageBonus,
 *   enchantmentValue, repairItems).
 *
 *  1.21.1 Tier.java (9-24) exposes precisely these six values plus
 *  createToolProperties(). The repair tag contains only
 *  minecraft:copper_ingot (26.4 copper_tool_materials.json), so
 *  Ingredient.of(Items.COPPER_INGOT) is the exact repair ingredient. */
public final class CopperTier implements Tier {
    public static final CopperTier COPPER = new CopperTier();

    /** 26.4 BlockTags.INCORRECT_FOR_COPPER_TOOL; injected verbatim as a
     *  data/minecraft/tags/block/incorrect_for_copper_tool.json tag. */
    public static final TagKey<Block> INCORRECT_FOR_COPPER_TOOL = TagKey.create(
            Registries.BLOCK, vanillabackfill.content.CopperAge.vanilla("incorrect_for_copper_tool"));

    private CopperTier() {}

    @Override public int getUses() { return 190; }
    @Override public float getSpeed() { return 5.0F; }
    @Override public float getAttackDamageBonus() { return 1.0F; }
    @Override public TagKey<Block> getIncorrectBlocksForDrops() { return INCORRECT_FOR_COPPER_TOOL; }
    @Override public int getEnchantmentValue() { return 13; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Items.COPPER_INGOT); }
}
