package wod.blbackport.compat;

import java.util.List;
import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import wod.blbackport.block.BlockMothHouse;

/**
 * WAILA lines for the moth house (author's request): grubs, silk thread (of the most the grubs give), lanterns nearby
 * (speed), and what it is doing (time to the next thread, finished, no grubs). The data come fresh from the server
 * (getNBTData = the tile's NBT). Registered by IMC only when Waila is loaded (WoDBetweenlandsBackport.init).
 */
public class WailaMothHouse implements IWailaDataProvider {

    public static void register(IWailaRegistrar reg) {
        WailaMothHouse p = new WailaMothHouse();
        reg.registerBodyProvider(p, BlockMothHouse.class);
        reg.registerNBTProvider(p, BlockMothHouse.class);
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor acc, IWailaConfigHandler cfg) { return null; }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor acc, IWailaConfigHandler cfg) { return tip; }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor acc, IWailaConfigHandler cfg) {
        NBTTagCompound n = acc.getNBTData();
        if (n == null || !n.hasKey("ProductionTime")) return tip;
        int grubs = n.hasKey("Grubs") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Grubs")).stackSize : 0;
        int silk = n.hasKey("Silk") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Silk")).stackSize : 0;
        int lanterns = n.getInteger("Lanterns");
        int max = Math.min(BlockMothHouse.MAX_GRUBS, grubs) * BlockMothHouse.MAX_SILK_PER_GRUB;
        tip.add(StatCollector.translateToLocalFormatted("waila.wodblbackport.mothHouse.grubs", grubs, BlockMothHouse.MAX_GRUBS));
        tip.add(StatCollector.translateToLocalFormatted("waila.wodblbackport.mothHouse.silk", silk, max));
        tip.add(StatCollector.translateToLocalFormatted("waila.wodblbackport.mothHouse.lanterns", lanterns, 3, Math.round((0.1F + 0.9F * lanterns / 3.0F) * 100.0F) / 10.0F));
        if (grubs == 0) {
            tip.add(StatCollector.translateToLocal("waila.wodblbackport.mothHouse.noGrubs"));
        } else if (silk >= max) {
            tip.add(StatCollector.translateToLocal("waila.wodblbackport.mothHouse.finished"));
        } else if (n.getBoolean("Working")) {
            int s = Math.max(0, n.getInteger("ProductionTime")) / 20;
            tip.add(StatCollector.translateToLocalFormatted("waila.wodblbackport.mothHouse.next", s / 60, String.format("%02d", s % 60)));
        }
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor acc, IWailaConfigHandler cfg) { return tip; }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y, int z) {
        if (te != null) te.writeToNBT(tag);
        return tag;
    }
}
