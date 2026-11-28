package wod.blbackport.block;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumAction;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.config.Configuration;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.block.ModelWaystone;
import wod.blbackport.world.BackportDecorator;

/**
 * 3.9.6 Menhir (BlockWaystone + TileEntityWaystone + WorldGenWaystone) and Bone Wayfinder (ItemBoneWayfinder).
 * Menhir: three blocks (meta bits 0-1 part: 0 bottom, 1 middle, 2 top; bit 2 active), the 1.12 model drawn from the bottom
 * block, turned by its rotation, inactive or active texture plus the grass overlay in the biome grass colour; active it
 * gives light 8 and depth particles. Author: menhirs can be neither broken nor moved (unbreakable in survival, explosion
 * proof, pistons cannot push them; a creative player can remove one) and work only in the Betweenlands.
 * Generation (1.12 WorldGenWaystone): one candidate per 128 x 128 region of the Betweenlands (seeded from the region and
 * the world seed), in its central 64 x 64; stands on mixed ground with three free non-liquid blocks above. Log
 * "[WoDBLBackport] Menhir at x y z".
 * Bone Wayfinder (10 uses, uncommon, specials tab): right click on a menhir in the Betweenlands activates it and links the
 * wayfinder (NBT "link"); held (5 s, like a bow) it teleports the player to a free spot within 8 blocks of the linked active
 * menhir (no further than 24 from it), if under the open sky (from the second second), not hurt, and paying 1 XP point every
 * 3 ticks for the first 3 seconds (1.12; creative free); then Blindness 3 s and 1 use. Only in the Betweenlands. Loot as
 * 1.12: underground ruins pots, sunken idol head chests, Sludge Worm Dungeon chests. No repair (1.12 repairs it at the BL
 * repair table, not ported).
 */
public final class Waystone {

    public static Block waystone;
    public static Item wayfinder;
    public static boolean generate = true;

    private Waystone() {}

    public static void loadConfig(Configuration c) {
        generate = c.getBoolean("Menhirs", "worldgen", true, "3.9.6 menhirs (waystones): one candidate per 128 x 128 blocks of the Betweenlands.");
    }

    public static void register() {
        waystone = GameRegistry.registerBlock(new WaystoneBlock(), "waystone");
        GameRegistry.registerTileEntity(Tile.class, WoDBetweenlandsBackport.MODID + ":waystone");
        wayfinder = new Wayfinder();
        GameRegistry.registerItem(wayfinder, "boneWayfinder");
        GameRegistry.registerWorldGenerator(new Generator(), 15);
    }

    static boolean inBetweenlands(World w) { return w.provider instanceof WorldProviderBetweenlands; }

    static int part(int meta) { return meta & 3; }

    static boolean active(int meta) { return (meta & 4) != 0; }

