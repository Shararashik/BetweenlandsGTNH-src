package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFire;
import net.minecraft.block.BlockPistonBase;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.opengl.GL11;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.JsonBlockModel;
import wod.blbackport.entity.EntityEmberlingShaman;

/**
 * Light tower puzzle of the Sludge Worm Dungeon (3.9.6), part 4.
 * <ul>
 * <li>mudTowerBeamOrigin (1.12 BlockBeamOrigin + TileEntityBeamOrigin): checks for fire at the four braziers
 * origin + (+-3, -1, +-3); with all four lit it becomes active (meta 1, sound beam_activate), spawns four Emberling Shamans
 * at the braziers (every time it turns on) and sends the beam DOWN. Drawn by RenderBeams (inverted crystal prism that turns
 * faster and brightens with each lit brazier; the 1.12 mirror reflection with the stencil buffer is not ported).</li>
 * <li>mudTowerBeamRelay (BlockBeamRelay + TileEntityBeamRelay): meta = 1.12 EnumFacing index (D 0, U 1, N 2, S 3, W 4,
 * E 5) | 8 powered. Right click turns it to the next facing in that order (beam_switch). A powered relay sends the beam
 * along its facing; it powers the relay it hits, and a light tower gate rune door (is_gate_entrance) it hits opens.</li>
 * <li>mudTowerBeamTube (meta = facing; passes the beam only along its axis), mudTowerBeamLensSupports (meta = facing,
 * always passes), energyBarrierMud (unbreakable glowing barrier, passes the beam).</li>
 * </ul>
 * The beam goes up to 14 blocks (the 14th block is hit whatever it is, as in 1.12) and stops at the first block that is not air, a barrier, a lens support or a tube along
 * the beam. The diagonal energy barrier of 1.12 is not ported (the dungeon generator does not place it).
 */
public final class BeamBlocks {

    public static Block origin, relay, tube, lensSupports, barrier;

    private BeamBlocks() {}

    static final int[][] DIR = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
    public static final String[] FACING_NAMES = {"down", "up", "north", "south", "west", "east"};

