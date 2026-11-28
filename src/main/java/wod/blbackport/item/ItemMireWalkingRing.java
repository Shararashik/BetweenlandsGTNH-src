package wod.blbackport.item;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.entities.properties.list.equipment.EnumEquipmentCategory;
import thebetweenlands.entities.properties.list.equipment.Equipment;
import thebetweenlands.entities.properties.list.equipment.EquipmentInventory;
import thebetweenlands.items.loot.ItemRing;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Ring of Mire Walking (0.94, author's design, the Sludge Menace loot): a Betweenlands 1.7.10 ring (worn in the ring slot
 * like the Ring of Flight, repaired with experience by right click). While it has power: mud carries its wearer as rubber
 * boots do, peat and silt no longer slow him (MixinBLMireWalking). Other mods can ask isWorn and drain (WoDCompat uses it
 * for the More Fun Quicksand Mod sinking blocks). 1000 power; 1 is used every second (as BL rings) of walking on mud, peat or silt or of
 * being held by such a block.
 */
public class ItemMireWalkingRing extends ItemRing {

    public static final int MAX_POWER = 1000;

    public ItemMireWalkingRing() {
        this.setMaxDamage(MAX_POWER); // setMaxDamage
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".ringOfMireWalking");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":ring_of_mire_walking");
        this.setCreativeTab(BLCreativeTabs.gears);
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) { // addInformation
        list.add(StatCollector.translateToLocal("tooltip.wodblbackport.ringOfMireWalking"));
        list.add(StatCollector.translateToLocal("tooltip.wodblbackport.ringOfMireWalking.power") + " " + (stack.getMaxDamage() - stack.getItemDamage()) + " / " + stack.getMaxDamage());
    }

    /** Ring power is used only while it helps (ItemRing drains every second regardless). */
    @Override
    public void onEquipmentTick(ItemStack stack, Entity entity) {
        if (entity.worldObj.isRemote || !(entity instanceof EntityPlayer) || entity.ticksExisted % 20 != 0) return;
        int x = MathHelper.floor_double(entity.posX), y = MathHelper.floor_double(entity.boundingBox.minY), z = MathHelper.floor_double(entity.posZ);
        if (isMire(entity.worldObj.getBlock(x, y, z)) || isMire(entity.worldObj.getBlock(x, y - 1, z))) this.drainPower(stack, entity);
    }

    private static boolean isMire(Block b) {
        return b == BLBlockRegistry.mud || b == BLBlockRegistry.peat || b == BLBlockRegistry.silt;
    }

    /** The ring the player wears, if it has power left; else null. */
    public static ItemStack wornRing(Entity e) {
        if (!(e instanceof EntityPlayer) || WoDBetweenlandsBackport.ringOfMireWalking == null) return null;
        EquipmentInventory inv = EquipmentInventory.getEquipmentInventory(e);
        if (inv == null) return null;
        for (Equipment eq : inv.getEquipment(EnumEquipmentCategory.RING)) {
            if (eq.item != null && eq.item.getItem() == WoDBetweenlandsBackport.ringOfMireWalking
                    && ((ItemRing) eq.item.getItem()).isActive(eq.item)) return eq.item;
        }
        return null;
    }

    /** For other mods (WoDCompat, by reflection): does the player wear a ring with power. */
    public static boolean isWorn(EntityPlayer p) {
        return wornRing(p) != null;
    }

    /** For other mods: use one point of power (call once a second while the ring helps). */
    public static void drain(EntityPlayer p) {
        ItemStack s = wornRing(p);
        if (s != null && !p.worldObj.isRemote) ((ItemRing) s.getItem()).drainPower(s, p);
    }
}
