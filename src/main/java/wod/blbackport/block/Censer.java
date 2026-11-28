package wod.blbackport.block;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Method;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.BLFluidRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.decay.DecayManager;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import thebetweenlands.herblore.elixirs.effects.ElixirEffect;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.herblore.ItemElixir;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;

/**
 * 3.9.6 Censer (BlockCenser + TileEntityCenser), only the effects that work in 1.7.10 (author). It burns furnace fuel
 * (burn time x 4, 1.12) and, while burning and not powered by redstone, spends what is in it:
 * - sap ball: every 100 ticks heals 1 decay of each player within 32 blocks (1.12 box: +-32, 1 below, 17 up); 1000 units,
 *   500 per heal pulse (2 pulses);
 * - weeping blue petal: the same, 2 decay, 150 per pulse;
 * - stagnant water (fluid tank, 1000 mB, from a bucket): every 100 ticks Decay II for 200 ticks to everything living
 *   within 6 blocks (12 up); 1 mB every 30 ticks;
 * - an elixir: every 100 ticks a weak version (strength I, a quarter of its duration, at most 300 ticks) to everything
 *   living nearby (range 8 + 4 x the elixir strength; 1.12 range by potency); burns for the elixir's duration, the empty
 *   dentrothyst vial stays in the censer;
 * - cremains: every 10 ticks sets on fire everything living within 6 blocks that is not wet, not fire immune and not a
 *   creative player; those that die burning near it drop cremains instead of their loot (1.12 onLivingDrops); 1000
 *   units, 1 every 5 ticks.
 * The 1.12 crop, aspect, dungeon fog, fumigant and swamp water effects are not ported. Right click with a bucket (any
 * fluid container) fills the tank, otherwise opens the 1.12 window (0.109: GuiCenser on the 1.12 texture; input left,
 * fuel below, the burning input in the middle, smoke in the effect colour shows what is left of it, the flame the
 * fuel); hoppers put fuel and inputs in. Recipe 1.12 with octine ingots in place of the
 * ancient remnants (author): 3 octine / octine, cremains, octine / 3 mud bricks. Smoke in the effect colour on top.
 */
public final class Censer {

    public static Block censer;

    private Censer() {}

