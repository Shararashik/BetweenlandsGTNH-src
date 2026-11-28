package wod.blbackport.item;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLMaterial;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * The ancient battle axe of the Barrishee lair chest (0.83, the author asked: a plain 1.7.10 weapon modelled on the
 * Battlegear 2 diamond waraxe, but better; the 1.12 greataxe mechanics are gone). Valonite material (BL 1.7.10: 2500
 * uses, efficiency 8), rare. Diamond waraxe of BG2: damage +5, armour penetration 4, 3122 uses, one-handed and
 * dual-wieldable, harvests logs. This axe: damage +6, 5000 uses, harvests logs and cuts wood at efficiency 8 (a diamond
 * axe's speed), repaired with valonite shards on an anvil. With BG2 the subclass ItemAncientBattleAxeBG2 adds the
 * waraxe behaviour (one-handed, offhand, armour penetration 5).
 */
public class ItemAncientBattleAxe extends ItemSword {

    public static final float DAMAGE = 6.0F;

    public ItemAncientBattleAxe() {
        super(BLMaterial.toolValonite);
        this.setMaxDamage(BLMaterial.toolValonite.getMaxUses() * 2); // setMaxDamage: 5000
        this.setHarvestLevel("axe", 3);
        this.setCreativeTab(BLCreativeTabs.gears);
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".ancientBattleAxe");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":ancient_battle_axe");
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public Multimap getItemAttributeModifiers() { // getItemAttributeModifiers
        Multimap map = HashMultimap.create();
        map.put(SharedMonsterAttributes.attackDamage.getAttributeUnlocalizedName(), new AttributeModifier(field_111210_e, "Weapon modifier", DAMAGE, 0));
        return map;
    }

    @Override
    public boolean func_150897_b(Block block) { // canHarvestBlock
        return block instanceof BlockLog || super.func_150897_b(block);
    }

    @Override
    public float func_150893_a(ItemStack stack, Block block) { // getDigSpeed (getStrVsBlock)
        if (block.getMaterial() == Material.wood || block instanceof BlockLog) return BLMaterial.toolValonite.getEfficiencyOnProperMaterial();
        return super.func_150893_a(stack, block);
    }

    @Override
    public boolean getIsRepairable(ItemStack stack, ItemStack repair) { // getIsRepairable
        return repair != null && repair.getItem() instanceof ItemGeneric
                && repair.getItemDamage() == ItemGeneric.EnumItemGeneric.VALONITE_SHARD.ordinal();
    }
}
