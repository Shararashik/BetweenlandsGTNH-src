package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import org.lwjgl.opengl.GL11;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;
import wod.blbackport.client.model.BlockModels;
import wod.blbackport.client.model.block.ModelMudBricksAlcove;
import wod.blbackport.tile.TileEntityLootUrn;

/**
 * Port of the 1.12 BlockMudBrickAlcove + TileEntityMudBrickAlcove: a niche in a mud brick wall of the Sludge Worm
 * Dungeon (model ModelMudBricksAlcove, rebuilt from the 3.9.6 bytecode). meta = horizontal facing of the opening
 * (S 0, W 1, N 2, E 3, toward the placer). On placement the tile rolls its greebles (1.12 setUpGreeble): an urn (1 in 3,
 * random type and turn), cobwebs top/bottom, a small and a big candle (each 1/2). Texture by dungeon level
 * (mud_brick_alcove_0..4, levels 0..2 / 3 / 4 / 5 / 6+; the generator sets the level). Left click on an alcove with an
 * urn breaks the urn: its loot (3 slots, BL 1.7.10 pot loot 1..3 if the generator gave none) spills out with the urn
 * break sound, and 1 time in 3 an Ash Sprite comes out (since 0.81). Hardness 0.4, drops nothing.
 */
public class BlockMudBrickAlcove extends Block implements ITileEntityProvider, IBakedBlock {

    @SideOnly(Side.CLIENT)
    private IIcon[] sheets;
    @SideOnly(Side.CLIENT)
    private BakedBlockModel[] parts; // 0 base, 1 top cobweb, 2 bottom cobweb, 3 small candle, 4 big candle

    public BlockMudBrickAlcove() {
        super(Material.rock);
        this.setHardness(0.4F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudBrickAlcove");
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.isBlockContainer = true; // isBlockContainer
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.sheets = new IIcon[5];
        for (int i = 0; i < 5; i++) this.sheets[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_brick_alcove_" + i);
        this.blockIcon = reg.registerIcon("thebetweenlands:mudBrick");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) { return this.blockIcon; }

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int getRenderType() { return DungeonModelBlocks.renderId; }

    @Override
    public int quantityDropped(Random r) { return 0; }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack stack) {
        int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // player looks S 0, W 1, N 2, E 3
        w.setBlockMetadataWithNotify(x, y, z, (dir + 2) & 3, 2); // opening toward the player
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof Tile && !w.isRemote) ((Tile) te).setUpGreeble(w.rand);
    }

    @Override
    public void onBlockClicked(World w, int x, int y, int z, EntityPlayer p) { // onBlockClicked: break the urn
        int meta = w.getBlockMetadata(x, y, z);
        if (breakUrn(w, x, y, z) && w.rand.nextInt(3) == 0) { // 1.12: an Ash Sprite comes out 1 time in 3
            int[] f = front(meta);
            wod.blbackport.entity.dungeon.EntityAshSprite s = new wod.blbackport.entity.dungeon.EntityAshSprite(w);
            s.setLocationAndAngles(x + f[0] + 0.5D, y, z + f[1] + 0.5D, 0.0F, 0.0F);
            s.setBoundOrigin(x + f[0], y, z + f[1]);
            w.spawnEntityInWorld(s);
        }
    }

    /** x/z offset of the block in front of the opening (meta & 3: S 0, W 1, N 2, E 3). */
    public static int[] front(int meta) {
        switch (meta & 3) {
            case 0: return new int[]{0, 1};
            case 1: return new int[]{-1, 0};
            case 2: return new int[]{0, -1};
            default: return new int[]{1, 0};
        }
    }

