package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.entities.mobs.EntityTermite;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.tile.TileEntityLootUrn;

/**
 * 1.12 BlockLootUrn ("Urn of Chance"), three models. Meta = variant << 2 | facing (0 south, 1 west, 2 north, 3 east,
 * as player yaw quarters). Behaves like the 1.7.10 loot pots: right click puts the held item in, breaking drops the
 * contents and nothing else, and a third of the time a termite comes out. An urn that never got loot (creative tab)
 * rolls the 1.7.10 pot loot when broken.
 */
public class BlockLootUrn extends BlockContainer {

    public static int renderId = -1;

    @SideOnly(Side.CLIENT)
    public IIcon[] sheets;

    public BlockLootUrn() {
        super(Material.glass); // glass, as in 1.12
        this.setHardness(0.4F);
        this.setStepSound(Block.soundTypeGlass); // glass sound
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".lootUrn");
        this.setHarvestLevel("pickaxe", 0);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityLootUrn();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.sheets = new IIcon[3];
        for (int i = 0; i < 3; i++) this.sheets[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":loot_urn_" + (i + 1));
        this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":loot_urn_particle");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return this.blockIcon;
    }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int getRenderType() { return renderId; }

    @Override
    public int quantityDropped(Random rand) { return 0; } // quantityDropped

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) { return null; } // getItemDropped

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) { // getSubBlocks
        for (int i = 0; i < 3; i++) list.add(new ItemStack(item, 1, i << 2));
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(this, 1, world.getBlockMetadata(x, y, z) & 12);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, (stack.getItemDamage() & 12) | facing, 3);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy, float hz) {
        TileEntity te = world.getTileEntity(x, y, z);
        ItemStack held = player.getCurrentEquippedItem();
        if (!(te instanceof TileEntityLootUrn) || held == null) return false;
        TileEntityLootUrn urn = (TileEntityLootUrn) te;
        ItemStack one = held.copy(); // copy
        one.stackSize = 1;
        for (int i = 0; i < urn.getSizeInventory(); i++) {
            ItemStack in = urn.getStackInSlot(i);
            boolean empty = in == null;
            if (empty || in.stackSize < in.getMaxStackSize() && in.getItem() == one.getItem()
                    && in.getItemDamage() == one.getItemDamage() && ItemStack.areItemStackTagsEqual(in, one)) {
                if (!world.isRemote) {
                    urn.markLootRolled();
                    if (empty) urn.setInventorySlotContents(i, one);
                    else in.stackSize++;
                    if (!player.capabilities.isCreativeMode) held.stackSize--;
                    world.markBlockForUpdate(x, y, z); // markBlockForUpdate
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) { // breakBlock
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityLootUrn && !world.isRemote) ((TileEntityLootUrn) te).rollLootIfNeeded(world.rand);
        if (te instanceof IInventory && !world.isRemote && world.getGameRules().getGameRuleBooleanValue("doTileDrops")) {
            IInventory inv = (IInventory) te;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack == null) continue;
                float f = 0.7F;
                EntityItem item = new EntityItem(world, x + world.rand.nextFloat() * f + (1.0F - f) * 0.5,
                        y + world.rand.nextFloat() * f + (1.0F - f) * 0.5,
                        z + world.rand.nextFloat() * f + (1.0F - f) * 0.5, stack);
                item.delayBeforeCanPickup = 10; // delayBeforeCanPickup
                world.spawnEntityInWorld(item);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public void onBlockDestroyedByPlayer(World world, int x, int y, int z, int meta) { // onBlockDestroyedByPlayer
        if (!world.isRemote && world.rand.nextInt(3) == 0) {
            EntityTermite termite = new EntityTermite(world);
            termite.setLocationAndAngles(x + 0.5, y, z + 0.5, 0.0F, 0.0F); // setLocationAndAngles
            world.spawnEntityInWorld(termite);
        }
        super.onBlockDestroyedByPlayer(world, x, y, z, meta);
    }
}
