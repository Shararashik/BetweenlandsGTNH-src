package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.Item;
import net.minecraft.util.IIcon;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.entities.mobs.EntityTermite;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockSpreadingRottenLog (BlockSpreadingDeath): rotten bark that eats the spirit tree after its large face is
 * killed (the face places it, ported with the face). Random tick: if active (meta 0) and 1 in 4, 16 tries at +-1 (then
 * 16 at +-2 if none worked) turn spirit tree logs into spreading rot; then 1 in 6 it becomes inactive (meta 1) for good.
 * Looks like and drops the BL 1.7.10 rotten weedwood bark; on breaking, 1 in 6 a termite (not in peaceful).
 */
public class BlockSpreadingRottenLog extends Block {

    public BlockSpreadingRottenLog() {
        super(Material.wood);
        this.setHardness(2.0F);
        this.setStepSound(Block.soundTypeWood);
        this.setHarvestLevel("axe", 0);
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setTickRandomly(true);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".spreadingRottenLog");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) { // getIcon
        return BLBlockRegistry.rottenWeedwoodBark.getIcon(side, 0);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) { // updateTick
        if (world.isRemote) return;
        int meta = world.getBlockMetadata(x, y, z);
        if ((meta & 1) == 0 && world.rand.nextInt(4) == 0) {
            boolean spread = this.spread(world, rand, x, y, z, 1);
            if (!spread) this.spread(world, rand, x, y, z, 2);
        }
        if (world.rand.nextInt(6) == 0) world.setBlockMetadataWithNotify(x, y, z, meta | 1, 2); // setBlockMetadataWithNotify
    }

    private boolean spread(World world, Random rand, int x, int y, int z, int r) {
        boolean spread = false;
        for (int i = 0; i < 16; i++) {
            int tx = x + rand.nextInt(2 * r + 1) - r, ty = y + rand.nextInt(2 * r + 1) - r, tz = z + rand.nextInt(2 * r + 1) - r;
            if (world.blockExists(tx, ty, tz) && world.getBlock(tx, ty, tz) == WoDBetweenlandsBackport.spiritTreeLog) { // blockExists
                world.setBlock(tx, ty, tz, this);
                spread = true;
            }
        }
        return spread;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return Item.getItemFromBlock(BLBlockRegistry.rottenWeedwoodBark); // getItemFromBlock
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public void onBlockDestroyedByPlayer(World world, int x, int y, int z, int meta) { // onBlockDestroyedByPlayer
        super.onBlockDestroyedByPlayer(world, x, y, z, meta);
        if (!world.isRemote && world.difficultySetting != EnumDifficulty.PEACEFUL && world.rand.nextInt(6) == 0) {
            EntityTermite termite = new EntityTermite(world);
            termite.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0.0F, 0.0F);
            world.spawnEntityInWorld(termite);
        }
    }

    @Override
    public boolean isWood(IBlockAccess world, int x, int y, int z) {
        return true;
    }
}
