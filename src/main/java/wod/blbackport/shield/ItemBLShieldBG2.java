package wod.blbackport.shield;

import mods.battlegear2.api.IEnchantable;
import mods.battlegear2.api.ISheathed;
import mods.battlegear2.api.shield.IShield;
import mods.battlegear2.enchantments.BaseEnchantment;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * The shield with Battlegear 2 (IShield): blocks in the offhand in battle mode, like the BG2 shields; recovery, block angle
 * and bash timer (10) as BG2, BG2's shield enchantments (shield usage, recover) work the same way. Only loaded with BG2.
 */
public class ItemBLShieldBG2 extends ItemBLShield implements IShield, ISheathed, IEnchantable {

    public ItemBLShieldBG2(String name, Perk perk, float blockSeconds, int durability, float damageDecay, int enchantability, ItemStack repair) {
        super(name, perk, blockSeconds, durability, damageDecay, enchantability, repair);
    }

    @Override
    public float getDecayRate(ItemStack shield) {
        int use = mods.battlegear2.api.EnchantmentHelper.getEnchantmentLevel(BaseEnchantment.shieldUsage, shield);
        return super.getDecayRate(shield) * (1.0F - use * 0.1F);
    }

    @Override
    public float getRecoveryRate(ItemStack shield) {
        int recover = mods.battlegear2.api.EnchantmentHelper.getEnchantmentLevel(BaseEnchantment.shieldRecover, shield);
        return super.getRecoveryRate(shield) * (1.0F + recover * 0.2F);
    }

    @Override
    public boolean canBlock(ItemStack shield, DamageSource source) {
        return super.canBlock(shield, source);
    }

    @Override
    public float getDamageDecayRate(ItemStack shield, float amount) {
        return super.getDamageDecayRate(shield, amount);
    }

    @Override
    public float getBlockAngle(ItemStack shield) {
        return super.getBlockAngle(shield);
    }

    @Override
    public int getBashTimer(ItemStack shield) {
        return 10;
    }

    @Override
    public void blockAnimation(EntityPlayer player, float dmg) {
        super.blockAnimation(player, dmg);
    }

    @Override
    public float getDamageReduction(ItemStack shield, DamageSource source) {
        return 0.0F;
    }

    @Override
    public boolean sheatheOnBack(ItemStack item) {
        return true;
    }

    @Override
    public boolean isEnchantable(Enchantment enchantment, ItemStack stack) {
        return enchantment.type == EnumEnchantmentType.all;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (this.perk == Perk.RAFT) EntityLurkerSkinRaft.tryPlace(stack, world, player);
        return stack;
    }
}
