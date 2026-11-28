package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;

/**
 * 0.131 (author): the offering table 1.12 (BlockOfferingTable, model ModelOfferingTable) as the window of a simulacrum.
 * It stands in front of the statue (on the block the statue's face looks at) and holds the statue's fuel (Sap Spit) and
 * the offering for Blessing (Spirit Fruit). Right click opens the window (fuel and offering slots, the statue's effect
 * and state). Meta = facing (horizontal index S 0, W 1, N 2, E 3), turned to the player like 1.12. Recipe: 5 betweenstone.
 */
public class OfferingTable extends DungeonModelBlocks.ModelBlock implements ITileEntityProvider {

    public static Block block;

    public OfferingTable() {
        super(Material.rock, "offeringTable", "offering_table");
        this.setHardness(0.5F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockBounds(0.0625F, 0.0F, 0.0625F, 0.9375F, 0.3125F, 0.9375F);
    }

    public static void register() {
        block = new OfferingTable();
        GameRegistry.registerBlock(block, "offeringTable");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":offeringTable");
        Block stone = thebetweenlands.blocks.BLBlockRegistry.betweenstone;
        GameRegistry.addShapedRecipe(new ItemStack(block), "SSS", "S S", 'S', stone);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D + 2) & 3;
        w.setBlockMetadataWithNotify(x, y, z, facing, 3);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        if (!w.isRemote) p.openGui(WoDBetweenlandsBackport.instance, wod.blbackport.GuiHandler.SIMULACRUM, w, x, y, z);
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // breakBlock: drop the slots
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof Tile && !w.isRemote) ((Tile) te).dropItems();
        super.breakBlock(w, x, y, z, b, meta);
        w.removeTileEntity(x, y, z); // removeTileEntity
    }

    @Override
    public boolean canBlockStay(World w, int x, int y, int z) { return true; }

    @SideOnly(Side.CLIENT)
    private BakedBlockModel model;

    @SideOnly(Side.CLIENT)
    private BakedBlockModel model() {
        if (this.model == null) this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelOfferingTable(), 1.0F);
        return this.model;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
        this.model().renderWorld(Tessellator.instance, this.sheet, x, y, z, DungeonModelBlocks.yawOf(meta & 3), light, 1, 1, 1);
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderBakedInventory(int meta) {
        GL11.glPushMatrix();
        GL11.glScalef(1.5F, 1.5F, 1.5F);
        GL11.glTranslatef(0, 0.15F, 0);
        this.model().renderInventory(this.sheet, 180.0F);
        GL11.glPopMatrix();
    }

    /** Slots: 0 fuel (Sap Spit), 1 offering (Spirit Fruit). */
    public static class Tile extends TileEntity implements IInventory {
        private final ItemStack[] items = new ItemStack[2];

        /** The statue this table stands in front of: a neighbour whose face looks at this block. */
        public Simulacrum.Tile statue() {
            if (this.worldObj == null) return null;
            for (int f = 0; f < 4; f++) {
                int[] o = DungeonModelBlocks.offset(f);
                int sx = this.xCoord - o[0], sz = this.zCoord - o[1];
                Block b = this.worldObj.getBlock(sx, this.yCoord, sz);
                if (!(b instanceof BlockSimulacrum) || (this.worldObj.getBlockMetadata(sx, this.yCoord, sz) & 3) != f) continue;
                TileEntity te = this.worldObj.getTileEntity(sx, this.yCoord, sz);
                if (te instanceof Simulacrum.Tile) return (Simulacrum.Tile) te;
            }
            return null;
        }

        private void changed() {
            this.markDirty();
            if (this.worldObj != null) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord); // shown items
            Simulacrum.Tile s = this.statue();
            if (s != null) s.sync(); // the statue tells clients whether there is an offering (blessing particles)
        }

        void dropItems() {
            for (int i = 0; i < this.items.length; i++) {
                if (this.items[i] == null) continue;
                this.worldObj.spawnEntityInWorld(new EntityItem(this.worldObj, this.xCoord + 0.5D, this.yCoord + 0.5D,
                        this.zCoord + 0.5D, this.items[i]));
                this.items[i] = null;
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            NBTTagList list = n.getTagList("Items", 10);
            for (int i = 0; i < this.items.length; i++) this.items[i] = null;
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound t = list.getCompoundTagAt(i);
                int slot = t.getByte("Slot");
                if (slot >= 0 && slot < this.items.length) this.items[slot] = ItemStack.loadItemStackFromNBT(t);
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            NBTTagList list = new NBTTagList();
            for (int i = 0; i < this.items.length; i++) {
                if (this.items[i] == null) continue;
                NBTTagCompound t = new NBTTagCompound();
                t.setByte("Slot", (byte) i);
                this.items[i].writeToNBT(t);
                list.appendTag(t);
            }
            n.setTag("Items", list);
        }

        @Override
        public boolean canUpdate() { return false; }

        @Override public int getSizeInventory() { return 2; }
        @Override public ItemStack getStackInSlot(int i) { return this.items[i]; }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            if (this.items[i] == null) return null;
            ItemStack s = this.items[i].splitStack(n);
            if (this.items[i].stackSize <= 0) this.items[i] = null;
            this.changed();
            return s;
        }

        @Override public ItemStack getStackInSlotOnClosing(int i) { ItemStack s = this.items[i]; this.items[i] = null; return s; }
        @Override public void setInventorySlotContents(int i, ItemStack s) { this.items[i] = s; this.changed(); }
        @Override public String getInventoryName() { return "container." + WoDBetweenlandsBackport.MODID + ".offeringTable"; }
        @Override public boolean hasCustomInventoryName() { return false; }
        @Override public int getInventoryStackLimit() { return 1; } // 0.133: one spit, one fruit
        @Override public boolean isUseableByPlayer(EntityPlayer p) { return this.worldObj.getTileEntity(this.xCoord, this.yCoord, this.zCoord) == this && p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D; }
        @Override public void openInventory() {}
        @Override public void closeInventory() {}
        @Override public boolean isItemValidForSlot(int i, ItemStack s) {
            if (i == 0) return Simulacrum.isFuel(s);
            Simulacrum.Tile st = this.statue();
            return Simulacrum.isOffering(s) && st != null && st.has(Simulacrum.BLESSING);
        }

        /** 0.133: the items lie on the table (TESR), so clients get them with the description packet. */
        @Override
        public net.minecraft.network.Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new net.minecraft.network.play.server.S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(net.minecraft.network.NetworkManager net, net.minecraft.network.play.server.S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
        }
    }
}