    public static void register() {
        censer = GameRegistry.registerBlock(new CenserBlock(), CenserItem.class, "censer");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":censer");
        ItemStack octine = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.OCTINE_INGOT, 1);
        GameRegistry.addRecipe(new ItemStack(censer), "SSS", "SCS", "MMM", 'S', octine, 'C', WoDBetweenlandsBackport.cremains, 'M', BLBlockRegistry.mudBrick);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Events());
    }

    /** Effect of an input: 0 none, 1 sap ball, 2 weeping blue petal, 3 elixir, 4 cremains. */
    static int effectOf(ItemStack s) {
        if (s == null) return 0;
        if (s.getItem() == BLItemRegistry.sapBall) return 1;
        if (s.getItem() == BLItemRegistry.weepingBluePetal) return 2;
        if (s.getItem() == BLItemRegistry.elixir) return 3;
        if (s.getItem() == WoDBetweenlandsBackport.cremains) return 4;
        return 0;
    }

    static ElixirEffect elixir(ItemStack s) {
        return BLItemRegistry.elixir.getElixirFromItem(s);
    }

    /** How long an elixir burns: its own duration, but at least 2 minutes (0.112, author; before it was the elixir duration, often 5 s). */
    static int elixirBurnTicks(ItemStack elixir) {
        return Math.max(2400, BLItemRegistry.elixir.getElixirDuration(elixir));
    }

    /** 0.113: the ranges in the tooltip. */
    public static class CenserItem extends net.minecraft.item.ItemBlock {
        public CenserItem(Block b) { super(b); }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void addInformation(ItemStack stack, EntityPlayer player, java.util.List list, boolean adv) { // addInformation
            for (int i = 1; i <= 5; i++) list.add("\u00a77" + net.minecraft.util.StatCollector.translateToLocal("tooltip.wodblbackport.censer." + i));
        }
    }

    // --------------------------------------------------------------------------------------------- block

    public static class CenserBlock extends BlockContainer implements IBakedBlock {
        @SideOnly(Side.CLIENT)
        private IIcon sheet;
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model;

        public CenserBlock() {
            super(Material.rock);
            this.setHardness(2.0F);
            this.setResistance(5.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".censer");
            this.setCreativeTab(BLCreativeTabs.blocks);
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
            this.sheet = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":decor/censer");
            this.blockIcon = reg.registerIcon("thebetweenlands:mudBrick");
        }

        @SideOnly(Side.CLIENT)
        private BakedBlockModel model() {
            if (this.model == null) this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelCenser(), 1.0F);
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
            this.model().renderInventory(this.sheet, 180.0F);
            GL11.glPopMatrix();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, net.minecraft.item.ItemStack stack) {
            int f = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            w.setBlockMetadataWithNotify(x, y, z, (f + 2) & 3, 2);
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
            if (w.isRemote) return true;
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof Tile)) return true;
            Tile t = (Tile) te;
            ItemStack held = p.getCurrentEquippedItem();
            FluidStack fl = held == null ? null : FluidContainerRegistry.getFluidForFilledItem(held);
            if (fl != null) {
                if (t.fill(ForgeDirection.UNKNOWN, fl, false) == fl.amount) {
                    t.fill(ForgeDirection.UNKNOWN, fl, true);
                    if (!p.capabilities.isCreativeMode) {
                        ItemStack empty = FluidContainerRegistry.drainFluidContainer(held);
                        held.stackSize--;
                        if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                        if (empty != null && !p.inventory.addItemStackToInventory(empty)) p.dropPlayerItemWithRandomChoice(empty, false);
                    }
                }
                return true;
            }
            p.openGui(WoDBetweenlandsBackport.instance, wod.blbackport.GuiHandler.CENSER, w, x, y, z);
            return true;
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof Tile) {
                for (ItemStack s : ((Tile) te).items) if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5D, y + 0.5D, z + 0.5D, s));
            }
            super.breakBlock(w, x, y, z, b, meta);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random r) { // smoke in the effect colour
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof Tile) || !((Tile) te).running) return;
            int c = Tile.COLORS[((Tile) te).currentEffect()];
            for (int i = 0; i < 3; i++) {
                w.spawnParticle("mobSpell", x + 0.3D + r.nextDouble() * 0.4D, y + 1.0D, z + 0.3D + r.nextDouble() * 0.4D,
                        (c >> 16 & 255) / 255.0D, (c >> 8 & 255) / 255.0D, (c & 255) / 255.0D);
            }
        }
    }

    // --------------------------------------------------------------------------------------------- tile

    public static class Tile extends TileEntity implements ISidedInventory, IFluidHandler {
        static final int[] COLORS = {0x808080, 0xC97C00, 0x6080FF, 0xB070FF, 0xFF6020, 0x60A060};
        final ItemStack[] items = new ItemStack[2]; // 0 fuel, 1 input
        final FluidTank tank = new FluidTank(1000);
        int fuelTicks, maxFuelTicks, remaining, effect, consumptionTicks;
        ItemStack elixir; // the elixir being burnt
        boolean running;

        /** 0 none, 1 sap ball, 2 petal, 3 elixir, 4 cremains, 5 stagnant water. */
        public int currentEffect() { return this.effect; }

        public int remaining() { return this.remaining; }
        public int fuelTicks() { return this.fuelTicks; }
        public int maxFuelTicks() { return this.maxFuelTicks; }
        public boolean running() { return this.running; }
        public FluidStack fluid() { return this.tank.getFluid(); }
        public int tankCapacity() { return this.tank.getCapacity(); }

        /** What the current input started with (for the smoke gauge). */
        public int maxRemaining() {
            if (this.effect == 3 && this.elixir != null) return elixirBurnTicks(this.elixir);
            if (this.effect == 5) return this.tank.getCapacity();
            return 1000;
        }

        /** The input being burnt, for the middle slot of the window. */
        public ItemStack burning() {
            switch (this.effect) {
                case 1: return new ItemStack(BLItemRegistry.sapBall);
                case 2: return new ItemStack(BLItemRegistry.weepingBluePetal);
                case 3: return this.elixir;
                case 4: return new ItemStack(WoDBetweenlandsBackport.cremains);
                default: return null;
            }
        }

        void sync() {
            this.markDirty();
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        private boolean stagnant(FluidStack f) {
            return f != null && f.getFluid() == BLFluidRegistry.stagnantWater;
        }

        @Override
        public void updateEntity() {
            World w = this.worldObj;
            if (w.isRemote) return;
            boolean was = this.running;
            if (this.fuelTicks > 0) this.fuelTicks--;
            boolean enabled = !w.isBlockIndirectlyGettingPowered(this.xCoord, this.yCoord, this.zCoord); // isBlockIndirectlyGettingPowered
            // take a new input when the last one is used up, only if it can burn now (0.110: before, an elixir was taken
            // and turned into an empty vial at once even without fuel)
            boolean canBurn = enabled && (this.fuelTicks > 0 || (this.items[0] != null && TileEntityFurnace.isItemFuel(this.items[0])));
            if (this.remaining <= 0 && canBurn) {
                this.effect = 0;
                this.elixir = null;
                if (this.stagnant(this.tank.getFluid())) {
                    this.effect = 5;
                    this.remaining = this.tank.getFluidAmount();
                } else if (this.items[1] != null && effectOf(this.items[1]) > 0) {
                    this.effect = effectOf(this.items[1]);
                    if (this.effect == 3) {
                        this.elixir = this.items[1].copy();
                        this.consumptionTicks = 0;
                        this.remaining = elixirBurnTicks(this.elixir); // 0.112: at least 2 minutes
                        this.items[1] = new ItemStack(BLItemRegistry.dentrothystVial, 1, this.elixir.getItemDamage() % 2 == 0 ? 0 : 2);
                    } else {
                        this.remaining = 1000;
                        if (--this.items[1].stackSize <= 0) this.items[1] = null;
                    }
                    this.sync();
                }
            }
            // fuel
            if (this.fuelTicks <= 0 && this.effect != 0 && enabled && this.items[0] != null && TileEntityFurnace.isItemFuel(this.items[0])) {
                this.maxFuelTicks = this.fuelTicks = TileEntityFurnace.getItemBurnTime(this.items[0]) * 4; // getItemBurnTime
                ItemStack c = this.items[0].getItem().getContainerItem(this.items[0]);
                if (--this.items[0].stackSize <= 0) this.items[0] = c;
                this.markDirty();
            }
            this.running = this.fuelTicks > 0 && this.effect != 0 && enabled;
            if (this.running) this.runEffect(w);
            if (was != this.running) this.sync();
        }

        private void runEffect(World w) {
            long t = w.getTotalWorldTime();
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            switch (this.effect) {
                case 1: case 2: {
                    if (t % 100 != 0) break;
                    boolean healed = false;
                    for (Object o : w.getEntitiesWithinAABB(EntityPlayer.class, AxisAlignedBB.getBoundingBox(x - 32, y - 1, z - 32, x + 33, y + 18, z + 33))) {
                        EntityPlayer p = (EntityPlayer) o;
                        if (DecayManager.getDecayLevel(p) > 0) {
                            DecayManager.getDecayStats(p).addStats(this.effect == 1 ? -1 : -2, 0.0F);
                            healed = true;
                        }
                    }
                    if (healed) this.remaining -= this.effect == 1 ? 500 : 150;
                    break;
                }
                case 3: {
                    this.remaining--;
                    if (this.consumptionTicks++ % 100 != 0 || this.elixir == null) break; // first pulse at once, then every 100 ticks
                    ElixirEffect e = elixir(this.elixir);
                    if (e == null) break;
                    int strength = BLItemRegistry.elixir.getElixirStrength(this.elixir);
                    int r = 8 + 4 * strength;
                    int dur = Math.max(120, Math.min(BLItemRegistry.elixir.getElixirDuration(this.elixir) / 4, 300)); // lasts past the next pulse
                    for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(x - r, y - 1, z - r, x + r + 1, y + 17, z + r + 1))) {
                        PotionEffect pe = e.createEffect(Math.max(20, dur), 0);
                        if (pe != null) ((EntityLivingBase) o).addPotionEffect(pe);
                    }
                    break;
                }
                case 4: {
                    if (++this.consumptionTicks >= 5) { this.consumptionTicks = 0; this.remaining--; }
                    if (t % 10 != 0) break;
                    for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(x - 6, y - 0.1D, z - 6, x + 7, y + 12, z + 7))) {
                        EntityLivingBase e = (EntityLivingBase) o;
                        if (e.isInWater() || e.isImmuneToFire()) continue; // isWet, isImmuneToFire
                        if (e instanceof EntityPlayer && ((EntityPlayer) e).capabilities.isCreativeMode) continue;
                        e.setFire(1); // setFire
                        e.getEntityData().setLong("wodblbCenserCremains", t);
                    }
                    break;
                }
                case 5: {
                    if (++this.consumptionTicks >= 30) {
                        this.consumptionTicks = 0;
                        this.tank.drain(1, true);
                        this.remaining = this.tank.getFluidAmount();
                    }
                    if (t % 100 != 0) break;
                    for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, AxisAlignedBB.getBoundingBox(x - 6, y - 0.1D, z - 6, x + 7, y + 12, z + 7))) {
                        ((EntityLivingBase) o).addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(200, 1));
                    }
                    break;
                }
                default:
                    break;
            }
        }

        // ---------------------------------------------------------------------------------- NBT and sync

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.items[0] = n.hasKey("Fuel") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Fuel")) : null;
            this.items[1] = n.hasKey("Input") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Input")) : null;
            this.elixir = n.hasKey("Elixir") ? ItemStack.loadItemStackFromNBT(n.getCompoundTag("Elixir")) : null;
            this.tank.setFluid(null);
            this.tank.readFromNBT(n.getCompoundTag("Tank"));
            this.fuelTicks = n.getInteger("FuelTicks");
            this.maxFuelTicks = n.getInteger("MaxFuelTicks");
            this.remaining = n.getInteger("Remaining");
            this.effect = n.getInteger("Effect");
            this.running = n.getBoolean("Running");
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            if (this.items[0] != null) n.setTag("Fuel", this.items[0].writeToNBT(new NBTTagCompound()));
            if (this.items[1] != null) n.setTag("Input", this.items[1].writeToNBT(new NBTTagCompound()));
            if (this.elixir != null) n.setTag("Elixir", this.elixir.writeToNBT(new NBTTagCompound()));
            n.setTag("Tank", this.tank.writeToNBT(new NBTTagCompound()));
            n.setInteger("FuelTicks", this.fuelTicks);
            n.setInteger("MaxFuelTicks", this.maxFuelTicks);
            n.setInteger("Remaining", this.remaining);
            n.setInteger("Effect", this.effect);
            n.setBoolean("Running", this.running);
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) { this.readFromNBT(pkt.func_148857_g()); }

        // ---------------------------------------------------------------------------------- inventory

        @Override public int getSizeInventory() { return 2; }
        @Override public ItemStack getStackInSlot(int i) { return this.items[i]; }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            if (this.items[i] == null) return null;
            ItemStack out = this.items[i].stackSize <= n ? this.items[i] : this.items[i].splitStack(n);
            if (out == this.items[i]) this.items[i] = null;
            this.markDirty();
            return out;
        }

        @Override public ItemStack getStackInSlotOnClosing(int i) { ItemStack s = this.items[i]; this.items[i] = null; return s; }
        @Override public void setInventorySlotContents(int i, ItemStack s) { this.items[i] = s; this.markDirty(); }
        @Override public String getInventoryName() { return "container." + WoDBetweenlandsBackport.MODID + ".censer"; }
        @Override public boolean hasCustomInventoryName() { return false; }
        @Override public int getInventoryStackLimit() { return 64; }
        @Override public boolean isUseableByPlayer(EntityPlayer p) { return p.getDistanceSq(this.xCoord + 0.5D, this.yCoord + 0.5D, this.zCoord + 0.5D) <= 64.0D; }
        @Override public void openInventory() {}
        @Override public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int i, ItemStack s) {
            return i == 0 ? TileEntityFurnace.isItemFuel(s) : effectOf(s) > 0;
        }

        @Override public int[] getAccessibleSlotsFromSide(int side) { return new int[]{0, 1}; }
        @Override public boolean canInsertItem(int i, ItemStack s, int side) { return this.isItemValidForSlot(i, s); }
        @Override public boolean canExtractItem(int i, ItemStack s, int side) { return i == 1 && effectOf(s) == 0; } // empty vials out

        // ---------------------------------------------------------------------------------- fluid

        @Override
        public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
            if (!this.stagnant(res)) return 0;
            int n = this.tank.fill(res, doFill);
            if (doFill && n > 0) this.sync();
            return n;
        }

        @Override public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) { return null; }
        @Override public FluidStack drain(ForgeDirection from, int max, boolean doDrain) { return null; }
        @Override public boolean canFill(ForgeDirection from, Fluid f) { return f == BLFluidRegistry.stagnantWater; }
        @Override public boolean canDrain(ForgeDirection from, Fluid f) { return false; }
        @Override public FluidTankInfo[] getTankInfo(ForgeDirection from) { return new FluidTankInfo[]{this.tank.getInfo()}; }
    }

    // --------------------------------------------------------------------------------------------- container

    /** 1.12 ContainerCenser layout (y offset 91): input (44, 103), fuel (80, 139), player inventory from y 175. */
    public static class Container extends net.minecraft.inventory.Container {
        private final Tile tile;
        private int lastFuel = -1, lastMaxFuel = -1, lastRemaining = -1, lastEffect = -1, lastFluid = -1;
        private final int[] bars = new int[10];

        public Container(net.minecraft.entity.player.InventoryPlayer inv, Tile tile) {
            this.tile = tile;
            int off = 91;
            this.addSlotToContainer(new Slot(tile, 0, 80, 48 + off) {
                @Override public boolean isItemValid(ItemStack s) { return TileEntityFurnace.isItemFuel(s); } // isItemValid
            });
            this.addSlotToContainer(new Slot(tile, 1, 44, 12 + off) {
                @Override public boolean isItemValid(ItemStack s) { return effectOf(s) > 0; }
            });
            for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) this.addSlotToContainer(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18 + off));
            for (int c = 0; c < 9; c++) this.addSlotToContainer(new Slot(inv, c, 8 + c * 18, 142 + off));
        }

        @Override
        public boolean canInteractWith(EntityPlayer p) { return this.tile.isUseableByPlayer(p); } // canInteractWith

        @Override
        public ItemStack transferStackInSlot(EntityPlayer p, int index) { // transferStackInSlot
            Slot slot = (Slot) this.inventorySlots.get(index);
            if (slot == null || !slot.getHasStack()) return null;
            ItemStack s = slot.getStack();
            ItemStack copy = s.copy();
            if (index < 2) {
                if (!this.mergeItemStack(s, 2, 38, true)) return null; // mergeItemStack
            } else if (TileEntityFurnace.isItemFuel(s)) {
                if (!this.mergeItemStack(s, 0, 1, false)) return null;
            } else if (effectOf(s) > 0) {
                if (!this.mergeItemStack(s, 1, 2, false)) return null;
            } else {
                return null;
            }
            if (s.stackSize == 0) slot.putStack(null); else slot.onSlotChanged();
            return copy;
        }

        // 1.7.10 sends progress bars as shorts: each number goes as two 15-bit halves
        private void send(net.minecraft.inventory.ICrafting c, int id, int v) {
            c.sendProgressBarUpdate(this, id * 2, v & 0x7FFF);
            c.sendProgressBarUpdate(this, id * 2 + 1, (v >> 15) & 0x7FFF);
        }

        @Override
        public void detectAndSendChanges() { // detectAndSendChanges
            super.detectAndSendChanges();
            int fluid = this.tile.tank.getFluidAmount();
            for (Object o : this.crafters) {
                net.minecraft.inventory.ICrafting c = (net.minecraft.inventory.ICrafting) o;
                if (this.lastFuel != this.tile.fuelTicks) this.send(c, 0, this.tile.fuelTicks);
                if (this.lastMaxFuel != this.tile.maxFuelTicks) this.send(c, 1, this.tile.maxFuelTicks);
                if (this.lastRemaining != this.tile.remaining) this.send(c, 2, this.tile.remaining);
                if (this.lastEffect != this.tile.effect) this.send(c, 3, this.tile.effect);
                if (this.lastFluid != fluid) this.send(c, 4, fluid);
            }
            this.lastFuel = this.tile.fuelTicks;
            this.lastMaxFuel = this.tile.maxFuelTicks;
            this.lastRemaining = this.tile.remaining;
            this.lastEffect = this.tile.effect;
            this.lastFluid = fluid;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void updateProgressBar(int id, int v) { // updateProgressBar
            if (id < 0 || id >= this.bars.length) return;
            this.bars[id] = v;
            int k = id / 2, val = this.bars[k * 2] | (this.bars[k * 2 + 1] << 15);
            switch (k) {
                case 0: this.tile.fuelTicks = val; break;
                case 1: this.tile.maxFuelTicks = val; break;
                case 2: this.tile.remaining = val; break;
                case 3: this.tile.effect = val; break;
                case 4:
                    if (val <= 0) this.tile.tank.setFluid(null);
                    else this.tile.tank.setFluid(new FluidStack(BLFluidRegistry.stagnantWater, val));
                    break;
                default: break;
            }
            this.tile.running = this.tile.fuelTicks > 0 && this.tile.effect != 0;
        }
    }

    // --------------------------------------------------------------------------------------------- cremains drops

    public static class Events {
        /** 1.12 CenserRecipeCremains.onLivingDrops: killed burning by a censer -> cremains instead of the loot. */
        @SubscribeEvent
        public void onDrops(LivingDropsEvent event) {
            EntityLivingBase e = event.entityLiving;
            if (e.worldObj.isRemote || !e.isBurning() || !(event.source.isFireDamage() || event.source == DamageSource.onFire)) return; // isBurning, isFireDamage, onFire
            long t = e.getEntityData().getLong("wodblbCenserCremains");
            if (t == 0 || e.worldObj.getTotalWorldTime() - t > 40) return;
            event.drops.clear();
            event.drops.add(new EntityItem(e.worldObj, e.posX, e.posY, e.posZ, new ItemStack(WoDBetweenlandsBackport.cremains)));
        }
    }
}
