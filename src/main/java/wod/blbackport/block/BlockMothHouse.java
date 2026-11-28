package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.Silk;

/**
 * Port of the 3.9.6 BlockMothHouse + TileEntityMothHouse (stage-8 silk). A small weedwood hut that silk grubs spin silk
 * thread in. Meta: bits 0-1 facing (S0 W1 N2 E3), bit 2 hung on a wall (then the facing points at the wall). Placed on
 * the side of a block it hangs on that wall, else it stands on the floor facing like the player. Drawn by
 * RenderMothHouse (1.12 model, texture by the amount of silk).
 * Tile (1.12 numbers): slot 0 grubs (up to 6, only silk grubs), slot 1 silk thread (taken out only). Works while there
 * are grubs, silk is below 3 per grub and below a full stack: every productionTime ticks one thread; productionTime =
 * 160 * 3^(silk / grubs) / (0.1 + 0.9 * efficiency), efficiency = lanterns (IMothLantern) within 3 blocks, up to 3, / 3.
 * Taking n threads out uses up ceil(n / 3) grubs. Right click: with grubs puts them in, empty hand takes the silk
 * (sneaking: the grubs too). Hoppers put grubs in from any side and take silk out.
 */
public class BlockMothHouse extends BlockContainer {

    public static final int MAX_GRUBS = 6, MAX_SILK_PER_GRUB = 3, BASE_TICKS_PER_SILK = 160;