    public static void register() {
        origin = reg(new Origin(), "mudTowerBeamOrigin");
        relay = reg(new Relay(), "mudTowerBeamRelay");
        tube = reg(new Directional("mudTowerBeamTube", "mud_tower_beam_tube_case", "mud_tower_beam_tube_lens", true), "mudTowerBeamTube");
        lensSupports = reg(new Directional("mudTowerBeamLensSupports", "mud_tower_lens_supports", null, false), "mudTowerBeamLensSupports");
        barrier = reg(new Barrier(), "energyBarrierMud");
        GameRegistry.registerTileEntity(TileOrigin.class, WoDBetweenlandsBackport.MODID + ":mudTowerBeamOrigin");
        GameRegistry.registerTileEntity(TileRelay.class, WoDBetweenlandsBackport.MODID + ":mudTowerBeamRelay");
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, name);
        return b;
    }

    // ---------------------------------------------------------------- beam logic

    /** Blocks the beam passes on its way (1.12 getDistanceToObstruction). */
    static boolean passes(World w, int x, int y, int z, int facing) {
        Block b = w.getBlock(x, y, z);
        if (b.getMaterial() == Material.air) return true; // air
        if (b == barrier || b == lensSupports) return true;
        if (b == tube) {
            int f = w.getBlockMetadata(x, y, z) % 6;
            return f == facing || f == (facing ^ 1);
        }
        return false;
    }

    /** 1.12 getDistanceToObstruction: 1..13 = first obstruction, 14 if none (the block 14 away is then hit, as in 1.12). */
    public static int distance(World w, int x, int y, int z, int facing) {
        int d;
        for (d = 1; d < 14; d++) {
            if (!passes(w, x + DIR[facing][0] * d, y + DIR[facing][1] * d, z + DIR[facing][2] * d, facing)) break;
        }
        return d;
    }

    /** Beam hits a block: power a relay (from the given side) or open a gate rune door. */
    static void hit(World w, int tx, int ty, int tz, int fromFacing) {
        Block b = w.getBlock(tx, ty, tz);
        TileEntity te = w.getTileEntity(tx, ty, tz);
        if (b == relay && te instanceof TileRelay) {
            ((TileRelay) te).setIncoming(fromFacing ^ 1, true);
            int m = w.getBlockMetadata(tx, ty, tz);
            if ((m & 8) == 0) w.setBlockMetadataWithNotify(tx, ty, tz, m | 8, 3);
        } else if (b instanceof BlockDungeonDoorRunes && te instanceof BlockDungeonDoorRunes.Tile) {
            BlockDungeonDoorRunes.Tile door = (BlockDungeonDoorRunes.Tile) te;
            if (door.is_gate_entrance) door.openByBeam();
        }
    }

    /** Beam leaves a block: unpower a relay if nothing else beams it. */
    static void unhit(World w, int tx, int ty, int tz, int fromFacing) {
        if (w.getBlock(tx, ty, tz) != relay) return;
        TileEntity te = w.getTileEntity(tx, ty, tz);
        if (!(te instanceof TileRelay)) return;
        TileRelay r = (TileRelay) te;
        r.setIncoming(fromFacing ^ 1, false);
        int m = w.getBlockMetadata(tx, ty, tz);
        if (!r.isGettingBeamed() && (m & 8) != 0) w.setBlockMetadataWithNotify(tx, ty, tz, m & 7, 3);
    }

    static void sound(World w, int x, int y, int z, String name, float vol, float pitch) {
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, WoDBetweenlandsBackport.MODID + ":" + name, vol, pitch);
    }

    // ---------------------------------------------------------------- origin

    public static class Origin extends Block implements ITileEntityProvider {
        Origin() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudTowerBeamOrigin");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_tower_beam_origin_particle");
            this.setHardness(10.0F).setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setCreativeTab(BLCreativeTabs.blocks);
            this.setBlockBounds(-0.1F, -0.1F, -0.1F, 1.1F, 1.2F, 1.1F);
            this.isBlockContainer = true; // isBlockContainer
        }

        @Override public TileEntity createNewTileEntity(World w, int meta) { return new TileOrigin(); }
        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return -1; }
        @Override public boolean isSideSolid(IBlockAccess w, int x, int y, int z, net.minecraftforge.common.util.ForgeDirection s) { return false; }

        @Override
        public void onBlockHarvested(World w, int x, int y, int z, int meta, EntityPlayer p) { // onBlockHarvested
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileOrigin) ((TileOrigin) te).deactivate();
        }
    }

    public static class TileOrigin extends TileEntity {
        public boolean active;
        public boolean[] braziers = new boolean[4];
        public float prevVisibility, visibility, prevRotation = (float) Math.PI / 4, rotation = (float) Math.PI / 4;
        public static final int[][] BRAZIERS = {{3, -1, 3}, {3, -1, -3}, {-3, -1, 3}, {-3, -1, -3}};

        public boolean litBrazier(int i) {
            return this.worldObj.getBlock(this.xCoord + BRAZIERS[i][0], this.yCoord + BRAZIERS[i][1], this.zCoord + BRAZIERS[i][2]) instanceof BlockFire;
        }

        public int litBraziers() {
            int n = 0;
            for (int i = 0; i < 4; i++) if (this.litBrazier(i)) n++;
            return n;
        }

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            int lit = this.litBraziers();
            if (lit == 4) {
                if (!this.active) {
                    this.active = true;
                    this.sync();
                    if (!w.isRemote) for (int[] b : BRAZIERS) this.spawnEmberling(x + b[0], y + b[1], z + b[2]);
                }
            } else if (this.active) {
                this.active = false;
                this.sync();
            }
            if (!w.isRemote && w.getTotalWorldTime() % 10 == 0) {
                for (int i = 0; i < 4; i++) {
                    boolean l = this.litBrazier(i);
                    if (l && !this.braziers[i]) sound(w, x + BRAZIERS[i][0], y + BRAZIERS[i][1], z + BRAZIERS[i][2], "portal.activate", 0.125F, 0.25F);
                    if (l != this.braziers[i]) {
                        this.braziers[i] = l;
                        this.sync();
                    }
                }
            }
            if (w.isRemote) this.sparks(w, x, y, z, lit);
            this.prevVisibility = this.visibility;
            this.prevRotation = this.rotation;
            this.rotation += lit * 0.0025F;
            float target = 0.2F + 0.8F * lit / 4.0F;
            if (this.visibility < target) this.visibility = Math.min(target, this.visibility + 0.02F);
            else if (this.visibility > target) this.visibility = Math.max(target, this.visibility - 0.02F);
            if (this.active) this.activate();
            else this.deactivate();
        }

        /** Client: green sparks rising from the crystal (more when active), embers drifting from lit braziers to it. */
        private void sparks(World w, int x, int y, int z, int lit) {
            Random r = w.rand;
            boolean on = w.getBlockMetadata(x, y, z) != 0;
            int tries = on ? 2 : (lit > 0 && r.nextInt(5 - lit) == 0 ? 1 : 0);
            for (int i = 0; i < tries; i++) {
                double px = x + 0.5 + (r.nextDouble() - 0.5) * 1.2, py = y + 0.3 + r.nextDouble() * 1.2, pz = z + 0.5 + (r.nextDouble() - 0.5) * 1.2;
                w.spawnParticle("reddust", px, py, pz, 0.01D, 0.86D, 0.51D); // colour of reddust: r, g, b
            }
            if (on && r.nextInt(3) == 0) {
                w.spawnParticle("fireworksSpark", x + 0.5, y - 0.4, z + 0.5, (r.nextDouble() - 0.5) * 0.05, -0.15 - r.nextDouble() * 0.1, (r.nextDouble() - 0.5) * 0.05);
            }
            for (int i = 0; i < 4; i++) {
                if (r.nextInt(6) != 0 || !this.litBrazier(i)) continue;
                double f = r.nextDouble();
                double px = x + 0.5 + BRAZIERS[i][0] * (1 - f), py = y + 0.6 + BRAZIERS[i][1] * (1 - f) + 0.2, pz = z + 0.5 + BRAZIERS[i][2] * (1 - f);
                w.spawnParticle("flame", px, py, pz, -BRAZIERS[i][0] * 0.01, 0.01, -BRAZIERS[i][2] * 0.01);
            }
        }

        private void spawnEmberling(int x, int y, int z) {
            EntityEmberlingShaman e = new EntityEmberlingShaman(this.worldObj);
            e.setLocationAndAngles(x + 0.5D, y, z + 0.5D, 0.0F, 0.0F); // setLocationAndAngles
            e.onSpawnWithEgg(null); // onSpawnWithEgg
            this.worldObj.spawnEntityInWorld(e); // spawnEntityInWorld
        }

        void activate() {
            World w = this.worldObj;
            if (w.isRemote) return;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            if (w.getBlockMetadata(x, y, z) == 0) {
                w.setBlockMetadataWithNotify(x, y, z, 1, 3);
                sound(w, x, y, z, "beam.activate", 1.0F, 1.0F);
            }
            int d = distance(w, x, y, z, 0);
            hit(w, x, y - d, z, 0);
        }

        void deactivate() {
            World w = this.worldObj;
            if (w.isRemote) return;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            if (w.getBlockMetadata(x, y, z) != 0) {
                w.setBlockMetadataWithNotify(x, y, z, 0, 3);
                int d = distance(w, x, y, z, 0);
                unhit(w, x, y - d, z, 0);
            }
        }

        private void sync() {
            if (!this.worldObj.isRemote) this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        @Override
        public void writeToNBT(NBTTagCompound n) { // writeToNBT
            super.writeToNBT(n);
            n.setBoolean("active", this.active);
            for (int i = 0; i < 4; i++) n.setBoolean("beam_" + (i + 1) + "_active", this.braziers[i]);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) { // readFromNBT
            super.readFromNBT(n);
            this.active = n.getBoolean("active");
            for (int i = 0; i < 4; i++) this.braziers[i] = n.getBoolean("beam_" + (i + 1) + "_active");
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
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return INFINITE_EXTENT_AABB; // drawn even when the section of the block is culled (beams reach far)
        }

        @Override
        @SideOnly(Side.CLIENT)
        public double getMaxRenderDistanceSquared() { return 16384.0D; } // getMaxRenderDistanceSquared: 128 blocks
    }

    // ---------------------------------------------------------------- relay

    /** Rotations (blockstate x, y) of the relay per facing: model faces south. */
    static final float[][] RELAY_ROT = {{270, 0}, {90, 0}, {0, 180}, {0, 0}, {0, 90}, {0, 270}};
    /** Tube and lens supports: model points up. */
    static final float[][] AXIS_ROT = {{180, 0}, {0, 0}, {270, 180}, {270, 0}, {270, 90}, {270, 270}};

    public static class Relay extends Block implements ITileEntityProvider, IBakedBlock {
        @SideOnly(Side.CLIENT)
        private JsonBlockModel caseModel, centre, sub;

        Relay() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".mudTowerBeamRelay");
            this.setHardness(10.0F).setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setCreativeTab(BLCreativeTabs.blocks);
            this.isBlockContainer = true;
        }

        @Override public TileEntity createNewTileEntity(World w, int meta) { return new TileRelay(); }
        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return DungeonModelBlocks.renderId; }
        @Override public int getRenderBlockPass() { return 1; } // getRenderBlockPass: also the translucent pass
        @Override public boolean canRenderInPass(int pass) { return true; }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.caseModel = JsonBlockModel.load(reg, "lens_case_model");
            this.centre = JsonBlockModel.load(reg, "lens_crystal_centre");
            this.sub = JsonBlockModel.load(reg, "lens_crystal_subpart");
            this.blockIcon = this.caseModel.anyIcon();
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack s) { // onBlockPlacedBy
            w.setBlockMetadataWithNotify(x, y, z, BlockPistonBase.determineOrientation(w, x, y, z, e), 2); // determineOrientation: toward the placer
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { // onBlockActivated
            if (w.isRemote) return true;
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileRelay) ((TileRelay) te).deactivate();
            int m = w.getBlockMetadata(x, y, z);
            w.setBlockMetadataWithNotify(x, y, z, (m & 8) | (((m & 7) + 1) % 6), 3);
            sound(w, x, y, z, "beam.switch", 0.5F, 1.0F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.9F);
            return true;
        }

        @Override
        public void onBlockHarvested(World w, int x, int y, int z, int meta, EntityPlayer p) { // onBlockHarvested
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileRelay) ((TileRelay) te).deactivate();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            float[] r = RELAY_ROT[(meta & 7) % 6];
            Tessellator t = Tessellator.instance;
            if (ForgeHooksClient.getWorldRenderPass() == 0) {
                this.caseModel.render(t, x, y, z, r[0], r[1], light, 0xFFFFFF);
            } else {
                this.centre.render(t, x, y, z, r[0], r[1], light, 0xFFFFFF);
                for (float[] s : RELAY_ROT) this.sub.render(t, x, y, z, s[0], s[1], light, 0xFFFFFF);
            }
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            Tessellator t = Tessellator.instance;
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            this.caseModel.render(t, -0.5, -0.5, -0.5, 0, 0, 240, 0xFFFFFF);
            this.centre.render(t, -0.5, -0.5, -0.5, 0, 0, 240, 0xFFFFFF);
            for (float[] s : RELAY_ROT) this.sub.render(t, -0.5, -0.5, -0.5, s[0], s[1], 240, 0xFFFFFF);
            t.draw();
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    public static class TileRelay extends TileEntity {
        public boolean active;
        public final boolean[] incoming = new boolean[6]; // 1.12 in_down .. in_east, indexed by EnumFacing

        @Override
        public void updateEntity() {
            World w = this.worldObj;
            boolean powered = (w.getBlockMetadata(this.xCoord, this.yCoord, this.zCoord) & 8) != 0;
            if (powered != this.active) this.active = powered;
            if (this.active) this.activate();
            else this.deactivate();
        }

        public int facing() {
            return (this.worldObj.getBlockMetadata(this.xCoord, this.yCoord, this.zCoord) & 7) % 6;
        }

        void activate() {
            World w = this.worldObj;
            if (w.isRemote) return;
            int f = this.facing(), d = distance(w, this.xCoord, this.yCoord, this.zCoord, f);
            hit(w, this.xCoord + DIR[f][0] * d, this.yCoord + DIR[f][1] * d, this.zCoord + DIR[f][2] * d, f);
        }

        void deactivate() {
            World w = this.worldObj;
            if (w.isRemote) return;
            int f = this.facing(), d = distance(w, this.xCoord, this.yCoord, this.zCoord, f);
            unhit(w, this.xCoord + DIR[f][0] * d, this.yCoord + DIR[f][1] * d, this.zCoord + DIR[f][2] * d, f);
        }

        void setIncoming(int side, boolean on) {
            this.incoming[side] = on;
        }

        public boolean isGettingBeamed() {
            for (boolean b : this.incoming) if (b) return true;
            return false;
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setBoolean("active", this.active);
            for (int i = 0; i < 6; i++) n.setBoolean("in_" + FACING_NAMES[i], this.incoming[i]);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.active = n.getBoolean("active");
            for (int i = 0; i < 6; i++) this.incoming[i] = n.getBoolean("in_" + FACING_NAMES[i]);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return INFINITE_EXTENT_AABB; // drawn even when the section of the block is culled (beams reach far)
        }
    }

    // ---------------------------------------------------------------- tube, lens supports

    public static class Directional extends Block implements IBakedBlock {
        private final String solidName, transName;
        private final boolean opaque;
        @SideOnly(Side.CLIENT)
        private JsonBlockModel solid, trans;

        Directional(String name, String solidName, String transName, boolean opaque) {
            super(Material.rock);
            this.solidName = solidName;
            this.transName = transName;
            this.opaque = opaque;
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setHardness(10.0F).setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        // the tube is opaque in 1.12, but drawn with gaps: keep the neighbours' faces
        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return DungeonModelBlocks.renderId; }
        @Override public int getRenderBlockPass() { return this.transName != null ? 1 : 0; }
        @Override public boolean canRenderInPass(int pass) { return pass == 0 || this.transName != null; }
        @Override public int getLightOpacity() { return this.opaque ? 255 : 0; } // getLightOpacity

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.solid = JsonBlockModel.load(reg, this.solidName);
            if (this.transName != null) this.trans = JsonBlockModel.load(reg, this.transName);
            this.blockIcon = this.solid.anyIcon();
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }

        @Override
        public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { // onBlockPlaced
            return this.transName == null ? (side ^ 1) : meta; // lens supports: facing.getOpposite() of the clicked side
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack s) {
            if (this.transName != null) w.setBlockMetadataWithNotify(x, y, z, BlockPistonBase.determineOrientation(w, x, y, z, e), 2); // tube
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            float[] r = AXIS_ROT[meta % 6];
            Tessellator t = Tessellator.instance;
            if (ForgeHooksClient.getWorldRenderPass() == 0) this.solid.render(t, x, y, z, r[0], r[1], light, 0xFFFFFF);
            else if (this.trans != null) this.trans.render(t, x, y, z, r[0], r[1], light, 0xFFFFFF);
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            Tessellator t = Tessellator.instance;
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            t.startDrawingQuads();
            this.solid.render(t, -0.5, -0.5, -0.5, 0, 0, 240, 0xFFFFFF);
            if (this.trans != null) this.trans.render(t, -0.5, -0.5, -0.5, 0, 0, 240, 0xFFFFFF);
            t.draw();
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    // ---------------------------------------------------------------- energy barrier

    public static class Barrier extends Block {
        Barrier() {
            super(Material.glass); // glass
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".energyBarrierMud");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":mud_dungeon/energy_barrier_mud");
            this.setBlockUnbreakable(); // setBlockUnbreakable
            this.setResistance(6000000.0F);
            this.setLightLevel(0.8F); // setLightLevel
            this.setStepSound(Block.soundTypeGlass); // glass sound
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override public boolean isOpaqueCube() { return false; }
        @Override public int getRenderBlockPass() { return 1; }
        @Override public int quantityDropped(Random r) { return 0; }
        @Override public Item getItemDropped(int m, Random r, int f) { return null; }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) { // shouldSideBeRendered
            return w.getBlock(x, y, z) != this && super.shouldSideBeRendered(w, x, y, z, side);
        }
    }

    // ---------------------------------------------------------------- solver (creative / ops)

    /** One step of a solution: relay position, the facing it needs, how many right clicks from its current facing. */
    public static final class Step {
        public final int x, y, z, facing, clicks;

        Step(int x, int y, int z, int facing, int clicks) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.facing = facing;
            this.clicks = clicks;
        }
    }

    /**
     * Searches the relay facings that bring the beam from the origin at (x, y, z) to a gate rune door. Relays not on the
     * path keep their facing. Null if there is no such path.
     */
    public static List<Step> solve(World w, int x, int y, int z) {
        int d = distance(w, x, y, z, 0);
        List<int[]> path = new ArrayList<int[]>();
        if (!follow(w, x, y - d, z, path, 0)) return null;
        List<Step> steps = new ArrayList<Step>();
        for (int[] p : path) {
            int cur = (w.getBlockMetadata(p[0], p[1], p[2]) & 7) % 6;
            steps.add(new Step(p[0], p[1], p[2], p[3], (p[3] - cur + 6) % 6));
        }
        return steps;
    }

    private static boolean follow(World w, int x, int y, int z, List<int[]> path, int depth) {
        if (depth > 40) return false;
        Block b = w.getBlock(x, y, z);
        TileEntity te = w.getTileEntity(x, y, z);
        if (b instanceof BlockDungeonDoorRunes && te instanceof BlockDungeonDoorRunes.Tile && ((BlockDungeonDoorRunes.Tile) te).is_gate_entrance) return true;
        if (b != relay) return false;
        for (int[] p : path) if (p[0] == x && p[1] == y && p[2] == z) return false;
        int cur = (w.getBlockMetadata(x, y, z) & 7) % 6;
        for (int k = 0; k < 6; k++) { // fewest clicks first
            int f = (cur + k) % 6;
            path.add(new int[]{x, y, z, f});
            int d = distance(w, x, y, z, f);
            if (follow(w, x + DIR[f][0] * d, y + DIR[f][1] * d, z + DIR[f][2] * d, path, depth + 1)) return true;
            path.remove(path.size() - 1);
        }
        return false;
    }

    /** Origins in a box. */
    public static List<int[]> findOrigins(World w, int x0, int y0, int z0, int x1, int y1, int z1) {
        List<int[]> l = new ArrayList<int[]>();
        for (int y = Math.max(0, y0); y <= Math.min(255, y1); y++)
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    if (w.getBlock(x, y, z) == origin) l.add(new int[]{x, y, z});
        return l;
    }
}
