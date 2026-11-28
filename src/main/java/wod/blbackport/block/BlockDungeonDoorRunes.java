package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 BlockDungeonDoorRunes + TileEntityDungeonDoorRunes: the 3x3 rune lock door of the Sludge Worm
 * Dungeon. Three variants: the real door (dungeonDoorRunes), the mimic trap with Crypt Crawler (dungeonDoorRunesCrawler)
 * and with Barrishee (dungeonDoorRunesMimic). meta: bits 0..2 facing (1.12 EnumFacing index, N 2, S 3, W 4, E 5), 8 =
 * invisible part (the other 8 blocks of the 3x3, no tile). Unbreakable, resistance 2000.
 * <p>Right click on the front of the centre block cycles a ring (0..7) by height: bottom 1/16..6/16, middle ..10/16,
 * top ..15/16 (only when it is not turning). When the three rings show the code (top/mid/bottom_code, -1 = no code, set
 * by the dungeon generator or by creative sneak + right click = "lock" the current runes): the real door opens (recess
 * moves back 30 ticks, then the slates sink with dust particles; in the dungeon the floor tiles behind also recess and
 * the floor below is broken; then the 3x3 is removed), the mimic drops its slates forward (10 falling damage in the 3x3
 * area 2 blocks in front, crash particles) and summons its guardian (Crypt Crawler chief since 0.80, Barrishee since 0.81,
 * nothing spawns until stage 5/6 parts). A rune door key sets the rings to the code at once (the key comes with part 3).
 * Sounds mud_door_1/2/lock/trap 1.12. Light tower gate doors (is_gate_entrance) come with part 4.
 */
public class BlockDungeonDoorRunes extends BlockContainer {

    public static int renderId = -1;
    public final boolean mimic, barrishee;
    @SideOnly(Side.CLIENT)
    private IIcon particle;

    public BlockDungeonDoorRunes(String name, boolean mimic, boolean barrishee) {
        super(Material.rock);
        this.mimic = mimic;
        this.barrishee = barrishee;
        this.setBlockUnbreakable(); // setBlockUnbreakable
        this.setResistance(2000.0F);
        this.setStepSound(Block.soundTypeStone);
        this.setLightOpacity(255);
        this.useNeighborBrightness = true; // useNeighborBrightness
        this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
        this.setCreativeTab(BLCreativeTabs.blocks);
    }

    public static int facing(int meta) {
        int f = meta & 7;
        return f >= 2 && f <= 5 ? f : 2;
    }

    public static boolean invisible(int meta) { return (meta & 8) != 0; }