    public BlockMothHouse() {
        super(Material.wood); // wood
        this.setHardness(2.0F); // hardness (weedwood planks)
        this.setResistance(5.0F); // resistance
        this.setStepSound(Block.soundTypeWood); // wood sound
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".mothHouse");
        this.setBlockTextureName("thebetweenlands:weedwoodPlanks"); // breaking particles
        this.setCreativeTab(BLCreativeTabs.blocks);
    }

    public static int facing(int meta) { return meta & 3; }

    public static boolean onWall(int meta) { return (meta & 4) != 0; }

    private static final int[] DX = {0, -1, 0, 1}, DZ = {1, 0, -1, 0}; // S W N E

    @Override
    public TileEntity createNewTileEntity(World world, int meta) { return new Tile(); }

    @Override
    public int getRenderType() { return -1; } // TESR only

    @Override
    public boolean isOpaqueCube() { return false; } // isOpaqueCube

    @Override
    public boolean renderAsNormalBlock() { return false; } // renderAsNormalBlock

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.blockIcon = reg.registerIcon("thebetweenlands:weedwoodPlanks");
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) { // setBlockBoundsBasedOnState
        int meta = world.getBlockMetadata(x, y, z);
        int f = facing(meta);
        if (onWall(meta)) {
            switch (f) {
                case 2: this.setBlockBounds(0.125F, 0, 0, 0.875F, 1, 0.375F); break; // N
                case 0: this.setBlockBounds(0.125F, 0, 0.625F, 0.875F, 1, 1); break; // S
                case 3: this.setBlockBounds(0.625F, 0, 0.125F, 1, 1, 0.875F); break; // E
                default: this.setBlockBounds(0, 0, 0.125F, 0.375F, 1, 0.875F); break; // W
            }
        } else if (f == 0 || f == 2) {
            this.setBlockBounds(0.125F, 0, 0.25F, 0.875F, 1, 0.75F);
        } else {
            this.setBlockBounds(0.25F, 0, 0.125F, 0.75F, 1, 0.875F);
        }
    }

    @Override
    public void setBlockBoundsForItemRender() { this.setBlockBounds(0.125F, 0, 0.25F, 0.875F, 1, 0.75F); } // setBlockBoundsForItemRender

    @Override
    public net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) { // getCollisionBoundingBoxFromPool
        this.setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    /** Side clicked: 2..5 = on that wall (the wall is behind), else on the floor. */
    private static int wallFacing(int side) {
        switch (side) {
            case 2: return 0; // clicked the north face of the wall block: the wall is to the south
            case 3: return 2;
            case 4: return 3;
            case 5: return 1;
            default: return -1;
        }
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) { // canPlaceBlockOnSide
        if (!super.canPlaceBlockOnSide(world, x, y, z, side)) return false;
        int f = wallFacing(side);
        if (f < 0) return world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
        return world.isSideSolid(x + DX[f], y, z + DZ[f], wallSide(f));
    }

    /** The side of the wall block that faces the house. */
    private static ForgeDirection wallSide(int f) {
        switch (f) {
            case 0: return ForgeDirection.NORTH;
            case 2: return ForgeDirection.SOUTH;
            case 3: return ForgeDirection.WEST;
            default: return ForgeDirection.EAST;
        }
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { // onBlockPlaced
        int f = wallFacing(side);
        return f < 0 ? 0 : (f | 4);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
        int meta = world.getBlockMetadata(x, y, z);
        if (!onWall(meta)) {
            int f = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            world.setBlockMetadataWithNotify(x, y, z, f, 2);
        }
    }

    private boolean canStay(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (onWall(meta)) {
            int f = facing(meta);
            return world.isSideSolid(x + DX[f], y, z + DZ[f], wallSide(f));
        }
        return world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) { // onNeighborBlockChange
        if (!world.isRemote && !this.canStay(world, x, y, z)) {
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
            world.setBlockToAir(x, y, z); // setBlockToAir (breakBlock drops the contents)
        }
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy, float hz) { // onBlockActivated
        if (world.isRemote) return true;
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof Tile)) return true;
        Tile tile = (Tile) te;
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null) {
            extract(world, x, y, z, player, tile, false);
            if (player.isSneaking()) extract(world, x, y, z, player, tile, true);
        } else if (held.getItem() == Silk.silkGrub) {
            int added = tile.addGrubs(held);
            if (!player.capabilities.isCreativeMode) {
                held.stackSize -= added;
                if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            tile.markForUpdate();
        }
        return true;
    }

    private static void extract(World world, int x, int y, int z, EntityPlayer player, Tile tile, boolean grubs) {
        int slot = grubs ? Tile.SLOT_GRUBS : Tile.SLOT_SILK;
        ItemStack s = tile.getStackInSlot(slot);
        if (s == null) return;
        ItemStack copy = s.copy();
        if (!player.inventory.addItemStackToInventory(copy) && copy.stackSize > 0) { // addItemStackToInventory
            player.dropPlayerItemWithRandomChoice(copy, false); // dropPlayerItemWithRandomChoice
        }
        tile.setInventorySlotContents(slot, null);
        player.inventoryContainer.detectAndSendChanges(); // detectAndSendChanges
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) { // breakBlock
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof Tile) {
            for (int i = 0; i < 2; i++) {
                ItemStack s = ((Tile) te).items[i];
                if (s != null) world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, s.copy()));
                ((Tile) te).items[i] = null;
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    public boolean hasComparatorInputOverride() { return true; } // hasComparatorInputOverride

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) { // getComparatorInputOverride: silk
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof Tile)) return 0;
        ItemStack s = ((Tile) te).items[Tile.SLOT_SILK];
        return s == null ? 0 : Math.min(15, 1 + s.stackSize * 14 / (MAX_GRUBS * MAX_SILK_PER_GRUB));
    }

    // ------------------------------------------------------------------------------------------------ tile

    public static class Tile extends TileEntity implements ISidedInventory {
        public static final int SLOT_GRUBS = 0, SLOT_SILK = 1;

        final ItemStack[] items = new ItemStack[2];
        public int productionTime;
        public float productionEfficiency;
        public boolean isWorking;
        private int lanterns;

        public int grubs() { return this.items[SLOT_GRUBS] == null ? 0 : this.items[SLOT_GRUBS].stackSize; }

        public int silk() { return this.items[SLOT_SILK] == null ? 0 : this.items[SLOT_SILK].stackSize; }

        public int lanterns() { return this.lanterns; }

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            if (w.getTotalWorldTime() % 20 == 0) {
                if (this.isWorking && w.isRemote && w.rand.nextInt(3) == 0) {
                    wod.blbackport.client.SilkParticles.moth(w, this.xCoord + 0.5D, this.yCoord + 0.3D, this.zCoord + 0.5D);
                }
                this.updateEfficiency();
            }
            if (w.isRemote) return;
            boolean wasWorking = this.isWorking;
            int grubs = this.grubs(), silk = this.silk();
            if (grubs == 0 || (this.items[SLOT_SILK] != null && silk == this.items[SLOT_SILK].getMaxStackSize()) || silk >= grubs * MAX_SILK_PER_GRUB) {
                this.isWorking = false;
            } else {
                if (!this.isWorking) {
                    this.updateEfficiency();
                    this.resetProductionTime();
                }
                this.productionTime--;
                this.isWorking = true;
                if (this.productionTime <= 0) {
                    if (this.items[SLOT_SILK] == null) this.items[SLOT_SILK] = new ItemStack(Silk.silkThread);
                    else this.items[SLOT_SILK].stackSize++;
                    this.markForUpdate();
                    this.resetProductionTime();
                    this.markDirty();
                }
            }
            if (wasWorking != this.isWorking) {
                this.markForUpdate();
                this.markDirty();
            }
        }

        public int getSilkProductionStage() {
            int grubs = this.grubs();
            return grubs > 0 ? this.silk() / grubs : 0;
        }

        public boolean isSilkProductionFinished() {
            return this.silk() >= Math.min(MAX_GRUBS, this.grubs()) * MAX_SILK_PER_GRUB;
        }

        /** 0..3: texture of the hut by the amount of silk (1.12: ceil(min(1, silk / 18) * 3)). */
        public int getSilkRenderStage() {
            return MathHelper.ceiling_float_int(Math.min(1.0F, this.silk() / (float) Math.min(64, 18)) * 3.0F);
        }

        protected void resetProductionTime() {
            this.productionTime = (int) (BASE_TICKS_PER_SILK * Math.pow(3.0D, this.getSilkProductionStage()) * (1.0F / (0.1F + this.productionEfficiency * 0.9F)));
        }

        private void updateEfficiency() {
            World w = this.worldObj;
            int count = 0;
            for (int dx = -3; dx <= 3 && count < 3; dx++)
                for (int dy = -3; dy <= 3 && count < 3; dy++)
                    for (int dz = -3; dz <= 3 && count < 3; dz++) {
                        int x = this.xCoord + dx, y = this.yCoord + dy, z = this.zCoord + dz;
                        if (w.getBlock(x, y, z) instanceof IMothLantern) {
                            count++;
                            if (w.isRemote && w.rand.nextInt(16) == 0) wod.blbackport.client.SilkParticles.moth(w, x + 0.5D, y + 0.7D, z + 0.5D);
                        }
                    }
            this.lanterns = count;
            this.productionEfficiency = count / 3.0F;
        }

        /** Puts as many grubs of the stack as fit (up to 6); returns how many. */
        public int addGrubs(ItemStack stack) {
            if (stack == null || stack.getItem() != Silk.silkGrub) return 0;
            int n = Math.min(stack.stackSize, MAX_GRUBS - this.grubs());
            if (n <= 0) return 0;
            if (this.items[SLOT_GRUBS] == null) this.items[SLOT_GRUBS] = new ItemStack(Silk.silkGrub, n);
            else this.items[SLOT_GRUBS].stackSize += n;
            this.markDirty();
            return n;
        }

        /** 1.12 onSilkRemoved: taking n threads out uses up ceil(n / 3) grubs. */
        protected void onSilkRemoved(int n) {
            int g = MathHelper.ceiling_float_int(n / 3.0F);
            if (this.items[SLOT_GRUBS] != null) {
                this.items[SLOT_GRUBS].stackSize -= g;
                if (this.items[SLOT_GRUBS].stackSize <= 0) this.items[SLOT_GRUBS] = null;
            }
            this.markDirty();
        }

        public void markForUpdate() {
            if (this.worldObj != null) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        // ------------------------------------------------------------------------------------- NBT and sync

        @Override
        public void readFromNBT(NBTTagCompound n) { // readFromNBT
            super.readFromNBT(n);
            this.items[0] = n.hasKey("Grubs") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Grubs")) : null;
            this.items[1] = n.hasKey("Silk") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Silk")) : null;
            this.productionTime = n.getInteger("ProductionTime");
            this.productionEfficiency = n.getFloat("ProductionEfficiency");
            this.isWorking = n.getBoolean("Working");
            this.lanterns = n.getInteger("Lanterns");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) { // writeToNBT
            super.writeToNBT(n);
            if (this.items[0] != null) n.setTag("Grubs", this.items[0].writeToNBT(new NBTTagCompound()));
            if (this.items[1] != null) n.setTag("Silk", this.items[1].writeToNBT(new NBTTagCompound()));
            n.setInteger("ProductionTime", this.productionTime);
            n.setFloat("ProductionEfficiency", this.productionEfficiency);
            n.setBoolean("Working", this.isWorking);
            n.setInteger("Lanterns", this.lanterns);
        }

        @Override
        public Packet getDescriptionPacket() { // getDescriptionPacket
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
        }

        // ------------------------------------------------------------------------------------- inventory

        @Override
        public int getSizeInventory() { return 2; } // getSizeInventory

        @Override
        public ItemStack getStackInSlot(int slot) { return this.items[slot]; }

        @Override
        public ItemStack decrStackSize(int slot, int amount) { // decrStackSize
            ItemStack s = this.items[slot];
            if (s == null) return null;
            ItemStack out;
            if (s.stackSize <= amount) {
                out = s;
                this.items[slot] = null;
            } else {
                out = s.splitStack(amount); // splitStack
            }
            if (slot == SLOT_SILK) this.onSilkRemoved(out.stackSize);
            this.markDirty();
            this.markForUpdate();
            return out;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) { // getStackInSlotOnClosing
            ItemStack s = this.items[slot];
            this.items[slot] = null;
            return s;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) { // setInventorySlotContents
            int before = slot == SLOT_SILK ? this.silk() : 0;
            this.items[slot] = stack;
            if (slot == SLOT_SILK) {
                int after = this.silk();
                if (after < before) this.onSilkRemoved(before - after);
            }
            this.markDirty();
            this.markForUpdate();
        }

        @Override
        public String getInventoryName() { return "container." + WoDBetweenlandsBackport.MODID + ".mothHouse"; } // getInventoryName

        @Override
        public boolean hasCustomInventoryName() { return false; } // hasCustomInventoryName

        @Override
        public int getInventoryStackLimit() { return 64; } // getInventoryStackLimit

        @Override
        public boolean isUseableByPlayer(EntityPlayer p) { // isUseableByPlayer
            return p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D;
        }

        @Override
        public void openInventory() {} // openInventory

        @Override
        public void closeInventory() {} // closeInventory

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) { // isItemValidForSlot
            return slot == SLOT_GRUBS && stack != null && stack.getItem() == Silk.silkGrub && this.grubs() + stack.stackSize <= MAX_GRUBS;
        }

        @Override
        public int[] getAccessibleSlotsFromSide(int side) { return new int[] {SLOT_GRUBS, SLOT_SILK}; } // getAccessibleSlotsFromSide

        @Override
        public boolean canInsertItem(int slot, ItemStack stack, int side) { return this.isItemValidForSlot(slot, stack); } // canInsertItem

        @Override
        public boolean canExtractItem(int slot, ItemStack stack, int side) { return slot == SLOT_SILK; } // canExtractItem
    }

    /** Light sources that speed up a moth house within 3 blocks (1.12 BlockLantern: the amate and silk lanterns). */
    public interface IMothLantern {}
}
