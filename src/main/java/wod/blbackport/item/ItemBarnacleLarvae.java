package wod.blbackport.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockBarnacle;

/**
 * 1.12 Barnacle Larvae (the item block of BARNACLE_1_2): used on a solid face under swamp water it starts a barnacle
 * cluster (stage 1) attached to that face. A plain item here, so the inventory icon is the 1.12 larvae texture.
 */
public class ItemBarnacleLarvae extends Item {

    public ItemBarnacleLarvae() {
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".barnacleLarvae");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":barnacle_larvae");
        this.setCreativeTab(BLCreativeTabs.items);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
                                float hx, float hy, float hz) { // onItemUse
        ForgeDirection d = ForgeDirection.getOrientation(side);
        int px = x + d.offsetX, py = y + d.offsetY, pz = z + d.offsetZ;
        if (world.getBlock(px, py, pz) != BLBlockRegistry.swampWater || world.getBlockMetadata(px, py, pz) != 0) return false;
        int attach = d.getOpposite().ordinal();
        if (!player.canPlayerEdit(px, py, pz, side, stack) || !BlockBarnacle.canAttach(world, px, py, pz, attach)) return false;
        if (world.isRemote) return true;
        if (world.setBlock(px, py, pz, WoDBetweenlandsBackport.barnacle, attach, 3)) {
            world.playSoundEffect(px + 0.5, py + 0.5, pz + 0.5, "dig.stone", 0.6F, 1.2F);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
