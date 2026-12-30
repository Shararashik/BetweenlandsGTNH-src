package wod.blbackport.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * A Betweenlands 1.12 shield, the part that does not depend on the offhand mod: ItemBLShieldBG2 blocks in the battle mode
 * of Battlegear 2, ItemBLShieldBackhand with the use key in either hand (Backhand). Stats (author, 2026-11-14): block time
 * (stamina 1 / (block time x 20) per tick), durability, stamina used per point of blocked damage, enchantability.
 * The perks are in ShieldEvents / ShieldCharge / EntityLurkerSkinRaft. The 3D model is drawn by ShieldItemRenderer;
 * the item icon is the 1.12 particle texture (break particles).
 */
public class ItemBLShield extends Item {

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

    /** Stamina (0..1) used per tick of blocking. */
    public float getDecayRate(ItemStack shield) {
        return 1.0F / (this.blockSeconds * 20.0F);
    }

    /** Stamina back per tick while not blocking (Battlegear 2 shields: 0.01). */
    public float getRecoveryRate(ItemStack shield) {
        return 0.01F;
    }

    public boolean canBlock(ItemStack shield, DamageSource source) {
        return !source.isUnblockable();
    }

    /** Stamina used by a blocked hit. */
    public float getDamageDecayRate(ItemStack shield, float amount) {
        return this.damageDecay * amount;
    }

    /** Degrees to each side of the look. */
    public float getBlockAngle(ItemStack shield) {
        return 60.0F;
    }

    public void blockAnimation(EntityPlayer player, float dmg) {
        BLShields.playBlockSound(player, new ItemStack(this), 1.0F);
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
