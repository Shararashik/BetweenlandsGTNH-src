package wod.blbackport.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.dungeon.EntityTinyWormEggSac;

/**
 * 1.12 SLUDGE_WORM_EGG_SAC (ItemMob with the Tiny Worm Egg Sac, stack 16; 1/3 drop of the spawner hole): right click on a
 * block places a hostile egg sac on that side (it bursts into Tiny Sludge Worms when a player comes close). The worm
 * arrows and the brew that use it in 1.12 are not ported.
 */
public class ItemSludgeWormEggSac extends Item {

    public ItemSludgeWormEggSac() {
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".sludgeWormEggSac");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":sludge_worm_egg_sac");
        this.setMaxStackSize(16);
        this.setCreativeTab(BLCreativeTabs.items);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz) { // onItemUse
        if (w.isRemote) return true;
        int[][] d = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        x += d[side][0];
        y += d[side][1];
        z += d[side][2];
        EntityTinyWormEggSac sac = new EntityTinyWormEggSac(w);
        sac.setLocationAndAngles(x + 0.5D, y, z + 0.5D, p.rotationYaw, 0.0F);
        if (!w.getCollidingBoundingBoxes(sac, sac.boundingBox).isEmpty() || w.isAnyLiquid(sac.boundingBox)) return false;
        w.spawnEntityInWorld(sac);
        if (!p.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }
}
