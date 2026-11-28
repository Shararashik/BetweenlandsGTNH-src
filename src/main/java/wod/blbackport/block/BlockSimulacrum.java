package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 3.9.6 simulacrum statue (Deepman, Lake Cavern, Rootman; three models each). 0.127: the effects of the tile entity
 * (Simulacrum.Tile: fuel, window, effects). Meta =
 * variant << 2 | facing (1.12 horizontal index: 0 south, 1 west, 2 north, 3 east; the face looks that way). Breaks
 * when the block below is gone, drops itself (also when mined; stack of 1), with the 1.12 "mysterious distant noise".
 */
public class BlockSimulacrum extends Block {

    public static int renderId = -1;

    /** 0 Deepman, 1 Lake Cavern, 2 Rootman: model set in BlockModels.simulacrum. */
    public final int kind;
    private final String texture;
    @SideOnly(Side.CLIENT)
    public IIcon[] sheets;
    @SideOnly(Side.CLIENT)
    public IIcon eye;

    public BlockSimulacrum(String name, String texture, int kind, Material material, Block.SoundType sound, String tool) {
        super(material);
        this.kind = kind;
        this.texture = texture;
        this.setHardness(10.0F).setResistance(10000.0F / 3.0F); // hardness; 1.12 resistance 10000 (1.12 multiplies by 3)
        this.setStepSound(sound);
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
        this.setBlockBounds(0.15F, 0.0F, 0.15F, 0.85F, 1.0F, 0.85F); // setBlockBounds, 1.12 AABB
        this.setTickRandomly(true); // tickRandomly, as 1.12 (support check)
        this.setHarvestLevel(tool, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.sheets = new IIcon[3];
        for (int i = 0; i < 3; i++) this.sheets[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":simulacrum_" + this.texture + "_" + (i + 1));
        this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":simulacrum_" + this.texture + "_particle");
        this.eye = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":simulacrum_eye");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return this.blockIcon;
    }

    @Override
    public boolean hasTileEntity(int meta) { return true; }

    @Override
    public net.minecraft.tileentity.TileEntity createTileEntity(World world, int meta) { return new Simulacrum.Tile(); }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { // onBlockActivated
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof Simulacrum.Tile)) return false;
        Simulacrum.Tile t = (Simulacrum.Tile) te;
        if (p.capabilities.isCreativeMode && p.isSneaking()) { // creative + sneak: next effect (1.12)
            if (!w.isRemote) {
                t.setEffect((t.effect + 1) % Simulacrum.EFFECTS.length);
                p.addChatComponentMessage(new net.minecraft.util.ChatComponentTranslation("chat.wodblbackport.simulacrum.changedEffect",
                        new net.minecraft.util.ChatComponentTranslation("tooltip.wodblbackport.simulacrum.effect." + Simulacrum.EFFECTS[t.effect])));
            }
            return true;
        }
        if (!w.isRemote) { // 0.131: the window is on the offering table in front of the statue
            OfferingTable.Tile table = t.table();
            if (!t.active) p.addChatComponentMessage(new net.minecraft.util.ChatComponentTranslation("chat.wodblbackport.simulacrum.dormant"));
            else if (table == null) p.addChatComponentMessage(new net.minecraft.util.ChatComponentTranslation("chat.wodblbackport.simulacrum.noTable"));
            else p.openGui(WoDBetweenlandsBackport.instance, wod.blbackport.GuiHandler.SIMULACRUM, w, table.xCoord, table.yCoord, table.zCoord);
        }
        return true;
    }

    /** The effect (and name) of the statue broken last, for getDrops (the tile entity is gone by then). */
    private static final ThreadLocal<int[]> BROKEN = new ThreadLocal<int[]>();
    private static final ThreadLocal<String> BROKEN_NAME = new ThreadLocal<String>();

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // breakBlock
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof Simulacrum.Tile) {
            Simulacrum.Tile t = (Simulacrum.Tile) te;
            if (!w.isRemote) t.dropItems();
            t.ensureInitialised();
            BROKEN.set(new int[]{x, y, z, t.effect, t.active ? 1 : 0});
            BROKEN_NAME.set(t.getCustomName());
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public int getLightValue(net.minecraft.world.IBlockAccess w, int x, int y, int z) { // 0.131: an awake statue glows faintly
        net.minecraft.tileentity.TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof Simulacrum.Tile && ((Simulacrum.Tile) te).working() ? 4 : 0;
    }

    @Override
    public boolean isOpaqueCube() { return false; } // isOpaqueCube

    @Override
    public boolean renderAsNormalBlock() { return false; } // renderAsNormalBlock

    @Override
    public int getRenderType() { return renderId; }

    @Override
    public boolean isSideSolid(net.minecraft.world.IBlockAccess world, int x, int y, int z, ForgeDirection side) { return false; }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List list) { // getSubBlocks
        for (int i = 0; i < 3; i++) list.add(new ItemStack(item, 1, i << 2));
    }

    @Override
    public int damageDropped(int meta) { return meta & 12; } // damageDropped

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(this, 1, world.getBlockMetadata(x, y, z) & 12);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) { // canPlaceBlockAt
        return super.canPlaceBlockAt(world, x, y, z) && world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) { // canBlockStay
        return world.isSideSolid(x, y - 1, z, ForgeDirection.UP);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
        int facing = MathHelper.floor_double(placer.rotationYaw * 4.0F / 360.0F + 0.5D + 2) & 3; // faces the player, as 1.12
        world.setBlockMetadataWithNotify(x, y, z, (stack.getItemDamage() & 12) | facing, 3);
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof Simulacrum.Tile && !world.isRemote) { // 1.12: placed by a player = active, effect from the item
            Simulacrum.Tile t = (Simulacrum.Tile) te;
            t.setEffect(stack.hasTagCompound() ? stack.getTagCompound().getInteger(Simulacrum.NBT_EFFECT) : 0);
            t.active = true;
            if (stack.hasDisplayName()) t.setCustomName(stack.getDisplayName()); // hasDisplayName, getDisplayName
            t.markDirty();
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) { // onNeighborBlockChange
        this.checkSupport(world, x, y, z);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) { // updateTick
        this.checkSupport(world, x, y, z);
    }

    private void checkSupport(World world, int x, int y, int z) {
        if (!world.isRemote && !this.canBlockStay(world, x, y, z)) {
            net.minecraft.tileentity.TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof Simulacrum.Tile) { // keep the effect in the dropped item (the drop comes before breakBlock here)
                Simulacrum.Tile t = (Simulacrum.Tile) te;
                t.ensureInitialised();
                BROKEN.set(new int[]{x, y, z, t.effect, t.active ? 1 : 0});
                BROKEN_NAME.set(t.getCustomName());
            }
            this.dropBlockAsItem(world, x, y, z, world.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
            world.setBlockToAir(x, y, z); // setBlockToAir
        }
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<ItemStack>();
        ItemStack stack = new ItemStack(this, 1, meta & 12);
        int[] b = BROKEN.get();
        boolean wasActive = false;
        if (b != null && b[0] == x && b[1] == y && b[2] == z) {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger(Simulacrum.NBT_EFFECT, b[3]);
            stack.setTagCompound(n);
            String name = BROKEN_NAME.get();
            if (name != null && !name.isEmpty()) stack.setStackDisplayName(name); // setStackDisplayName
            wasActive = b[4] != 0;
            BROKEN.remove();
        }
        drops.add(stack);
        if (!world.isRemote && !wasActive) { // 1.12: the noise only when an inactive statue breaks
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, WoDBetweenlandsBackport.MODID + ":simulacrum.break", 1.0F,
                    0.95F + world.rand.nextFloat() * 0.1F); // playSoundEffect
        }
        return drops;
    }

    /** One stack per item, one name for the three models (as the 1.12 lang). */
    public static class ItemSimulacrum extends ItemBlock {
        public ItemSimulacrum(Block block) {
            super(block);
            this.setMaxDamage(0); // setMaxDamage
            this.setHasSubtypes(true); // setHasSubtypes
            this.setMaxStackSize(1); // setMaxStackSize
        }

        @Override
        public int getMetadata(int damage) { return damage; } // getMetadata

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) { // addInformation: creative only, as 1.12
            if (player == null || !player.capabilities.isCreativeMode) return;
            int e = stack.hasTagCompound() ? stack.getTagCompound().getInteger(Simulacrum.NBT_EFFECT) : 0;
            if (e < 0 || e >= Simulacrum.EFFECTS.length) e = 0;
            list.add(net.minecraft.util.StatCollector.translateToLocalFormatted("tooltip.wodblbackport.simulacrum.effect",
                    net.minecraft.util.StatCollector.translateToLocal("tooltip.wodblbackport.simulacrum.effect." + Simulacrum.EFFECTS[e])));
        }
    }
}
