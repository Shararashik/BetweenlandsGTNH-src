package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockPane;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;

/**
 * 3.9.6 decor part 2 (0.103): lattices and barrels.
 * Lattices (1.12 BlockLattice: glass-pane shapes with the lattice texture): lattice (3 weedwood sticks in a C -> 3) and
 * fine lattice (4 lattices -> 1), cutout.
 * Barrels (1.12 BlockBarrel + TileEntityBarrel): weedwood barrel and syrmorite barrel, one tank of 8000 mB (8 buckets);
 * the weedwood one takes no fluid hotter than 473.15 K (lava), the syrmorite one takes any. Right click with a filled
 * container (any Forge fluid container: buckets, BL weedwood buckets...) pours it in, with an empty one takes a bucket
 * out; empty hand shows the contents. Pipes and hoppers of other mods: IFluidHandler from every side. A broken barrel
 * keeps its fluid in the item (NBT "fluidTank"); crafting a barrel alone empties it (1.12 clear recipes). Turned to the
 * placer, the 1.12 model (ModelBarrel, sheet 128x64 padded to 128x128), the fluid surface rises from 0.13 to 0.93
 * (RenderBarrel numbers), drawn without blending. Comparator: fill level.
 * Recipes 1.12: weedwood barrel = slab, tar drip, slab / syrmorite ingot, empty weedwood bucket, syrmorite ingot /
 * 3 weedwood planks; syrmorite barrel = 8 syrmorite ingots around a weedwood barrel.
 */
public final class Barrels {

    public static Block lattice, latticeFine, weedwoodBarrel, syrmoriteBarrel;

    private Barrels() {}

    public static void register() {
        lattice = GameRegistry.registerBlock(new Lattice("lattice", 1.0F), "lattice");
        latticeFine = GameRegistry.registerBlock(new Lattice("latticeFine", 1.5F), "latticeFine");
        weedwoodBarrel = GameRegistry.registerBlock(new Barrel(false), BarrelItem.class, "weedwoodBarrel");
        syrmoriteBarrel = GameRegistry.registerBlock(new Barrel(true), BarrelItem.class, "syrmoriteBarrel");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":barrel");

