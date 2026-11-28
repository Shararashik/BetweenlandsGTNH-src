package wod.blbackport.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Music disc Deep Water Theme (3.9.6 record, the only one of the 15 that BL 1.7.10 does not have), stage 7. Plays
 * wodblbackport:records.deep_water_theme in any jukebox. Icon: the BL 1.7.10 Waterlogged disc recoloured blue. Found in
 * the Sludge Worm Dungeon chests (1 in 8) and the underwater ruins pots (1 in 25).
 */
public class ItemDeepWaterRecord extends ItemRecord {

    public ItemDeepWaterRecord() {
        super("deep_water_theme");
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".recordDeepWaterTheme");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":record_deep_water_theme");
        this.setCreativeTab(BLCreativeTabs.specials);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) { this.itemIcon = reg.registerIcon(this.getIconString()); } // registerIcons: own texture

    @Override
    @SideOnly(Side.CLIENT)
    public String getRecordNameLocal() { return StatCollector.translateToLocal("item.wodblbackport.recordDeepWaterTheme.desc"); } // getRecordNameLocal

    @Override
    public ResourceLocation getRecordResource(String name) {
        return new ResourceLocation(WoDBetweenlandsBackport.MODID + ":records.deep_water_theme");
    }

    /** Put the disc into a free slot of the container with chance 1 / n. */
    public static void maybeAdd(IInventory inv, Random rand, int n) {
        if (WoDBetweenlandsBackport.recordDeepWaterTheme == null || rand.nextInt(n) != 0) return;
        int size = inv.getSizeInventory(), slot = rand.nextInt(size);
        for (int k = 0; k < size; k++, slot = (slot + 1) % size) {
            if (inv.getStackInSlot(slot) == null) {
                inv.setInventorySlotContents(slot, new ItemStack(WoDBetweenlandsBackport.recordDeepWaterTheme));
                return;
            }
        }
    }
}
