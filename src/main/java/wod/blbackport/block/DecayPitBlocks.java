package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.client.ForgeHooksClient;
import org.lwjgl.opengl.GL11;
import thebetweenlands.entities.mobs.EntityChiromaw;
import thebetweenlands.entities.mobs.EntitySludge;
import thebetweenlands.entities.mobs.EntitySwampHag;
import thebetweenlands.entities.mobs.EntityTermite;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.JsonBlockModel;
import wod.blbackport.entity.EntityShambler;
import wod.blbackport.entity.EntitySmollSludge;
import wod.blbackport.entity.dungeon.EntityDecayPitTarget;
import wod.blbackport.entity.dungeon.EntityLargeSludgeWorm;
import wod.blbackport.entity.dungeon.EntitySludgeJet;
import wod.blbackport.entity.dungeon.EntitySludgeWorm;
import wod.blbackport.entity.dungeon.EntityTinySludgeWorm;
import wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet;
import wod.blbackport.entity.spirit.EntityRootGrabber;

/**
 * Decay Pit of the Sludge Worm Dungeon (1.12 BlockDecayPitControl, BlockDecayPitHangingChain, BlockDecayPitGroundChain,
 * BlockDecayPitInvisibleFloorBlock*), part 7.
 * <ul>
 * <li>decayPitControl (TileControl = 1.12 TileEntityDecayPitControl): looks like compacted mud, light 7, unbreakable.
 * The rotating floor around it is drawn by RenderDecayPit (gear masks, rings turning in opposite directions, the vertical
 * ring wall, the swirling hole). While unplugged: sludge jets come out of the outer ring by turns (1.12 timings), every 80
 * ticks a mob comes out of the hole by the spawn type the target sets (deeper target, harder mobs; not when 5 monsters and
 * 5 Betweenlands mobs are already around), every 2400 ticks a missing sludge turret at the eight wall spots is replaced;
 * entities on the floor turn with the rings (outer ring 0.75 times as fast, the inner one the other way), arrows on it are
 * removed. Spawn type 5 (the target reached the bottom): the plug falls in, the chains break, the invisible floor blocks go
 * away, 10 experience every 5 ticks from tick 40 to 80 and 120 at tick 80, the floor fades out. The 1.12 countdown to the
 * Sludge Menace (part 8) is not run yet: the pit stays plugged and open.</li>
 * <li>decayPitHangingChain (TileHangingChain): compacted mud in the ceiling; four chains hang from its sides down to the
 * target (length set by the target); arrows bounce off them. Broken: the chains pull up and it becomes compacted mud.</li>
 * <li>decayPitGroundChain (TileGroundChain, meta = horizontal facing S0 W1 N2 E3): a lens case on the floor of the four
 * sides with a chain of 5 links rising from it; the links move with the target; broken: the chain falls off link by link
 * and the block goes away.</li>
 * <li>decayPitInvisibleFloor: invisible; collision only in the quarter-block columns of its cell at 4.25 blocks or more
 * from the pit centre (the ring wall between the inner and the outer floor; 1.12 has six blocks with fixed box lists that
 * draw the same circle). The centre is the control block 2 blocks lower, looked up nearby and cached.</li>
 * </ul>
 */
public final class DecayPitBlocks {

    public static Block control, hangingChain, groundChain, invisibleFloor;

    private DecayPitBlocks() {}