    /** Bottom of the menhir the block belongs to, or -1 (y). */
    static int bottomY(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) != waystone) return -1;
        return y - part(w.getBlockMetadata(x, y, z));
    }

    static boolean isValid(World w, int x, int by, int z) {
        for (int i = 0; i < 3; i++) {
            if (w.getBlock(x, by + i, z) != waystone || part(w.getBlockMetadata(x, by + i, z)) != i) return false;
        }
        return true;
    }

    static void setActive(World w, int x, int by, int z, boolean on) {
        for (int i = 0; i < 3; i++) w.setBlockMetadataWithNotify(x, by + i, z, i | (on ? 4 : 0), 3);
    }

    /** Places a menhir (bottom at by), rotation in degrees. */
    public static void place(World w, int x, int by, int z, float rotation) {
        w.setBlock(x, by, z, waystone, 0, 2);
        w.setBlock(x, by + 1, z, waystone, 1, 2);
        w.setBlock(x, by + 2, z, waystone, 2, 2);
        TileEntity te = w.getTileEntity(x, by, z);
        if (te instanceof Tile) ((Tile) te).rotation = rotation;
    }

    // --------------------------------------------------------------------------------------------- block

    public static class WaystoneBlock extends BlockContainer {
        public WaystoneBlock() {
            super(Material.rock);
            this.setBlockUnbreakable(); // setBlockUnbreakable (author: menhirs cannot be broken)
            this.setResistance(6000000.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".waystone");
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) { return part(meta) == 0 ? new Tile() : null; }

        @Override
        public boolean hasTileEntity(int meta) { return part(meta) == 0; }

        @Override
        public int getRenderType() { return -1; }

        @Override
        public boolean isOpaqueCube() { return false; }

        @Override
        public boolean renderAsNormalBlock() { return false; }

        @Override
        public int getMobilityFlag() { return 2; } // getMobilityFlag: pistons cannot move it

        @Override
        public int getLightValue(net.minecraft.world.IBlockAccess w, int x, int y, int z) { return active(w.getBlockMetadata(x, y, z)) ? 8 : 0; }

        @Override
        public boolean canEntityDestroy(net.minecraft.world.IBlockAccess w, int x, int y, int z, net.minecraft.entity.Entity e) { return false; }

        @Override
        public int quantityDropped(Random r) { return 0; } // no drops

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) { this.blockIcon = reg.registerIcon("thebetweenlands:betweenstone"); }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) { // canPlaceBlockAt: room for three
            return super.canPlaceBlockAt(w, x, y, z) && w.getBlock(x, y + 1, z).isReplaceable(w, x, y + 1, z)
                    && w.getBlock(x, y + 2, z).isReplaceable(w, x, y + 2, z);
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // the item places the bottom
            place(w, x, y, z, MathHelper.wrapAngleTo180_float(placer.rotationYaw + 180.0F));
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // removed (creative): the other parts go too
            int by = y - part(meta);
            super.breakBlock(w, x, y, z, b, meta);
            for (int i = 0; i < 3; i++) {
                if (by + i != y && w.getBlock(x, by + i, z) == this) w.setBlockToAir(x, by + i, z);
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random r) { // 1.12: 16 depth particles around an active one
            int meta = w.getBlockMetadata(x, y, z);
            if (!active(meta) || part(meta) != 0) return;
            for (int i = 0; i < 16; i++) {
                double px = x + 0.5D + (r.nextBoolean() ? -1 : 1) * Math.pow(r.nextFloat(), 2) * 16.0D;
                double pz = z + 0.5D + (r.nextBoolean() ? -1 : 1) * Math.pow(r.nextFloat(), 2) * 16.0D;
                w.spawnParticle("depthsuspend", px, y + r.nextFloat() * 6.0F - 3.0D, pz, 0, 0.2D, 0);
            }
        }
    }

    public static class Tile extends TileEntity {
        public float rotation;

        @Override
        public boolean canUpdate() { return false; }

        @Override
        public void readFromNBT(NBTTagCompound n) { super.readFromNBT(n); this.rotation = n.getFloat("rotation"); }

        @Override
        public void writeToNBT(NBTTagCompound n) { super.writeToNBT(n); n.setFloat("rotation", this.rotation); }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 0, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) { this.readFromNBT(pkt.func_148857_g()); }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return AxisAlignedBB.getBoundingBox(this.xCoord - 1, this.yCoord, this.zCoord - 1, this.xCoord + 2, this.yCoord + 3, this.zCoord + 2);
        }
    }

    /** 1.12 RenderWaystone: the model from the bottom block, then the grass overlay in the biome colour. */
    @SideOnly(Side.CLIENT)
    public static class Renderer extends TileEntitySpecialRenderer {
        private static final ResourceLocation ACTIVE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/waystone_active.png");
        private static final ResourceLocation INACTIVE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/waystone_inactive.png");
        private static final ResourceLocation GRASS = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/tiles/waystone_grass.png");
        private final ModelWaystone model = new ModelWaystone();

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof Tile)) return;
            boolean on = active(te.getBlockMetadata());
            GL11.glPushMatrix();
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glTranslated(x + 0.5D, y + 1.5D, z + 0.5D);
            GL11.glScalef(1, -1, -1);
            GL11.glRotatef(((Tile) te).rotation, 0, 1, 0);
            this.bindTexture(on ? ACTIVE : INACTIVE);
            this.model.render();
            int c = te.getWorldObj() != null ? te.getWorldObj().getBiomeGenForCoords(te.xCoord, te.zCoord).getBiomeGrassColor(te.xCoord, te.yCoord, te.zCoord) : 0x88AA55; // biome grass colour
            this.bindTexture(GRASS);
            GL11.glColor4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1);
            GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glPolygonOffset(-3.0F, -3.0F);
            this.model.render();
            GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glDisable(GL12.GL_RESCALE_NORMAL);
            GL11.glPopMatrix();
        }
    }

    // --------------------------------------------------------------------------------------------- wayfinder

    public static class Wayfinder extends Item {
        public Wayfinder() {
            this.setMaxDamage(10);
            this.setMaxStackSize(1);
            this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".boneWayfinder");
            this.setTextureName(WoDBetweenlandsBackport.MODID + ":misc/bone_wayfinder");
            this.setCreativeTab(BLCreativeTabs.specials);
        }

        static int[] link(ItemStack s) {
            if (!s.hasTagCompound() || !s.getTagCompound().hasKey("link")) return null;
            return s.getTagCompound().getIntArray("link");
        }

        @Override
        public EnumRarity getRarity(ItemStack s) { return EnumRarity.uncommon; }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean hasEffect(ItemStack s) { return link(s) != null; } // hasEffect

        @Override
        public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz) { // onItemUse: link
            int by = bottomY(w, x, y, z);
            if (by < 0) return false;
            if (!w.isRemote && inBetweenlands(w) && isValid(w, x, by, z)) {
                setActive(w, x, by, z, true);
                if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
                s.getTagCompound().setIntArray("link", new int[]{x, by, z});
                w.playSoundEffect(x + 0.5D, by + 1.5D, z + 0.5D, "random.orb", 0.8F, 0.6F);
            }
            return true;
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) { // onItemRightClick: hold to travel
            if (link(s) != null && s.getItemDamage() < s.getMaxDamage()) p.setItemInUse(s, this.getMaxItemUseDuration(s)); // setItemInUse
            return s;
        }

        @Override
        public int getMaxItemUseDuration(ItemStack s) { return 100; }

        @Override
        public EnumAction getItemUseAction(ItemStack s) { return EnumAction.bow; }

        @Override
        public void onUsingTick(ItemStack s, EntityPlayer p, int count) {
            World w = p.worldObj;
            if (w.isRemote) {
                Random r = w.rand;
                int n = MathHelper.clamp_int(60 - count, 1, 60);
                for (int i = 0; i < n; i++) {
                    w.spawnParticle("depthsuspend", p.posX + (r.nextBoolean() ? -1 : 1) * Math.pow(r.nextFloat(), 2) * 6.0D,
                            p.posY + r.nextFloat() * 4.0F - 2.0D, p.posZ + (r.nextBoolean() ? -1 : 1) * Math.pow(r.nextFloat(), 2) * 6.0D, 0, 0.2D, 0);
                }
                return;
            }
            if (count < 80 && !w.canBlockSeeTheSky(MathHelper.floor_double(p.posX), MathHelper.floor_double(p.posY), MathHelper.floor_double(p.posZ))) {
                p.addChatMessage(new ChatComponentTranslation("chat.wodblbackport.boneWayfinder.skyObstructed"));
                this.stop(p);
                return;
            }
            if (p.hurtTime > 0) { this.stop(p); return; } // hurtTime
            if (!p.capabilities.isCreativeMode && count < 60 && p.ticksExisted % 3 == 0 && !removeXp(p, 1)) { this.stop(p); return; }
            if (count < 90 && count % 20 == 0) {
                w.playSoundEffect(p.posX, p.posY, p.posZ, "portal.travel", 0.05F + 0.4F * MathHelper.clamp_int(80 - count, 1, 80) / 80.0F, 0.9F + w.rand.nextFloat() * 0.2F);
            }
        }

        private void stop(EntityPlayer p) {
            p.clearItemInUse(); // clearItemInUse
            p.worldObj.playSoundEffect(p.posX, p.posY, p.posZ, "random.fizz", 1.0F, 1.0F);
        }

        @Override
        public ItemStack onEaten(ItemStack s, World w, EntityPlayer p) { // onEaten: travel
            int[] l = link(s);
            if (w.isRemote || l == null || s.getItemDamage() >= s.getMaxDamage()) return s;
            if (!inBetweenlands(w) || !isValid(w, l[0], l[1], l[2]) || !active(w.getBlockMetadata(l[0], l[1], l[2]))) {
                p.addChatMessage(new ChatComponentTranslation("chat.wodblbackport.waystone.obstructed"));
                return s;
            }
            int[] spot = spotNear(w, l[0], l[1], l[2], 8);
            if (spot == null || Math.sqrt((spot[0] - l[0]) * (spot[0] - l[0]) + (spot[2] - l[2]) * (spot[2] - l[2])) > 24) {
                p.addChatMessage(new ChatComponentTranslation("chat.wodblbackport.waystone.obstructed"));
                return s;
            }
            thunder(w, p.posX, p.posY, p.posZ);
            if (p instanceof EntityPlayerMP) ((EntityPlayerMP) p).playerNetServerHandler.setPlayerLocation(spot[0] + 0.5D, spot[1], spot[2] + 0.5D, p.rotationYaw, p.rotationPitch); // setPlayerLocation
            p.fallDistance = 0;
            thunder(w, spot[0] + 0.5D, spot[1], spot[2] + 0.5D);
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 60));
            s.damageItem(1, p);
            return s;
        }

        private static void thunder(World w, double x, double y, double z) {
            w.playSoundEffect(x, y, z, "ambient.weather.thunder", 0.75F, 0.75F);
            w.playSoundEffect(x, y, z, "portal.trigger", 0.3F, 1.0F);
        }

        /** 1.12 PlayerRespawnHandler.getSpawnPointNearPos: a solid block with two free blocks above, nearest first. */
        static int[] spotNear(World w, int x, int y, int z, int r) {
            int[] best = null;
            double bestD = Double.MAX_VALUE;
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++)
                    for (int dy = -r; dy <= r; dy++) {
                        int px = x + dx, py = y + dy, pz = z + dz;
                        if (w.getBlock(px, py, pz) == waystone) continue;
                        if (!w.getBlock(px, py - 1, pz).getMaterial().isSolid()) continue; // isSolid
                        if (!w.getBlock(px, py, pz).getMaterial().isReplaceable() && !w.isAirBlock(px, py, pz)) continue; // replaceable
                        if (!w.isAirBlock(px, py + 1, pz) && !w.getBlock(px, py + 1, pz).getMaterial().isReplaceable()) continue;
                        if (w.getBlock(px, py, pz).getMaterial().isLiquid()) continue; // not in liquid
                        double d = dx * dx + dy * dy + dz * dz;
                        if (d < bestD && (dx != 0 || dz != 0)) { bestD = d; best = new int[]{px, py, pz}; }
                    }
            return best;
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
            int[] l = link(s);
            if (l == null) list.add(StatCollector.translateToLocal("tooltip.wodblbackport.boneWayfinder"));
            else for (String line : StatCollector.translateToLocalFormatted("tooltip.wodblbackport.boneWayfinder.linked", l[0], l[1], l[2]).split("\\\\n")) list.add(line);
        }
    }

    /** Puts a bone wayfinder into a free slot with a chance of 1 in n (1.12 loot tables, see the class comment). */
    public static void maybeAddWayfinder(net.minecraft.inventory.IInventory inv, Random rand, int n) {
        if (wayfinder == null || rand.nextInt(n) != 0) return;
        int size = inv.getSizeInventory(), slot = rand.nextInt(size);
        for (int k = 0; k < size; k++, slot = (slot + 1) % size) {
            if (inv.getStackInSlot(slot) == null) {
                inv.setInventorySlotContents(slot, new ItemStack(wayfinder));
                return;
            }
        }
    }

    /** Removes XP points (1.12 ItemRing.removeXp); false if the player has fewer. */
    static boolean removeXp(EntityPlayer p, int n) {
        int total = 0;
        for (int lvl = 0; lvl < p.experienceLevel; lvl++) total += cap(lvl);
        total += Math.round(p.experience * cap(p.experienceLevel));
        if (total < n) return false;
        total -= n;
        p.experienceLevel = 0;
        p.experience = 0;
        p.experienceTotal = 0;
        p.addExperience(total); // addExperience
        return true;
    }

    private static int cap(int level) { return level >= 30 ? 62 + (level - 30) * 7 : level >= 15 ? 17 + (level - 15) * 3 : 17; }

    // --------------------------------------------------------------------------------------------- generation

    public static class Generator implements IWorldGenerator {
        @Override
        public void generate(Random random, int chunkX, int chunkZ, World w, IChunkProvider gen, IChunkProvider prov) {
            if (!generate || !inBetweenlands(w)) return;
            int bits = 3, size = 1 << (bits + 4);
            int rx = chunkX >> bits, rz = chunkZ >> bits;
            long seed = (rx * 3129871L) ^ (rz * 116129781L) ^ w.getSeed();
            seed = seed * seed * 42317861L + seed * 11L;
            Random r = new Random(seed);
            int x = (rx << (bits + 4)) + size / 4 + r.nextInt(size / 2 + 1);
            int z = (rz << (bits + 4)) + size / 4 + r.nextInt(size / 2 + 1);
            if (x < chunkX * 16 + 8 || x >= chunkX * 16 + 24 || z < chunkZ * 16 + 8 || z >= chunkZ * 16 + 24) return; // populated area of this chunk
            int y = w.getHeightValue(x, z); // getHeightValue
            if (!BackportDecorator.isMixedGround(w.getBlock(x, y - 1, z))) return;
            for (int i = 0; i < 3; i++) {
                Block b = w.getBlock(x, y + i, z);
                if (b.getMaterial().isLiquid() || !b.isReplaceable(w, x, y + i, z)) return;
            }
            place(w, x, y, z, r.nextFloat() * 360.0F);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Menhir at %d %d %d", x, y, z);
        }
    }
}
