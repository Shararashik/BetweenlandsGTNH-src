package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.terrain.BlockPeat;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 Smoldering Peat (BlockPeatSmouldering): peat on which a fire went out keeps smouldering (MixinBLPeatSmoulder on
 * the Betweenlands 1.7.10 peat). It stays a fire source like peat (fire on it burns for ever), smokes and crackles
 * (1.12: fire sound 1 in 24, 3..7 smoke puffs from the top). A fire on it again, or a hit on it with air above (1.12
 * onBlockClicked), makes it plain peat. Drops peat.
 */
public class BlockPeatSmouldering extends BlockPeat {

    public static Block smouldering;

    public BlockPeatSmouldering() {
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".peatSmouldering");
        this.setCreativeTab(null);
    }

    public static void register() {
        smouldering = cpw.mods.fml.common.registry.GameRegistry.registerBlock(new BlockPeatSmouldering(), "peatSmouldering");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/peat_smouldering");
    }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) { return Item.getItemFromBlock(BLBlockRegistry.peat); }

    @Override
    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition t, World w, int x, int y, int z) { return new ItemStack(BLBlockRegistry.peat); }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block changed) { // fire on it again: plain peat
        if (!w.isRemote && w.getBlock(x, y + 1, z).getMaterial() == Material.fire) w.setBlock(x, y, z, BLBlockRegistry.peat);
    }

    @Override
    public void onBlockClicked(World w, int x, int y, int z, EntityPlayer p) { // onBlockClicked: put out
        if (!w.isRemote && w.isAirBlock(x, y + 1, z)) w.setBlock(x, y, z, BLBlockRegistry.peat);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        if (r.nextInt(24) == 0) w.playSound(x + 0.5D, y + 0.5D, z + 0.5D, "fire.fire", 1.0F + r.nextFloat(), r.nextFloat() * 0.7F + 0.3F, false);
        if (w.isAirBlock(x, y + 1, z)) {
            int n = 3 + r.nextInt(5);
            for (int i = 0; i < n; i++) {
                w.spawnParticle("smoke", x + 0.5D + (r.nextFloat() - 0.5D) * 0.8D, y + 1.0D, z + 0.5D + (r.nextFloat() - 0.5D) * 0.8D, 0, 0.01D + r.nextFloat() * 0.02D, 0);
            }
        }
    }
}