    public static void register() {
        control = reg(new Control(), "decayPitControl");
        hangingChain = reg(new HangingChain(), "decayPitHangingChain");
        groundChain = reg(new GroundChain(), "decayPitGroundChain");
        invisibleFloor = reg(new InvisibleFloor(), "decayPitInvisibleFloor");
        GameRegistry.registerTileEntity(TileControl.class, WoDBetweenlandsBackport.MODID + ":decayPitControl");
        GameRegistry.registerTileEntity(TileHangingChain.class, WoDBetweenlandsBackport.MODID + ":decayPitHangingChain");
        GameRegistry.registerTileEntity(TileGroundChain.class, WoDBetweenlandsBackport.MODID + ":decayPitGroundChain");
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, null, name); // no item block, as in 1.12 (ICustomItemBlock null)
        return b;
    }

    static void sound(World w, double x, double y, double z, String name, float vol, float pitch) {
        w.playSoundEffect(x, y, z, WoDBetweenlandsBackport.MODID + ":" + name, vol, pitch);
    }

    // ---------------------------------------------------------------- blocks

    public static class Control extends Block implements ITileEntityProvider {
        Control() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".decayPitControl");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":compacted_mud");
            this.setLightLevel(0.5F);
            this.setBlockUnbreakable(); // setBlockUnbreakable
            this.setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.isBlockContainer = true;
        }

        @Override public TileEntity createNewTileEntity(World w, int meta) { return new TileControl(); }
    }

    public static class HangingChain extends Block implements ITileEntityProvider {
        HangingChain() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".decayPitHangingChain");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":compacted_mud");
            this.setBlockUnbreakable();
            this.setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.isBlockContainer = true;
        }

        @Override public TileEntity createNewTileEntity(World w, int meta) { return new TileHangingChain(); }
    }

    public static class GroundChain extends Block implements ITileEntityProvider, IBakedBlock {
        @SideOnly(Side.CLIENT)
        private JsonBlockModel caseModel, centre, sub;

        GroundChain() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".decayPitGroundChain");
            this.setBlockUnbreakable();
            this.setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.isBlockContainer = true;
        }

        @Override public TileEntity createNewTileEntity(World w, int meta) { return new TileGroundChain(); }
        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return DungeonModelBlocks.renderId; }
        @Override public int getRenderBlockPass() { return 1; }
        @Override public boolean canRenderInPass(int pass) { return true; }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.caseModel = JsonBlockModel.load(reg, "lens_case_model");
            this.centre = JsonBlockModel.load(reg, "lens_crystal_centre");
            this.sub = JsonBlockModel.load(reg, "lens_crystal_subpart");
            this.blockIcon = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/chain_particles");
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            float yaw = (meta & 3) * 90.0F; // blockstate y: south 0, west 90, north 180, east 270
            Tessellator t = Tessellator.instance;
            if (ForgeHooksClient.getWorldRenderPass() == 0) {
                this.caseModel.render(t, x, y, z, 0, yaw, light, 0xFFFFFF);
            } else {
                this.centre.render(t, x, y, z, 0, yaw, light, 0xFFFFFF);
                for (float[] s : BeamBlocks.RELAY_ROT) this.sub.render(t, x, y, z, s[0], s[1], light, 0xFFFFFF);
            }
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {}
    }

    public static class InvisibleFloor extends Block {
        private static final Map<Long, int[]> CENTRES = new HashMap<Long, int[]>();

        InvisibleFloor() {
            super(Material.rock);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".decayPitInvisibleFloor");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":compacted_mud");
            this.setHardness(10.0F).setResistance(2000.0F);
            this.setStepSound(Block.soundTypeStone);
        }

        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return -1; }
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; } // getCollisionBoundingBox (used by the list method below)
        @Override public Item getItemDropped(int meta, Random r, int fortune) { return null; }

        /** Offset (dx, dz) of the pit centre (control block at y - 2) from this block, or null. */
        static int[] centre(IBlockAccess w, int x, int y, int z) {
            long key = ((long) (x & 0x3FFFFFF) << 38) | ((long) (y & 0xFFF) << 26) | (z & 0x3FFFFFF);
            synchronized (CENTRES) {
                if (CENTRES.containsKey(key)) return CENTRES.get(key);
            }
            int[] found = null;
            for (int dx = -5; dx <= 5 && found == null; dx++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (w.getBlock(x + dx, y - 2, z + dz) == control) {
                        found = new int[] {dx, dz};
                        break;
                    }
                }
            }
            synchronized (CENTRES) {
                if (CENTRES.size() > 4096) CENTRES.clear();
                if (found != null) CENTRES.put(key, found);
            }
            return found;
        }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void addCollisionBoxesToList(World w, int x, int y, int z, AxisAlignedBB mask, List list, Entity e) { // addCollisionBoxesToList
            int[] c = centre(w, x, y, z);
            if (c == null) return;
            double cx = c[0] + 0.5D, cz = c[1] + 0.5D; // pit centre relative to this block's corner
            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    double px = i * 0.25D + 0.125D - cx, pz = j * 0.25D + 0.125D - cz;
                    if (px * px + pz * pz < 4.25D * 4.25D) continue;
                    AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(x + i * 0.25D, y, z + j * 0.25D, x + i * 0.25D + 0.25D, y + 1, z + j * 0.25D + 0.25D);
                    if (mask.intersectsWith(bb)) list.add(bb);
                }
            }
        }
    }

    // ---------------------------------------------------------------- tiles

    abstract static class SyncedTile extends TileEntity {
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

        public void updateBlock() {
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord); // markBlockForUpdate
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return INFINITE_EXTENT_AABB; // drawn far outside the block
        }

        @Override
        @SideOnly(Side.CLIENT)
        public double getMaxRenderDistanceSquared() { return 16384.0D; } // getMaxRenderDistanceSquared: 128 blocks
    }

    public static class TileControl extends SyncedTile {
        public float animationTicks, animationTicksPrev, plugDropTicks, plugDropTicksPrev, floorFadeTicks, floorFadeTicksPrev;
        public int spawnType;
        public boolean isPlugged, showFloor = true, spawnDrops;
        public int deathTicks;
        public int tentacleCooldown = 300;
        public boolean playGearSound = true;

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            if (!this.isPlugged) {
                this.animationTicksPrev = this.animationTicks;
                this.animationTicks += 1.0F;
                if (this.animationTicks >= 360.0F) this.animationTicks = this.animationTicksPrev = 0;
                if (!w.isRemote) {
                    int a = (int) this.animationTicks;
                    if (a == 15 || a == 195) { this.jet(x + 5.5D, y + 3, z - 1.5D); this.jet(x - 4.5D, y + 3, z + 2.5D); }
                    if (a == 60 || a == 240) { this.jet(x + 2.5D, y + 3, z - 4.5D); this.jet(x - 1.5D, y + 3, z + 5.5D); }
                    if (a == 105 || a == 285) { this.jet(x - 1.5D, y + 3, z - 4.5D); this.jet(x + 2.5D, y + 3, z + 5.5D); }
                    if (a == 150 || a == 330) { this.jet(x - 4.5D, y + 3, z - 1.5D); this.jet(x + 5.5D, y + 3, z + 2.5D); }
                    long time = w.getTotalWorldTime(); // getTotalWorldTime
                    if (time % 20 == 0) this.updateBlock();
                    if (time % 2400 == 0) {
                        this.turret(4, 12, 11); this.turret(-4, 12, 11);
                        this.turret(11, 12, 4); this.turret(11, 12, -4);
                        this.turret(4, 12, -11); this.turret(-4, 12, -11);
                        this.turret(-11, 12, -4); this.turret(-11, 12, 4);
                    }
                    if (time % 80 == 0) {
                        Entity thing = this.spawned();
                        if (thing != null) {
                            thing.setLocationAndAngles(x + 0.5D, y + 1, z + 0.5D, w.rand.nextFloat() * 360.0F, 0); // setLocationAndAngles
                            w.spawnEntityInWorld(thing);
                        }
                    }
                    if (this.spawnType == 5) {
                        this.isPlugged = true;
                        this.spawnDrops = true;
                        this.removeInvisibleFloor();
                        this.updateBlock();
                        Random r = w.rand;
                        for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            w.playSoundEffect(x + o[0] + 0.5D, y + 6.5D, z + o[1] + 0.5D, "random.anvil_break", 0.5F, 1.0F + (r.nextFloat() - r.nextFloat()) * 0.8F);
                        }
                        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Decay pit at %d %d %d plugged", x, y, z);
                    }
                } else {
                    wod.blbackport.client.DecayPitClient.ambientParticles(this);
                }
                if (this.targetAlive()) this.surfaceCollisions(); // 0.92: no turning once the target is gone (a stale client tile kept turning the player)
            }

            if (this.isPlugged) {
                this.plugDropTicksPrev = this.plugDropTicks;
                this.floorFadeTicksPrev = this.floorFadeTicks;
                if (w.isRemote && this.plugDropTicks <= 0.8F) {
                    for (int[] o : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) wod.blbackport.client.DecayPitClient.chainBreakParticles(w, x + o[0], y + 6, z + o[1]);
                }
                if (this.plugDropTicks <= 1.6F) this.plugDropTicks += 0.2F;
                if (Math.abs(this.plugDropTicks - 0.6F) < 0.01F && !w.isRemote) sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "decayPit.plugLock", 1.0F, 1.0F);
                if (this.plugDropTicks > 1.6F && this.plugDropTicks <= 2) this.plugDropTicks += 0.1F;
                if (this.plugDropTicks >= 2 && this.showFloor) this.floorFadeTicks += 0.025F;
                if (this.floorFadeTicks >= 1 && this.showFloor && !w.isRemote) {
                    this.showFloor = false;
                    this.updateBlock();
                }
            }

            if (!w.isRemote && this.spawnDrops) {
                this.deathTicks++;
                if (this.deathTicks > 40 && this.deathTicks % 5 == 0) this.xp(10);
                if (this.deathTicks == 80) this.xp(120);
                if (this.deathTicks > 120) {
                    this.spawnDrops = false;
                    this.updateBlock();
                }
                this.markDirty();
            }

            if (w.isRemote && !this.isPlugged && this.playGearSound) {
                wod.blbackport.client.DecayPitClient.playGears(this);
                this.playGearSound = false;
            }
            if (this.isPlugged && !this.showFloor && this.tentacleCooldown >= 0) this.countdown();
        }

        public int plugJump, plugJumpPrev;
        public float plugRotation;

        /** 1.12: 300 ticks after the floor is gone the Sludge Menace breaks out of the plug (part 8, 0.89). */
        private void countdown() {
            World w = this.worldObj;
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            int c = this.tentacleCooldown;
            if (!w.isRemote) {
                this.tentacleCooldown = --c;
                this.markDirty();
                if (c == 100 || c == 59 || c == 29 || c == 1) this.updateBlock();
                if ((c % 30 == 0 || c % 33 == 0) && c <= 270 && c > 150)
                    sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "decayPit.fall", c * 0.004F * 0.25F, 0.5F + c * 0.004F * 0.5F);
                if (c == 150) sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "worm.splat", 0.125F, 0.3F);
                if (c == 60 || c == 30) {
                    sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "decayPit.plugLock", 0.5F, 1.0F);
                    sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "wall.slam", 1.0F, 0.75F);
                    this.updateBlock();
                }
                if (c == 0) {
                    sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "wall.slam", 1.0F, 0.75F);
                    sound(w, x + 0.5D, y + 0.5D, z + 0.5D, "sludgeMenace.spawn", 1.0F, 1.0F);
                    w.setBlock(x, y, z, thebetweenlands.blocks.BLBlockRegistry.betweenstoneTiles, 0, 3); // 1.12: glowing betweenstone tiles
                    wod.blbackport.entity.dungeon.EntitySludgeMenace menace = new wod.blbackport.entity.dungeon.EntitySludgeMenace(w);
                    menace.anchorUp(x, y, z);
                    w.spawnEntityInWorld(menace);
                    cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Menace let out of the decay pit at %d %d %d", x, y, z);
                    return;
                }
            } else {
                if (c <= 100) wod.blbackport.client.DecayPitClient.ambientParticles(this);
                this.plugJumpPrev = this.plugJump;
                if (this.plugJump > 0) this.plugJump--;
                if (c == 60 || c == 30 || c == 1) {
                    this.plugJump = 2 + w.rand.nextInt(5);
                    this.plugRotation = (w.rand.nextFloat() - w.rand.nextFloat()) * 5.0F;
                }
            }
        }

        private void xp(int xp) {
            while (xp > 0) {
                int drop = EntityXPOrb.getXPSplit(xp); // getXPSplit
                xp -= drop;
                this.worldObj.spawnEntityInWorld(new EntityXPOrb(this.worldObj, this.xCoord + 0.5D, this.yCoord + 3.0D, this.zCoord + 0.5D, drop));
            }
        }

        private void jet(double px, double py, double pz) {
            World w = this.worldObj;
            EntitySludgeJet jet = new EntitySludgeJet(w);
            jet.setPosition(px, py, pz);
            w.spawnEntityInWorld(jet);
            sound(w, px, py, pz, "decayPit.jet", 1.0F, 0.8F + w.rand.nextFloat() * 0.5F);
        }

        private void turret(int ox, int oy, int oz) {
            World w = this.worldObj;
            int cx = this.xCoord + ox, cy = this.yCoord + oy, cz = this.zCoord + oz;
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx, cy, cz, cx + 1, cy + 1, cz + 1);
            if (w.getEntitiesWithinAABB(EntityTriggeredSludgeWallJet.class, box).isEmpty()) {
                EntityTriggeredSludgeWallJet jet = new EntityTriggeredSludgeWallJet(w);
                jet.setPosition(cx + 0.5D, cy, cz + 0.5D);
                w.spawnEntityInWorld(jet);
            }
        }

        private void removeInvisibleFloor() {
            World w = this.worldObj;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int bx = this.xCoord + dx, by = this.yCoord + 2, bz = this.zCoord + dz;
                    if (w.getBlock(bx, by, bz) == invisibleFloor) w.setBlockToAir(bx, by, bz); // setBlockToAir
                }
            }
        }

        private Entity spawned() {
            World w = this.worldObj;
            if (w.difficultySetting == EnumDifficulty.PEACEFUL) return null;
            if (w.getClosestPlayer(this.xCoord + 0.5D, this.yCoord + 2, this.zCoord + 0.5D, 32.0D) == null) return null; // a player within 32 blocks
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(this.xCoord - 12, this.yCoord, this.zCoord - 12,
                    this.xCoord + 13, this.yCoord + 13, this.zCoord + 13);
            int mobs = 0, bl = 0;
            for (Object o : w.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                // 0.86: the sludge turrets of the walls (8, inside this box) and egg sacs are not counted: here they are
                // monsters and Betweenlands mobs, so with them the pit never let anything out
                if (o instanceof EntityTriggeredSludgeWallJet || o instanceof wod.blbackport.entity.dungeon.EntityTinyWormEggSac) continue;
                if (o instanceof IMob) mobs++;
                if (o instanceof IEntityBL) bl++;
            }
            if (mobs >= 5 && bl >= 5) return null;
            Random r = w.rand;
            switch (this.spawnType) {
                // 0.92 (author): only dungeon creatures; 1.12 has termites, chiromaws, swamp hags and old sludges here
                case 0: return r.nextBoolean() ? new EntityTinySludgeWorm(w) : r.nextBoolean() ? new EntitySmollSludge(w) : r.nextBoolean() ? new EntityTinySludgeWorm(w) : new EntityLargeSludgeWorm(w);
                case 1: return r.nextBoolean() ? new EntitySludgeWorm(w) : r.nextBoolean() ? new EntitySmollSludge(w) : new EntityLargeSludgeWorm(w);
                case 2: return r.nextBoolean() ? new EntitySmollSludge(w) : r.nextBoolean() ? new EntitySludgeWorm(w) : new EntityLargeSludgeWorm(w);
                case 3: return r.nextBoolean() ? new EntitySludgeWorm(w) : r.nextBoolean() ? new EntitySmollSludge(w) : new EntityLargeSludgeWorm(w); // 0.93: no Shamblers (author)
                case 4: return new EntityLargeSludgeWorm(w);
                default: return null;
            }
        }

        /** The decay pit target still hangs over this control (16 blocks up, 4 around). */
        private boolean targetAlive() {
            int x = this.xCoord, y = this.yCoord, z = this.zCoord;
            return !this.worldObj.getEntitiesWithinAABB(EntityDecayPitTarget.class, AxisAlignedBB.getBoundingBox(x - 4, y, z - 4, x + 5, y + 16, z + 5)).isEmpty();
        }

        public float distance(Entity e) {
            float dx = (float) (this.xCoord + 0.5D - e.posX), dy = (float) (this.yCoord + 2.0D - e.posY), dz = (float) (this.zCoord + 0.5D - e.posZ);
            return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        /** 1.12 checkSurfaceCollisions: entities on the floor turn with the rings. */
        private void surfaceCollisions() {
            World w = this.worldObj;
            AxisAlignedBB floor = AxisAlignedBB.getBoundingBox(this.xCoord - 7, this.yCoord + 2 - 0.0625D, this.zCoord - 7,
                    this.xCoord + 8, this.yCoord + 3 + 0.0625D, this.zCoord + 8);
            double cx = this.xCoord + 0.5D, cz = this.zCoord + 0.5D;
            for (Object o : w.getEntitiesWithinAABB(Entity.class, floor)) {
                Entity e = (Entity) o;
                if (e.isDead || e instanceof EntitySludgeJet || e instanceof EntityRootGrabber || e instanceof IEntityBL
                        || e instanceof EntityDecayPitTarget || e instanceof thebetweenlands.entities.EntityShockwaveBlock) continue;
                if (e instanceof EntityArrow) e.setDead();
                boolean reverse = false;
                float d = this.distance(e), hw = e.width * 0.5F;
                if (d >= 4.25F - hw && d <= 7.0F + hw) {
                    if (e.posY <= this.yCoord + 3.0D) {
                        e.motionX = 0;
                        e.motionY = 0.1D;
                        e.motionZ = 0;
                    } else if (e.motionY < 0) {
                        e.motionY = 0;
                        if (w.isRemote) wod.blbackport.client.DecayPitClient.jumpIfKeyDown(e);
                    }
                }
                if (d < 4.25F - hw && d >= 2.5F + hw && e.posY <= this.yCoord + 2.0D + 0.0625D) {
                    reverse = true;
                    if (w.isRemote) wod.blbackport.client.DecayPitClient.jumpIfKeyDown(e);
                }
                if (d >= 2.5F + hw) {
                    double ox = e.posX - cx, oz = e.posZ - cz, dist = Math.sqrt(ox * ox + oz * oz);
                    if (dist < 1.0E-4) continue;
                    double speed = 2 * Math.PI * dist / 360.0D * (reverse ? 1.0D : 0.75D);
                    // (0, 1, 0) x offset = (oz, 0, -ox)
                    double px = oz / dist * speed, pz = -ox / dist * speed;
                    if (reverse) { px = -px; pz = -pz; }
                    if (!w.isRemote || e instanceof EntityPlayer) e.moveEntity(px, 0, pz); // moveEntity
                }
            }
        }

        public boolean isUnplugged() { return !this.isPlugged; }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setFloat("animationTicks", this.animationTicks);
            n.setInteger("spawnType", this.spawnType);
            n.setFloat("plugDropTicks", this.plugDropTicks);
            n.setBoolean("plugged", this.isPlugged);
            n.setBoolean("showFloor", this.showFloor);
            n.setBoolean("spawnDrops", this.spawnDrops);
            n.setInteger("deathTicks", this.deathTicks);
            n.setInteger("tentacleCountdown", this.tentacleCooldown);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.animationTicks = n.getFloat("animationTicks");
            this.spawnType = n.getInteger("spawnType");
            this.plugDropTicks = n.getFloat("plugDropTicks");
            this.isPlugged = n.getBoolean("plugged");
            this.showFloor = !n.hasKey("showFloor") || n.getBoolean("showFloor");
            this.spawnDrops = n.getBoolean("spawnDrops");
            this.deathTicks = n.getInteger("deathTicks");
            this.tentacleCooldown = n.hasKey("tentacleCountdown") ? n.getInteger("tentacleCountdown") : 300;
        }
    }

    /** Arrows that touch a chain box are put back and bounce (1.12 checkCollisions). */
    static void bounceArrows(World w, AxisAlignedBB box) {
        for (Object o : w.getEntitiesWithinAABB(EntityArrow.class, box)) {
            EntityArrow a = (EntityArrow) o;
            a.setPosition(a.prevPosX, a.prevPosY, a.prevPosZ); // setPosition (back to where it was)
            a.motionX *= -0.1D;
            a.motionY *= -0.1D;
            a.motionZ *= -0.1D;
            a.rotationYaw += 180.0F;
            a.prevRotationYaw += 180.0F;
            w.playSoundEffect(a.posX, a.posY, a.posZ, "random.anvil_land", 0.5F, 3.0F);
        }
    }

    public static class TileHangingChain extends SyncedTile {
        public static final float MOVE_UNIT = 0.0078125F;
        public int animationTicksChain, animationTicksChainPrev, progress;
        public boolean moving, slow, broken, playChainSound = true;

        @Override
        public void updateEntity() {
            World w = this.worldObj;
            this.animationTicksChainPrev = this.animationTicksChain;
            if (this.moving) this.animationTicksChain += this.slow ? 1 : this.broken ? 32 : 8;
            if (this.broken && this.progress > -512) this.progress -= 32;
            if (this.broken && this.progress <= -512 && !w.isRemote) {
                w.setBlock(this.xCoord, this.yCoord, this.zCoord, WoDBetweenlandsBackport.compactedMud, 0, 3);
                return;
            }
            float len = 2.0F + this.progress * MOVE_UNIT;
            if (!w.isRemote) {
                bounceArrows(w, this.chainBox(1, 0, len));
                bounceArrows(w, this.chainBox(-1, 0, len));
                bounceArrows(w, this.chainBox(0, 1, len));
                bounceArrows(w, this.chainBox(0, -1, len));
            }
            if (this.animationTicksChainPrev >= 128) {
                this.animationTicksChain = this.animationTicksChainPrev = 0;
                if (!this.broken) this.moving = false;
            }
            if (this.animationTicksChainPrev == 0 && this.moving && this.slow) this.playChainSound = true;
            if (w.isRemote && this.playChainSound && this.moving && !this.broken) {
                wod.blbackport.client.DecayPitClient.playChain(this);
            }
            this.playChainSound = false;
        }

        AxisAlignedBB chainBox(double ox, double oz, float len) {
            return AxisAlignedBB.getBoundingBox(this.xCoord + ox + 0.1875D, this.yCoord - len, this.zCoord + oz + 0.1875D,
                    this.xCoord + ox + 0.8125D, this.yCoord, this.zCoord + oz + 0.8125D);
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("animationTicksChain", this.animationTicksChain);
            n.setInteger("animationTicksChainPrev", this.animationTicksChainPrev);
            n.setInteger("progress", this.progress);
            n.setBoolean("broken", this.broken);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.animationTicksChain = n.getInteger("animationTicksChain");
            this.animationTicksChainPrev = n.getInteger("animationTicksChainPrev");
            this.progress = n.getInteger("progress");
            this.broken = n.getBoolean("broken");
        }
    }

    public static class TileGroundChain extends SyncedTile {
        public int animationTicksChain, animationTicksChainPrev, length = 5, breakTimer;
        public boolean moving, slow, raising, broken;

        @Override
        public void updateEntity() {
            World w = this.worldObj;
            this.animationTicksChainPrev = this.animationTicksChain;
            if (this.moving) this.animationTicksChain += this.slow ? 1 : this.broken ? 32 : 8;
            if (!w.isRemote) {
                bounceArrows(w, AxisAlignedBB.getBoundingBox(this.xCoord + 0.5D - 0.3125D, this.yCoord, this.zCoord + 0.5D - 0.3125D,
                        this.xCoord + 0.5D + 0.3125D, this.yCoord + 5, this.zCoord + 0.5D + 0.3125D));
            }
            if (this.animationTicksChainPrev >= 128) {
                this.animationTicksChain = this.animationTicksChainPrev = 0;
                if (!this.broken) this.moving = false;
            }
            if (!w.isRemote && this.broken) {
                this.breakTimer++;
                if (this.breakTimer > 32 && this.breakTimer % 4 == 0) {
                    this.length--;
                    this.updateBlock();
                }
                if (this.length <= 0) w.setBlockToAir(this.xCoord, this.yCoord, this.zCoord);
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("animationTicksChain", this.animationTicksChain);
            n.setInteger("animationTicksChainPrev", this.animationTicksChainPrev);
            n.setInteger("length", this.length);
            n.setBoolean("broken", this.broken);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.animationTicksChain = n.getInteger("animationTicksChain");
            this.animationTicksChainPrev = n.getInteger("animationTicksChainPrev");
            this.length = n.hasKey("length") ? n.getInteger("length") : 5;
            this.broken = n.getBoolean("broken");
        }
    }
}
