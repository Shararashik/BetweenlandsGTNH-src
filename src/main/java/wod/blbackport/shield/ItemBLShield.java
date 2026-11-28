package wod.blbackport.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import mods.battlegear2.api.IEnchantable;
import mods.battlegear2.api.ISheathed;
import mods.battlegear2.api.shield.IShield;
import mods.battlegear2.enchantments.BaseEnchantment;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * A Betweenlands 1.12 shield as a Battlegear 2 shield (IShield): blocks in the offhand in battle mode, like the BG2
 * shields. Stats (author, 2026-11-14): block time (BG2 stamina bar = 1 / (block time x 20) per tick), durability,
 * stamina used per point of blocked damage, enchantability; each better than its BG2 counterpart. Recovery, block
 * angle (60) and bash timer (10) as BG2; BG2's shield enchantments (shield usage, recover) work the same way.
 * The perks are in ShieldEvents / ShieldCharge / EntityLurkerSkinRaft. The 3D model is drawn by ShieldItemRenderer;
 * the item icon is the 1.12 particle texture (break particles).
 */
public class ItemBLShield extends Item implements IShield, ISheathed, IEnchantable {

    public enum Perk { NONE, FIRE, CHARGE, REFLECT, SPLASH, RAFT, LIVING }

    public final String name;
    public final Perk perk;
    private final float blockSeconds, damageDecay;
    private final int enchantability;
    private final ItemStack repair;

    public ItemBLShield(String name, Perk perk, float blockSeconds, int durability, float damageDecay, int enchantability, ItemStack repair) {
        this.name = name;
        this.perk = perk;
        this.blockSeconds = blockSeconds;
        this.damageDecay = damageDecay;
        this.enchantability = enchantability;
        this.repair = repair;
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + "." + name); // setUnlocalizedName
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":shields/" + name + "_particle"); // setTextureName
        this.setMaxDamage(durability); // setMaxDamage
        this.setMaxStackSize(1); // setMaxStackSize
        this.setCreativeTab(BLCreativeTabs.gears);
    }

    public float getBlockSeconds() {
        return this.blockSeconds;
    }

    @Override
    public float getDecayRate(ItemStack shield) {
        int use = mods.battlegear2.api.EnchantmentHelper.getEnchantmentLevel(BaseEnchantment.shieldUsage, shield);
        return 1.0F / (this.blockSeconds * 20.0F) * (1.0F - use * 0.1F);
    }

    @Override
    public float getRecoveryRate(ItemStack shield) {
        int recover = mods.battlegear2.api.EnchantmentHelper.getEnchantmentLevel(BaseEnchantment.shieldRecover, shield);
        return 0.01F * (1.0F + recover * 0.2F);
    }

    @Override
    public boolean canBlock(ItemStack shield, DamageSource source) {
        return !source.isUnblockable(); // isUnblockable
    }

    @Override
    public float getDamageDecayRate(ItemStack shield, float amount) {
        return this.damageDecay * amount;
    }

    @Override
    public float getBlockAngle(ItemStack shield) {
        return 60.0F;
    }

    @Override
    public int getBashTimer(ItemStack shield) {
        return 10;
    }

    @Override
    public void blockAnimation(EntityPlayer player, float dmg) {
        player.worldObj.playSoundAtEntity(player, "battlegear2:shield", 1.0F, 1.0F);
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
        return enchantment.type == EnumEnchantmentType.all; // type
    }

    @Override
    public net.minecraft.item.EnumRarity getRarity(ItemStack stack) { // getRarity
        return this.perk == Perk.LIVING ? net.minecraft.item.EnumRarity.rare : super.getRarity(stack);
    }

    @Override
    public int getItemEnchantability() { // getItemEnchantability
        return this.enchantability;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) { // getIsRepairable
        return repair != null && this.repair != null && repair.getItem() == this.repair.getItem()
                && (this.repair.getItemDamage() == 32767 || repair.getItemDamage() == this.repair.getItemDamage());
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) { // onItemRightClick
        if (this.perk == Perk.RAFT) return EntityLurkerSkinRaft.tryPlace(stack, world, player);
        return stack;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) { // registerIcons
        this.itemIcon = reg.registerIcon(this.getIconString()); // itemIcon, getIconString
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean advanced) { // addInformation
        list.add(EnumChatFormatting.DARK_GREEN + StatCollector.translateToLocalFormatted("tooltip.wodblbackport.shield.blockTime",
                String.format("%.2f", 1.0F / this.getDecayRate(stack) / 20.0F)));
        String key = null;
        switch (this.perk) {
            case FIRE: key = "octine"; break;
            case CHARGE: key = "syrmorite"; break;
            case REFLECT: key = "valonite"; break;
            case SPLASH: key = "dentrothyst"; break;
            case RAFT: key = "lurker"; break;
            case LIVING: key = "living"; break;
            default: break;
        }
        if (key != null) {
            for (String line : StatCollector.translateToLocal("tooltip.wodblbackport.shield." + key).split("\\\\n")) {
                list.add(EnumChatFormatting.GRAY + line);
            }
        }
    }
}