    /** Offsets of the 3x3 plane: x-axis for north/south doors, z-axis for west/east. */
    static boolean alongX(int facing) { return facing == 2 || facing == 3; }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.particle = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_tiles");
        this.blockIcon = this.particle;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) { return this.particle; }

    @Override
    public int getRenderType() { return -1; } // drawn by the TESR (1.12 ENTITYBLOCK_ANIMATED)

    @Override
    public boolean isOpaqueCube() { return false; }

    @Override
    public boolean renderAsNormalBlock() { return false; }

    @Override
    public int quantityDropped(Random r) { return 0; }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) { return null; }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return invisible(meta) ? null : new Tile(this.mimic, this.barrishee);
    }

    @Override
    public boolean hasTileEntity(int meta) { return !invisible(meta); }

    @Override
    public boolean canPlaceBlockAt(World w, int x, int y, int z) { // canPlaceBlockAt
        return w.getBlock(x, y, z).isReplaceable(w, x, y, z);
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack stack) { // onBlockPlacedBy: facing the placer
        int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // player looks S 0, W 1, N 2, E 3
        int f = new int[]{2, 5, 3, 4}[dir];
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { // 1.12 canPlaceBlockOnSide: the whole 3x3 must be free
            if (a == 0 && b == 0) continue;
            int px = alongX(f) ? x + a : x, pz = alongX(f) ? z : z + a;
            if (!w.getBlock(px, y + b, pz).isReplaceable(w, px, y + b, pz)) {
                w.setBlockToAir(x, y, z);
                if (e instanceof EntityPlayer && !((EntityPlayer) e).capabilities.isCreativeMode) ((EntityPlayer) e).inventory.addItemStackToInventory(new ItemStack(this));
                return;
            }
        }
        w.setBlockMetadataWithNotify(x, y, z, f, 2);
        this.placeParts(w, x, y, z, f);
    }

    /** 1.12 onBlockAdded: the other 8 blocks of the 3x3 as invisible parts. Used by the generator as well. */
    public void placeParts(World w, int x, int y, int z, int f) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            if (a == 0 && b == 0) continue;
            int px = alongX(f) ? x + a : x, pz = alongX(f) ? z : z + a;
            w.setBlock(px, y + b, pz, this, f | 8, 3);
        }
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) { // breakBlock
        TileEntity te = w.getTileEntity(x, y, z);
        if (!invisible(meta) && te instanceof Tile) ((Tile) te).breakAllDoorBlocks(facing(meta), false, true);
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { // onBlockActivated
        int meta = w.getBlockMetadata(x, y, z);
        if (invisible(meta)) return false;
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof Tile) || side != facing(meta)) return false;
        Tile t = (Tile) te;
        if (t.is_gate_entrance) return false;
        net.minecraft.item.ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() == WoDBetweenlandsBackport.runeDoorKey) {
            // the rune door key (3.9.6 only drops it from the Barrishee and gives it no use): sets a real door to its code
            if (!t.mimic) {
                t.openByBeam();
                if (!p.capabilities.isCreativeMode) { // 0.92 (author): the key is used up
                    held.stackSize--;
                    if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                }
                w.playSoundAtEntity(p, "random.break", 0.6F, 1.2F);
            }
            w.markBlockForUpdate(x, y, z);
            return true;
        }
        if (p.capabilities.isCreativeMode && p.isSneaking()) {
            t.enterLockCode();
            p.addChatMessage(new ChatComponentText("Rune door locked: " + (t.top_code + 1) + " / " + (t.mid_code + 1) + " / " + (t.bottom_code + 1)));
        } else {
            if (hy >= 0.0625F && hy < 0.375F && t.bottom_rotate == 0 && t.bottom_state_prev == t.bottom_state) t.cycleBottomState();
            if (hy >= 0.375F && hy < 0.625F && t.mid_rotate == 0 && t.mid_state_prev == t.mid_state) t.cycleMidState();
            if (hy >= 0.625F && hy <= 0.9375F && t.top_rotate == 0 && t.top_state_prev == t.top_state) t.cycleTopState();
        }
        w.markBlockForUpdate(x, y, z);
        return true;
    }

    /** 1.12 TileEntityDungeonDoorRunes (screen shake of IEntityScreenShake not ported). */
    public static class Tile extends TileEntity {
        public boolean mimic, barrishee;
        public int top_code = -1, mid_code = -1, bottom_code = -1;
        public int top_state, mid_state, bottom_state, top_state_prev, mid_state_prev, bottom_state_prev;
        public int top_rotate, mid_rotate, bottom_rotate, lastTickTopRotate, lastTickMidRotate, lastTickBottomRotate;
        public int renderTicks;
        public boolean animate_open, animate_open_recess, animate_tile_recess, break_blocks;
        public int slate_1_rotate, slate_2_rotate, slate_3_rotate, last_tick_slate_1_rotate, last_tick_slate_2_rotate, last_tick_slate_3_rotate;
        public int recess_pos, last_tick_recess_pos;
        public int tile_1_recess_pos, last_tick_recess_pos_tile_1, tile_2_recess_pos, last_tick_recess_pos_tile_2, tile_3_recess_pos, last_tick_recess_pos_tile_3;
        public boolean hide_slate_1, hide_slate_2, hide_slate_3, hide_lock, hide_back_wall, is_in_dungeon, is_gate_entrance;
        private boolean spawned;

        public Tile() { }

        public Tile(boolean mimic, boolean barrishee) {
            this.mimic = mimic;
            this.barrishee = barrishee;
        }

        public boolean isMimic() { return this.mimic; }

        private int facing() { return BlockDungeonDoorRunes.facing(this.getBlockMetadata()); }

        /** 1.12: the Barrishee mimic: the Barrishee rises out of the floor one block behind the door, screaming. */
        private void spawnBarrishee(World w) {
            int f = this.facing();
            int bx = this.xCoord - (f == 4 ? -1 : f == 5 ? 1 : 0), bz = this.zCoord - (f == 2 ? -1 : f == 3 ? 1 : 0);
            wod.blbackport.entity.dungeon.EntityBarrishee b = new wod.blbackport.entity.dungeon.EntityBarrishee(w);
            b.setLocationAndAngles(bx + 0.5D, this.yCoord - 1, bz + 0.5D, 0.0F, 0.0F);
            b.rotationYawHead = b.renderYawOffset = 0.0F;
            b.setIsAmbushSpawn(true);
            b.setIsScreaming(true);
            b.setScreamTimer(0);
            w.spawnEntityInWorld(b);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Barrishee let out by the rune door at %d %d %d", bx, this.yCoord - 1, bz);
        }

        /** 1.12: the crawler mimic lets out a Crypt Crawler chief one block behind the door, at the floor of the door. */
        private void spawnCrawlerChief(World w) {
            int f = this.facing();
            int bx = this.xCoord - (f == 4 ? -1 : f == 5 ? 1 : 0), bz = this.zCoord - (f == 2 ? -1 : f == 3 ? 1 : 0);
            wod.blbackport.entity.dungeon.EntityCryptCrawler c = new wod.blbackport.entity.dungeon.EntityCryptCrawler(w);
            float yaw = f == 2 ? 180F : f == 3 ? 0F : f == 4 ? 90F : 270F; // facing out of the door
            c.setLocationAndAngles(bx + 0.5D, this.yCoord - 1, bz + 0.5D, yaw, 0.0F);
            c.rotationYawHead = c.renderYawOffset = yaw;
            c.setIsBiped(true);
            c.setIsChief(true);
            c.onSpawnWithEgg(null); // onSpawnWithEgg: equipment and attributes
            w.spawnEntityInWorld(c);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Crypt Crawler chief let out by the rune door at %d %d %d", bx, this.yCoord - 1, bz);
        }

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            this.renderTicks++;
            this.lastTickTopRotate = this.top_rotate;
            this.lastTickMidRotate = this.mid_rotate;
            this.lastTickBottomRotate = this.bottom_rotate;
            this.last_tick_slate_1_rotate = this.slate_1_rotate;
            this.last_tick_slate_2_rotate = this.slate_2_rotate;
            this.last_tick_slate_3_rotate = this.slate_3_rotate;
            this.last_tick_recess_pos = this.recess_pos;
            this.last_tick_recess_pos_tile_1 = this.tile_1_recess_pos;
            this.last_tick_recess_pos_tile_2 = this.tile_2_recess_pos;
            this.last_tick_recess_pos_tile_3 = this.tile_3_recess_pos;
            if (this.top_state_prev != this.top_state && (this.top_rotate += 4) > 90) { this.lastTickTopRotate = this.top_rotate = 0; this.top_state_prev = this.top_state; }
            if (this.mid_state_prev != this.mid_state && (this.mid_rotate += 4) > 90) { this.lastTickMidRotate = this.mid_rotate = 0; this.mid_state_prev = this.mid_state; }
            if (this.bottom_state_prev != this.bottom_state && (this.bottom_rotate += 4) > 90) { this.lastTickBottomRotate = this.bottom_rotate = 0; this.bottom_state_prev = this.bottom_state; }
            if (this.animate_open_recess) {
                if (this.recess_pos <= 0 && !w.isRemote) this.sound("mudDoor.open1", 1.0F, 1.0F);
                this.recess_pos += 1;
                if (this.recess_pos > 30) {
                    this.last_tick_recess_pos = this.recess_pos = 30;
                    if (!w.isRemote) {
                        this.animate_open_recess = false;
                        if (!this.animate_open) {
                            this.animate_open = true;
                            this.sync();
                        }
                    }
                }
            }
            if (this.animate_tile_recess) {
                if (!this.mimic) {
                    if (!w.isRemote && (this.tile_1_recess_pos <= 0 || this.tile_2_recess_pos == 2 || this.tile_3_recess_pos == 2)) this.sound("mudDoor.open1", 0.5F, 1.0F);
                    this.tile_1_recess_pos += 2;
                    if (this.tile_1_recess_pos >= 20) this.tile_2_recess_pos += 2;
                    if (this.tile_2_recess_pos >= 20) this.tile_3_recess_pos += 2;
                }
                if (this.tile_1_recess_pos >= 60) this.last_tick_recess_pos_tile_1 = this.tile_1_recess_pos = 60;
                if (this.tile_2_recess_pos >= 60) this.last_tick_recess_pos_tile_2 = this.tile_2_recess_pos = 60;
                if (this.tile_3_recess_pos >= 60) {
                    this.last_tick_recess_pos_tile_3 = this.tile_3_recess_pos = 60;
                    if (!w.isRemote) {
                        this.break_blocks = true;
                        this.sync();
                    }
                }
            }
            if (this.animate_open) {
                if (this.mimic) {
                    if (this.slate_1_rotate <= 0 && !w.isRemote && !this.spawned) {
                        this.spawned = true;
                        this.sound("mudDoor.trap", 1.0F, 1.25F);
                        // 1.12: Barrishee (ambush, screaming) or a biped Crypt Crawler chief behind the door
                        if (!this.barrishee) this.spawnCrawlerChief(w);
                        else this.spawnBarrishee(w);
                    }
                    this.slate_1_rotate += 4 + (this.last_tick_slate_1_rotate < 8 ? 0 : this.last_tick_slate_1_rotate / 8);
                    this.slate_2_rotate += 2 + (this.last_tick_slate_2_rotate < 6 ? 0 : this.last_tick_slate_2_rotate / 6);
                    this.slate_3_rotate += 2 + (this.last_tick_slate_3_rotate < 8 ? 0 : this.last_tick_slate_3_rotate / 8);
                    this.hide_lock = true;
                    this.hide_back_wall = true;
                } else {
                    if (this.slate_1_rotate == 0 && !w.isRemote) this.sound("mudDoor.open2", 1.0F, 0.9F);
                    this.slate_1_rotate += 4;
                    this.slate_2_rotate += 3;
                    this.slate_3_rotate += 3;
                }
                int limit = this.mimic ? 90 : 360;
                if (!this.mimic) this.sinkingParticles(this.slate_3_rotate < limit - 6 ? 0.0F : 0.25F);
                if (this.slate_1_rotate >= limit) {
                    if (this.mimic) { this.crash(); this.hide_slate_1 = true; }
                    this.last_tick_slate_1_rotate = this.slate_1_rotate = limit;
                }
                if (this.slate_2_rotate >= limit) {
                    if (this.mimic) { this.crash(); this.hide_slate_2 = true; }
                    this.last_tick_slate_2_rotate = this.slate_2_rotate = limit;
                }
                if (this.slate_3_rotate >= limit) {
                    if (this.mimic) { this.crash(); this.hide_slate_3 = true; }
                    else { this.hide_slate_1 = this.hide_slate_2 = this.hide_slate_3 = this.hide_lock = this.hide_back_wall = true; }
                    this.last_tick_slate_3_rotate = this.slate_3_rotate = limit;
                    if (!w.isRemote) {
                        if (this.mimic || !this.is_in_dungeon) this.break_blocks = true;
                        else this.animate_tile_recess = true;
                        this.animate_open = false;
                        this.sync();
                    }
                }
            }
            if (!w.isRemote) {
                int f = this.facing();
                if (this.top_code >= 0 && this.top_state_prev == this.top_code && this.mid_state_prev == this.mid_code && this.bottom_state_prev == this.bottom_code) {
                    if (!this.mimic) {
                        if (!this.animate_open_recess && !this.animate_open && this.slate_1_rotate == 0) {
                            this.animate_open_recess = true;
                            this.sync();
                        }
                    } else if (!this.animate_open && this.slate_1_rotate == 0) {
                        this.animate_open = true;
                        this.sync();
                    }
                }
                if (this.break_blocks) {
                    this.breakAllDoorBlocks(f, !this.mimic && this.is_in_dungeon, false);
                    return;
                }
                if (w.getTotalWorldTime() % 5 == 0) this.checkComplete(f);
            }
        }

        private void sound(String name, float vol, float pitch) {
            this.worldObj.playSoundEffect(this.xCoord + 0.5, this.yCoord + 0.5, this.zCoord + 0.5, WoDBetweenlandsBackport.MODID + ":" + name, vol, pitch);
        }

        private void sinkingParticles(float vel) {
            World w = this.worldObj;
            if (!w.isRemote) return;
            int f = this.facing();
            for (int a = -1; a <= 1; a++) {
                int px = alongX(f) ? this.xCoord + a : this.xCoord, pz = alongX(f) ? this.zCoord : this.zCoord + a;
                for (int i = 0, n = 2 + w.rand.nextInt(2); i < n; i++) {
                    w.spawnParticle("blockdust_" + Block.getIdFromBlock(wod.blbackport.content.MudDungeonBlocks.mudTiles) + "_0", px + 0.5 + w.rand.nextDouble() * 0.1 - 0.05, this.yCoord - 1 + 0.0625,
                            pz + 0.5 + w.rand.nextDouble() * 0.1 - 0.05, w.rand.nextDouble() * 0.2 - 0.1, w.rand.nextDouble() * 0.1 + 0.075 + vel, w.rand.nextDouble() * 0.2 - 0.1);
                }
            }
        }

        /** 1.12 crashingParticles: the slates hit the floor in front (10 falling block damage in the 3x3 two blocks ahead). */
        private void crash() {
            World w = this.worldObj;
            int f = this.facing();
            int dx = f == 4 ? -1 : f == 5 ? 1 : 0, dz = f == 2 ? -1 : f == 3 ? 1 : 0;
            int cx = this.xCoord + dx * 2, cy = this.yCoord, cz = this.zCoord + dz * 2;
            if (w.isRemote) {
                for (int i = 0; i < 12; i++) {
                    double px = cx + 0.5 + (w.rand.nextDouble() * 3 - 1.5), pz = cz + 0.5 + (w.rand.nextDouble() * 3 - 1.5);
                    w.spawnParticle("smoke", px, cy - 1 + 0.0625, pz, 0, 0, 0);
                }
                return;
            }
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(cx - 1, cy - 1, cz - 1, cx + 2, cy + 2, cz + 2);
            List<?> list = w.getEntitiesWithinAABB(EntityLivingBase.class, box);
            for (Object o : list) ((EntityLivingBase) o).attackEntityFrom(DamageSource.fallingBlock, 10.0F); // fallingBlock
        }

        private void checkComplete(int f) {
            World w = this.worldObj;
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                int px = alongX(f) ? this.xCoord + a : this.xCoord, pz = alongX(f) ? this.zCoord : this.zCoord + a;
                if (!(w.getBlock(px, this.yCoord + b, pz) instanceof BlockDungeonDoorRunes)) {
                    this.breakAllDoorBlocks(f, false, true);
                    return;
                }
            }
        }

        public void breakAllDoorBlocks(int f, boolean breakFloorBelow, boolean particles) {
            World w = this.worldObj;
            for (int a = -1; a <= 1; a++) for (int b = breakFloorBelow ? -2 : -1; b <= 1; b++) {
                int px = alongX(f) ? this.xCoord + a : this.xCoord, pz = alongX(f) ? this.zCoord : this.zCoord + a;
                int py = this.yCoord + b;
                if (particles) {
                    Block bl = w.getBlock(px, py, pz);
                    if (bl != Blocks.air) w.playAuxSFX(2001, px, py, pz, Block.getIdFromBlock(bl) + (w.getBlockMetadata(px, py, pz) << 12));
                }
                if (px == this.xCoord && py == this.yCoord && pz == this.zCoord) continue;
                w.setBlock(px, py, pz, Blocks.air, 0, 3);
            }
            w.removeTileEntity(this.xCoord, this.yCoord, this.zCoord); // removeTileEntity
            w.setBlock(this.xCoord, this.yCoord, this.zCoord, Blocks.air, 0, 3);
        }

        private void cycle(int which) {
            if (which == 0) { this.top_state_prev = this.top_state; this.top_state = (this.top_state + 1) & 7; }
            else if (which == 1) { this.mid_state_prev = this.mid_state; this.mid_state = (this.mid_state + 1) & 7; }
            else { this.bottom_state_prev = this.bottom_state; this.bottom_state = (this.bottom_state + 1) & 7; }
            this.markDirty(); // markDirty
            this.sound("mudDoor.lock", 1.0F, 1.0F);
        }

        public void cycleTopState() { this.cycle(0); }

        public void cycleMidState() { this.cycle(1); }

        public void cycleBottomState() { this.cycle(2); }

        public void enterLockCode() {
            this.top_code = this.top_state;
            this.mid_code = this.mid_state;
            this.bottom_code = this.bottom_state;
            this.top_state_prev = this.top_state = 0;
            this.mid_state_prev = this.mid_state = 0;
            this.bottom_state_prev = this.bottom_state = 0;
            this.worldObj.playSoundEffect(this.xCoord + 0.5, this.yCoord + 0.5, this.zCoord + 0.5, "random.click", 1.0F, 1.0F);
            this.markDirty();
        }

        /** Sets a random code (the dungeon generator, 1.12 placeRuneCombination) and returns {top, mid, bottom}. */
        public int[] randomCode(Random rand) {
            this.top_code = rand.nextInt(8);
            this.mid_code = rand.nextInt(8);
            this.bottom_code = rand.nextInt(8);
            this.markDirty();
            return new int[]{this.top_code, this.mid_code, this.bottom_code};
        }

        /** Light tower gate: the puzzle beam reached the door, all rings jump to the code (1.12 TileEntityBeamRelay). */
        public void openByBeam() {
            if (this.top_code < 0 || this.animate_open || this.animate_open_recess) return;
            if (this.top_state == this.top_code && this.mid_state == this.mid_code && this.bottom_state == this.bottom_code
                    && this.top_state_prev == this.top_code && this.mid_state_prev == this.mid_code && this.bottom_state_prev == this.bottom_code) return;
            this.top_state = this.top_state_prev = this.top_code;
            this.mid_state = this.mid_state_prev = this.mid_code;
            this.bottom_state = this.bottom_state_prev = this.bottom_code;
            this.sync();
        }

        private void sync() {
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setBoolean("mimic", this.mimic);
            n.setBoolean("barrishee", this.barrishee);
            int[] ints = {this.top_code, this.mid_code, this.bottom_code, this.top_state, this.mid_state, this.bottom_state, this.slate_1_rotate,
                    this.slate_2_rotate, this.slate_3_rotate, this.recess_pos, this.tile_1_recess_pos, this.tile_2_recess_pos, this.tile_3_recess_pos};
            n.setIntArray("ints", ints);
            n.setBoolean("animate_open", this.animate_open);
            n.setBoolean("animate_open_recess", this.animate_open_recess);
            n.setBoolean("animate_tile_recess", this.animate_tile_recess);
            n.setBoolean("break_blocks", this.break_blocks);
            n.setBoolean("hide_slate_1", this.hide_slate_1);
            n.setBoolean("hide_slate_2", this.hide_slate_2);
            n.setBoolean("hide_slate_3", this.hide_slate_3);
            n.setBoolean("hide_lock", this.hide_lock);
            n.setBoolean("hide_back_wall", this.hide_back_wall);
            n.setBoolean("is_in_dungeon", this.is_in_dungeon);
            n.setBoolean("is_gate_entrance", this.is_gate_entrance);
            n.setBoolean("spawned", this.spawned);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.mimic = n.getBoolean("mimic");
            this.barrishee = n.getBoolean("barrishee");
            int[] i = n.getIntArray("ints");
            if (i.length >= 13) {
                this.top_code = i[0]; this.mid_code = i[1]; this.bottom_code = i[2];
                this.top_state = i[3]; this.mid_state = i[4]; this.bottom_state = i[5];
                this.slate_1_rotate = i[6]; this.slate_2_rotate = i[7]; this.slate_3_rotate = i[8];
                this.recess_pos = i[9]; this.tile_1_recess_pos = i[10]; this.tile_2_recess_pos = i[11]; this.tile_3_recess_pos = i[12];
            }
            this.top_state_prev = this.top_state;
            this.mid_state_prev = this.mid_state;
            this.bottom_state_prev = this.bottom_state;
            this.animate_open = n.getBoolean("animate_open");
            this.animate_open_recess = n.getBoolean("animate_open_recess");
            this.animate_tile_recess = n.getBoolean("animate_tile_recess");
            this.break_blocks = n.getBoolean("break_blocks");
            this.hide_slate_1 = n.getBoolean("hide_slate_1");
            this.hide_slate_2 = n.getBoolean("hide_slate_2");
            this.hide_slate_3 = n.getBoolean("hide_slate_3");
            this.hide_lock = n.getBoolean("hide_lock");
            this.hide_back_wall = n.getBoolean("hide_back_wall");
            this.is_in_dungeon = n.getBoolean("is_in_dungeon");
            this.is_gate_entrance = n.getBoolean("is_gate_entrance");
            this.spawned = n.getBoolean("spawned");
        }

        @Override
        public Packet getDescriptionPacket() {
            NBTTagCompound n = new NBTTagCompound();
            this.writeToNBT(n);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, n);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            int pt = this.top_state, pm = this.mid_state, pb = this.bottom_state;
            int qt = this.top_state_prev, qm = this.mid_state_prev, qb = this.bottom_state_prev;
            this.readFromNBT(pkt.func_148857_g());
            // the client turns a ring from its previous state, as the server did; a ring still turning keeps its animation
            // (a sync during the turn used to set prev = state and left the ring stuck half way)
            this.top_state_prev = pt != this.top_state ? pt : qt;
            this.mid_state_prev = pm != this.mid_state ? pm : qm;
            this.bottom_state_prev = pb != this.bottom_state ? pb : qb;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            // infinite: Angelica then draws the door every frame instead of only when the 16^3 section of the centre block
            // is visible (the 3x3 door reaches into other sections; looking down, the door used to vanish)
            return INFINITE_EXTENT_AABB;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public double getMaxRenderDistanceSquared() { return 16384.0D; } // getMaxRenderDistanceSquared
    }
}