    /** Breaks the urn in the alcove (loot falls out); false if there is none. Also used by the Barrishee scream. */
    public static boolean breakUrn(World w, int x, int y, int z) {
        if (w.isRemote) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof Tile) || !((Tile) te).hasUrn) return false;
        Tile t = (Tile) te;
        t.rollLootIfNeeded(w.rand);
        for (int i = 0; i < t.getSizeInventory(); i++) {
            ItemStack s = t.getStackInSlotOnClosing(i); // getStackInSlotOnClosing
            if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.4, z + 0.5, s));
        }
        t.hasUrn = false;
        w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(WoDBetweenlandsBackport.lootUrn)); // urn break particles and sound
        w.markBlockForUpdate(x, y, z);
        t.markDirty();
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // breakBlock: spill the contents
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof Tile && !w.isRemote) {
            Tile t = (Tile) te;
            for (int i = 0; i < t.getSizeInventory(); i++) {
                ItemStack s = t.getStackInSlotOnClosing(i);
                if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.4, z + 0.5, s));
            }
        }
        super.breakBlock(w, x, y, z, b, meta);
        w.removeTileEntity(x, y, z);
    }

    @SideOnly(Side.CLIENT)
    private BakedBlockModel[] parts() {
        if (this.parts == null) {
            ModelMudBricksAlcove m = new ModelMudBricksAlcove();
            ModelRenderer[][] sets = {
                    {},
                    {m.cobweb1, m.cobweb2, m.cobweb2b},
                    {m.cobweb2, m.cobweb2b},
                    {m.candle2, m.wicker2, m.drip_texture2},
                    {m.candle1, m.wicker1, m.drip_texture1}};
            ModelRenderer[] special = {m.cobweb1, m.cobweb2, m.cobweb2b, m.candle1, m.wicker1, m.drip_texture1, m.candle2, m.wicker2, m.drip_texture2, m.outcrop_a, m.outcrop_b};
            this.parts = new BakedBlockModel[5];
            for (int k = 0; k < 5; k++) {
                // only the boxes of the set are shown (children of hidden parents are hidden too; the special parts are leaves)
                for (Object o : m.boxList) ((ModelRenderer) o).isHidden = false;
                for (ModelRenderer r : special) r.isHidden = true;
                if (k > 0) {
                    for (Object o : m.boxList) {
                        ModelRenderer r = (ModelRenderer) o;
                        boolean in = false;
                        for (ModelRenderer s : sets[k]) if (s == r) in = true;
                        r.isHidden = !in && !isAncestorOf(r, sets[k]);
                    }
                }
                this.parts[k] = new BakedBlockModel(m, 1.0F);
            }
        }
        return this.parts;
    }

    @SideOnly(Side.CLIENT)
    private static boolean isAncestorOf(ModelRenderer r, ModelRenderer[] set) {
        if (r.childModels == null) return false;
        for (Object c : r.childModels) {
            for (ModelRenderer s : set) if (c == s) return true;
            if (isAncestorOf((ModelRenderer) c, set)) return true;
        }
        return false;
    }

    @SideOnly(Side.CLIENT)
    private int sheetIndex(int level) {
        if (level <= 2) return 0;
        return Math.min(4, level - 2);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
        TileEntity te = w.getTileEntity(x, y, z);
        Tile t = te instanceof Tile ? (Tile) te : null;
        BakedBlockModel[] p = this.parts();
        IIcon sheet = this.sheets[this.sheetIndex(t == null ? 0 : t.dungeonLevel)];
        Tessellator tess = Tessellator.instance;
        float yaw = (meta & 3) * 90.0F; // 1.12 blockstate: north 0, south 180, west 270, east 90 (model opening to the north)
        yaw = new float[]{180.0F, 270.0F, 0.0F, 90.0F}[meta & 3];
        p[0].renderWorld(tess, sheet, x, y, z, yaw, light, 1, 1, 1);
        if (t == null) return true;
        if (t.topWeb) p[1].renderWorld(tess, sheet, x, y, z, yaw, light, 1, 1, 1);
        if (t.bottomWeb) p[2].renderWorld(tess, sheet, x, y, z, yaw, light, 1, 1, 1);
        if (t.smallCandle) p[3].renderWorld(tess, sheet, x, y, z, yaw, light, 1, 1, 1);
        if (t.bigCandle) p[4].renderWorld(tess, sheet, x, y, z, yaw, light, 1, 1, 1);
        if (t.hasUrn && WoDBetweenlandsBackport.lootUrn instanceof BlockLootUrn) {
            int v = Math.min(t.urnType, 2);
            BlockModels.urn(v).renderWorld(tess, ((BlockLootUrn) WoDBetweenlandsBackport.lootUrn).sheets[v], x, y, z, yaw + t.rotationOffset, light, 1, 1, 1);
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderBakedInventory(int meta) {
        GL11.glPushMatrix();
        this.parts()[0].renderInventory(this.sheets[0], 180.0F);
        GL11.glPopMatrix();
    }

    /** 1.12 TileEntityMudBrickAlcove: loot (3 slots, as the loot urn tile) and greebles. */
    public static class Tile extends TileEntityLootUrn {
        public boolean hasUrn, topWeb, bottomWeb, smallCandle, bigCandle, outcrop;
        public int urnType, rotationOffset, dungeonLevel;

        public void setUpGreeble(Random rand) {
            if (rand.nextInt(3) == 0) this.hasUrn = true;
            if (this.hasUrn) {
                this.urnType = rand.nextInt(3);
                this.rotationOffset = rand.nextInt(41) - 20;
            }
            this.topWeb = rand.nextBoolean();
            this.bottomWeb = rand.nextBoolean();
            this.smallCandle = rand.nextBoolean();
            this.bigCandle = rand.nextBoolean();
            this.outcrop = rand.nextBoolean();
            this.markDirty();
            if (this.worldObj != null) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        public void setDungeonLevel(int level) {
            this.dungeonLevel = level;
            this.markDirty();
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setBoolean("has_urn", this.hasUrn);
            n.setInteger("urn_type", this.urnType);
            n.setInteger("rotationOffset", this.rotationOffset);
            n.setBoolean("top_web", this.topWeb);
            n.setBoolean("bottom_web", this.bottomWeb);
            n.setBoolean("small_candle", this.smallCandle);
            n.setBoolean("big_candle", this.bigCandle);
            n.setBoolean("out_crop", this.outcrop);
            n.setInteger("dungeon_level", this.dungeonLevel);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.hasUrn = n.getBoolean("has_urn");
            this.urnType = n.getInteger("urn_type");
            this.rotationOffset = n.getInteger("rotationOffset");
            this.topWeb = n.getBoolean("top_web");
            this.bottomWeb = n.getBoolean("bottom_web");
            this.smallCandle = n.getBoolean("small_candle");
            this.bigCandle = n.getBoolean("big_candle");
            this.outcrop = n.getBoolean("out_crop");
            this.dungeonLevel = n.getInteger("dungeon_level");
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
            if (this.worldObj != null) this.worldObj.func_147479_m(this.xCoord, this.yCoord, this.zCoord); // markBlockForRenderUpdate
        }
    }
}