        ItemStack stick = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
        ItemStack syrm = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SYRMORITE_INGOT, 1);
        GameRegistry.addRecipe(new ItemStack(lattice, 3), "WW", "W ", "WW", 'W', stick);
        GameRegistry.addRecipe(new ItemStack(latticeFine), "LL", "LL", 'L', lattice);
        GameRegistry.addRecipe(new ItemStack(weedwoodBarrel), "STS", "IBI", "PPP", 'S', new ItemStack(BLBlockRegistry.weedwoodPlankSlab),
                'T', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.TAR_DRIP, 1), 'I', syrm, 'B', BLItemRegistry.weedwoodBucket,
                'P', BLBlockRegistry.weedwoodPlanks);
        GameRegistry.addRecipe(new ItemStack(syrmoriteBarrel), "SSS", "SBS", "SSS", 'S', syrm, 'B', weedwoodBarrel);
        GameRegistry.addShapelessRecipe(new ItemStack(weedwoodBarrel), weedwoodBarrel); // clear (the NBT is not copied)
        GameRegistry.addShapelessRecipe(new ItemStack(syrmoriteBarrel), syrmoriteBarrel);
    }

    public static class Lattice extends BlockPane {
        public Lattice(String name, float hardness) {
            super(WoDBetweenlandsBackport.MODID + ":decor/" + (name.equals("lattice") ? "lattice" : "lattice_fine"),
                    WoDBetweenlandsBackport.MODID + ":decor/" + (name.equals("lattice") ? "lattice" : "lattice_fine"), Material.wood, true);
            this.setHardness(hardness);
            this.setStepSound(Block.soundTypeWood);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }
    }

    // ------------------------------------------------------------------------------------------------ barrel

    public static class Barrel extends BlockContainer implements IBakedBlock {
        public final boolean heatResistant;
        @SideOnly(Side.CLIENT)
        private IIcon sheet;
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model;
        private static final ThreadLocal<Boolean> NO_DROP = new ThreadLocal<Boolean>();

        public Barrel(boolean syrmorite) {
            super(syrmorite ? Material.iron : Material.wood);
            this.heatResistant = syrmorite;
            this.setHardness(syrmorite ? 5.0F : 2.0F);
            this.setResistance(syrmorite ? 10.0F : 5.0F);
            this.setStepSound(syrmorite ? Block.soundTypeMetal : Block.soundTypeWood);
            this.setBlockName(WoDBetweenlandsBackport.MODID + (syrmorite ? ".syrmoriteBarrel" : ".weedwoodBarrel"));
            this.setCreativeTab(BLCreativeTabs.blocks);
            this.setBlockBounds(1 / 16F, 0, 1 / 16F, 15 / 16F, 1, 15 / 16F);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public int getRenderType() { return DungeonModelBlocks.renderId; }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.sheet = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/" + (this.heatResistant ? "syrmorite_barrel" : "weedwood_barrel"));
            this.blockIcon = this.heatResistant ? reg.registerIcon("thebetweenlands:syrmoriteBlock") : reg.registerIcon("thebetweenlands:weedwoodPlanks");
        }

        @SideOnly(Side.CLIENT)
        private BakedBlockModel model() {
            if (this.model == null) this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelBarrel(), 0.5F);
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
            GL11.glScalef(1.1F, 1.1F, 1.1F);
            this.model().renderInventory(this.sheet, 180.0F);
            GL11.glPopMatrix();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
            int f = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // S W N E, facing the player
            w.setBlockMetadataWithNotify(x, y, z, (f + 2) & 3, 2);
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof Tile && stack.hasTagCompound() && stack.getTagCompound().hasKey("fluidTank")) {
                ((Tile) te).tank.readFromNBT(stack.getTagCompound().getCompoundTag("fluidTank"));
                ((Tile) te).sync();
            }
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { // onBlockActivated
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof Tile)) return false;
            Tile t = (Tile) te;
            ItemStack held = p.getCurrentEquippedItem();
            if (w.isRemote) return true;
            if (held == null) {
                FluidStack f = t.tank.getFluid();
                p.addChatMessage(f == null ? new ChatComponentTranslation("chat.wodblbackport.barrel.empty")
                        : new ChatComponentTranslation("chat.wodblbackport.barrel.contents", f.getLocalizedName(), f.amount, t.tank.getCapacity()));
                return true;
            }
            FluidStack in = FluidContainerRegistry.getFluidForFilledItem(held);
            if (in != null) {
                if (t.fill(ForgeDirection.UNKNOWN, in, false) == in.amount) {
                    t.fill(ForgeDirection.UNKNOWN, in, true);
                    if (!p.capabilities.isCreativeMode) {
                        ItemStack empty = FluidContainerRegistry.drainFluidContainer(held);
                        consume(p, held, empty);
                    }
                }
                return true;
            }
            if (FluidContainerRegistry.isEmptyContainer(held) && t.tank.getFluid() != null) {
                ItemStack full = FluidContainerRegistry.fillFluidContainer(t.tank.getFluid(), held);
                FluidStack got = full == null ? null : FluidContainerRegistry.getFluidForFilledItem(full);
                if (got != null) {
                    t.drain(ForgeDirection.UNKNOWN, got.amount, true);
                    if (!p.capabilities.isCreativeMode) consume(p, held, full);
                }
                return true;
            }
            return false;
        }

        private static void consume(EntityPlayer p, ItemStack held, ItemStack result) {
            held.stackSize--;
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            if (result != null && !p.inventory.addItemStackToInventory(result)) p.dropPlayerItemWithRandomChoice(result, false);
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean removedByPlayer(World w, EntityPlayer p, int x, int y, int z, boolean willHarvest) {
            if (p.capabilities.isCreativeMode) NO_DROP.set(Boolean.TRUE);
            try {
                return super.removedByPlayer(w, p, x, y, z, willHarvest);
            } finally {
                NO_DROP.remove();
            }
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // breakBlock: drop the barrel with its fluid
            TileEntity te = w.getTileEntity(x, y, z);
            if (!w.isRemote && te instanceof Tile && NO_DROP.get() == null) {
                ItemStack s = new ItemStack(this);
                FluidStack f = ((Tile) te).tank.getFluid();
                if (f != null && f.amount > 0) {
                    NBTTagCompound n = new NBTTagCompound();
                    n.setTag("fluidTank", ((Tile) te).tank.writeToNBT(new NBTTagCompound()));
                    s.setTagCompound(n); // setTagCompound
                }
                EntityItem e = new EntityItem(w, x + 0.5D, y + 0.5D, z + 0.5D, s);
                w.spawnEntityInWorld(e);
            }
            super.breakBlock(w, x, y, z, b, meta);
        }

        @Override
        public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
            return new ArrayList<ItemStack>(); // breakBlock drops it with the fluid
        }

        @Override
        public boolean hasComparatorInputOverride() { return true; }

        @Override
        public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof Tile) || ((Tile) te).tank.getFluidAmount() <= 0) return 0;
            return 1 + ((Tile) te).tank.getFluidAmount() * 14 / ((Tile) te).tank.getCapacity();
        }
    }

    public static class BarrelItem extends ItemBlock {
        public BarrelItem(Block b) { super(b); this.setMaxStackSize(1); }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
            if (s.hasTagCompound() && s.getTagCompound().hasKey("fluidTank")) {
                FluidStack f = FluidStack.loadFluidStackFromNBT(s.getTagCompound().getCompoundTag("fluidTank"));
                if (f != null) list.add(f.getLocalizedName() + ": " + f.amount + " mB");
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ tile

    public static class Tile extends TileEntity implements IFluidHandler {
        public final FluidTank tank = new FluidTank(8000);

        private boolean heatResistant() {
            return this.getBlockType() instanceof Barrel && ((Barrel) this.getBlockType()).heatResistant; // getBlockType
        }

        void sync() {
            this.markDirty();
            if (this.worldObj != null) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        @Override
        public boolean receiveClientEvent(int id, int type) { return false; }

        @Override
        public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
            if (res == null || res.getFluid() == null) return 0;
            if (!this.heatResistant() && res.getFluid().getTemperature(res) > 473.15F) return 0;
            int n = this.tank.fill(res, doFill);
            if (doFill && n > 0) this.sync();
            return n;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
            if (res == null || !res.isFluidEqual(this.tank.getFluid())) return null;
            return this.drain(from, res.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
            FluidStack f = this.tank.drain(max, doDrain);
            if (doDrain && f != null && f.amount > 0) this.sync();
            return f;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid f) { return true; }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid f) { return true; }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) { return new FluidTankInfo[]{this.tank.getInfo()}; }

        @Override
        public boolean canUpdate() { return false; }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.tank.setFluid(null);
            this.tank.readFromNBT(n.getCompoundTag("fluidTank"));
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setTag("fluidTank", this.tank.writeToNBT(new NBTTagCompound()));
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
        }
    }

    /** 1.12 RenderBarrel: the fluid surface (still icon, fluid colour) at 0.13 + 0.8 * fill, inside the staves (its width follows the leaning staves). */
    @SideOnly(Side.CLIENT)
    public static class Renderer extends TileEntitySpecialRenderer {
        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof Tile)) return;
            FluidStack f = ((Tile) te).tank.getFluid();
            if (f == null || f.amount <= 0 || f.getFluid() == null) return;
            IIcon icon = f.getFluid().getStillIcon();
            if (icon == null) icon = f.getFluid().getIcon();
            if (icon == null) return;
            float h = 0.13F + 0.8F * f.amount / (float) ((Tile) te).tank.getCapacity();
            int c = f.getFluid().getColor(f);
            this.bindTexture(TextureMap.locationBlocksTexture); // blocks atlas
            GL11.glPushMatrix();
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_LIGHTING);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads();
            t.setBrightness(te.getWorldObj().getLightBrightnessForSkyBlocks(te.xCoord, te.yCoord, te.zCoord, f.getFluid().getLuminosity(f))); // getLightBrightnessForSkyBlocks
            t.setColorOpaque_I(c & 0xFFFFFF); // setColorOpaque_I
            // the staves lean (0.137 rad): the inside is 4 px from the centre at the base (2 px up), widest (about 4.8 px)
            // at 8 px, 4 px again at 14 px; the surface stays a little inside them so it does not poke through the corners
            double yp = h * 16.0D;
            double half = yp <= 2.0D ? 3.85D : Math.max(3.85D, 4.8D - Math.abs(yp - 8.0D) * 0.136D - 0.12D);
            double a = (8.0D - half) / 16, b = (8.0D + half) / 16;
            t.addVertexWithUV(a, h, a, icon.getInterpolatedU(a * 16), icon.getInterpolatedV(a * 16));
            t.addVertexWithUV(a, h, b, icon.getInterpolatedU(a * 16), icon.getInterpolatedV(b * 16));
            t.addVertexWithUV(b, h, b, icon.getInterpolatedU(b * 16), icon.getInterpolatedV(b * 16));
            t.addVertexWithUV(b, h, a, icon.getInterpolatedU(b * 16), icon.getInterpolatedV(a * 16));
            t.draw();
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glPopMatrix();
        }
    }
}
