package wod.blbackport.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.EnumHelper;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 3.9.6 ItemSilkMask (Item3DArmor, head): the 1.12 "decorative" material (no armour, durability factor 6,
 * not enchantable), rare, BL specials tab, the 1.12 3D model on the head (ModelSilkMask). A gas filter: while worn the
 * submod's gas clouds do nothing to the wearer (Splodeshroom and chiromaw droppings: 1.12 checks the mask for the
 * Splodeshroom and the spore jet gas; the spore jet is not ported). Other mods can ask isWorn (WoDCompat uses it for the
 * EnviroMine and Mariculture gases).
 */
public class ItemSilkMask extends ItemArmor {

    // 1.12 BLMaterialRegistry.ARMOR_DECORATIVE: durability 6, armour {0, 0, 0, 0}, enchantability 0
    public static final ArmorMaterial MATERIAL = EnumHelper.addArmorMaterial("WODBL_DECORATIVE", 6, new int[]{0, 0, 0, 0}, 0);

    @SideOnly(Side.CLIENT)
    private ModelBiped model;

    public ItemSilkMask() {
        super(MATERIAL, 2, 0);
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".silkMask");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":silk/silk_mask");
        this.setCreativeTab(thebetweenlands.creativetabs.BLCreativeTabs.specials);
    }

    /** For the submod and other mods (WoDCompat, by reflection): does the entity wear the silk mask. */
    public static boolean isWorn(Entity e) {
        if (!(e instanceof EntityLivingBase) || wod.blbackport.content.Silk.silkMask == null) return false;
        ItemStack head = ((EntityLivingBase) e).getEquipmentInSlot(4); // getEquipmentInSlot(4) = helmet
        return head != null && head.getItem() == wod.blbackport.content.Silk.silkMask;
    }

    /** For reflection callers that only know EntityPlayer. */
    public static boolean isWornBy(EntityPlayer p) { return isWorn(p); }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    public boolean getIsRepairable(ItemStack a, ItemStack b) { // getIsRepairable: silk thread
        return b != null && b.getItem() == wod.blbackport.content.Silk.silkThread;
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) { // addInformation
        list.add(StatCollector.translateToLocal("tooltip.wodblbackport.silkMask"));
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return WoDBetweenlandsBackport.MODID + ":textures/armor/silk_mask.png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ModelBiped getArmorModel(EntityLivingBase entity, ItemStack stack, int slot) {
        if (this.model == null) this.model = new wod.blbackport.client.model.ModelSilkMask();
        return this.model;
    }
}
