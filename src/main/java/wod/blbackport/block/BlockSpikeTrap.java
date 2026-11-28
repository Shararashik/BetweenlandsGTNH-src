package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 BlockSpikeTrap with the mud brick and mud tile variants of the Sludge Worm Dungeon (meta = facing,
 * ForgeDirection 0..5, placed like 1.12 getFacingFromEntity). A normal cube: the facing side shows the inactive top,
 * the other sides the base block. The tile {@link Tile} (1.12 TileEntitySpikeTrap): a block (not bedrock-hard, not
 * sludge) in the 2 blocks in front is broken; a living entity (not a Betweenlands mob) in the block in front, or 1 in 500
 * ticks at random, shoots the spikes (20 animation ticks, 4 per tick out, 1 back), 2 damage per tick while out; "type"
 * 1 shows the active top (drawn by the TESR, RenderSpikeTrap) until it hides again at random. Hardness 10, resistance
 * 2000, drops nothing (dungeon block, as in 1.12).
 */
public class BlockSpikeTrap extends BlockContainer {

    public final boolean tiles;
    @SideOnly(Side.CLIENT)
    private IIcon side, top;
    @SideOnly(Side.CLIENT)
    public IIcon activeTop;

    public BlockSpikeTrap(boolean tiles) {
        super(Material.rock);
        this.tiles = tiles;
        this.setHardness(10.0F).setResistance(2000.0F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockName(WoDBetweenlandsBackport.MODID + (tiles ? ".mudTilesSpikeTrap" : ".mudBrickSpikeTrap"));
        this.setCreativeTab(BLCreativeTabs.blocks);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        String p = WoDBetweenlandsBackport.MODID + ":mud_dungeon/";
        this.side = reg.registerIcon(p + (this.tiles ? "mud_tiles" : "mud_bricks_carved"));
        this.top = reg.registerIcon(p + (this.tiles ? "mud_tiles_spike_block_inactive_top" : "mud_brick_spike_block_inactive_top"));
        this.activeTop = reg.registerIcon(p + (this.tiles ? "mud_tiles_spike_block_active_top" : "mud_brick_spike_block_active_top"));
        this.blockIcon = this.side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == (meta < 6 ? meta : 1) ? this.top : this.side;
    }

    @Override
    public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        return 1;
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack stack) { // onBlockPlacedBy: 1.12 getFacingFromEntity
        int f;
        if (Math.abs(e.posX - x) < 2.0D && Math.abs(e.posZ - z) < 2.0D && e.posY + e.getEyeHeight() - y > 2.0D) f = 1;
        else if (Math.abs(e.posX - x) < 2.0D && Math.abs(e.posZ - z) < 2.0D && y - (e.posY + e.getEyeHeight()) > 0.0D) f = 0;
        else {
            int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3; // 0 S, 1 W, 2 N, 3 E (player looks there)
            f = new int[]{2, 5, 3, 4}[dir]; // opposite: toward the player
        }
        w.setBlockMetadataWithNotify(x, y, z, f, 2);
        // placed by a player: armed at once (otherwise it waits for the random 1/500 reveal or a block in front)
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof Tile && !w.isRemote) ((Tile) te).setType((byte) 1);
    }

    @Override
    public int quantityDropped(Random rand) { return 0; } // quantityDropped

    @Override
    public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

    /** 1.12 TileEntitySpikeTrap. */
    public static class Tile extends TileEntity {
        public int prevAnimationTicks, animationTicks;
        public boolean active;
        public byte type;

        @Override
        public void updateEntity() { // updateEntity
            World w = this.worldObj;
            int f = this.getBlockMetadata(); // getBlockMetadata
            ForgeDirection d = ForgeDirection.getOrientation(f < 6 ? f : 1);
            if (!w.isRemote) {
                for (int dist = 1; dist <= 2; dist++) {
                    int bx = this.xCoord + d.offsetX * dist, by = this.yCoord + d.offsetY * dist, bz = this.zCoord + d.offsetZ * dist;
                    Block b = w.getBlock(bx, by, bz);
                    if (!b.isAir(w, bx, by, bz) && b.getBlockHardness(w, bx, by, bz) >= 0.0F && !(b instanceof thebetweenlands.blocks.BlockSludge)) {
                        this.setType((byte) 1);
                        this.setActive(true);
                        w.playAuxSFX(2001, bx, by, bz, Block.getIdFromBlock(b) + (w.getBlockMetadata(bx, by, bz) << 12));
                        b.dropBlockAsItem(w, bx, by, bz, w.getBlockMetadata(bx, by, bz), 0);
                        w.setBlockToAir(bx, by, bz);
                    }
                }
                if (w.rand.nextInt(500) == 0) {
                    if (this.type != 0 && !this.active && this.animationTicks == 0) this.setType((byte) 0);
                    else if (this.occupant(d) == null) this.setType((byte) 1);
                }
                if (this.occupant(d) != null && this.type != 0 && !this.active && this.animationTicks == 0) this.setActive(true);
            }
            this.prevAnimationTicks = this.animationTicks;
            if (this.active) {
                this.hurt(d);
                if (this.animationTicks == 0 && !w.isRemote) w.playSoundEffect(this.xCoord, this.yCoord, this.zCoord, "thebetweenlands:spike", 1.25F, 1.0F);
                if (this.animationTicks <= 20) this.animationTicks += 4;
                if (this.animationTicks == 20 && !w.isRemote) this.setActive(false);
            } else if (this.animationTicks >= 1) {
                this.animationTicks--;
            }
        }

        private AxisAlignedBB front(ForgeDirection d, double shrink) {
            int x = this.xCoord + d.offsetX, y = this.yCoord + d.offsetY, z = this.zCoord + d.offsetZ;
            return AxisAlignedBB.getBoundingBox(x + shrink, y + shrink, z + shrink, x + 1 - shrink, y + 1 - shrink, z + 1 - shrink);
        }

        private void hurt(ForgeDirection d) {
            if (this.animationTicks < 1 || this.worldObj.isRemote) return;
            for (Object o : this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.front(d, 0))) {
                if (!(o instanceof IEntityBL)) ((EntityLivingBase) o).attackEntityFrom(DamageSource.generic, 2); // generic
            }
        }

        private Entity occupant(ForgeDirection d) {
            List<?> list = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, this.front(d, 0.25D));
            for (Object o : list) if (!(o instanceof IEntityBL)) return (Entity) o;
            return null;
        }

        public void setActive(boolean a) {
            this.active = a;
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord); // markBlockForUpdate
        }

        public void setType(byte t) {
            if (this.type == t) return;
            this.type = t;
            this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
        }

        @Override
        public void writeToNBT(NBTTagCompound nbt) {
            super.writeToNBT(nbt);
            nbt.setInteger("animationTicks", this.animationTicks);
            nbt.setBoolean("active", this.active);
            nbt.setByte("type", this.type);
        }

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            super.readFromNBT(nbt);
            this.animationTicks = nbt.getInteger("animationTicks");
            this.active = nbt.getBoolean("active");
            this.type = nbt.getByte("type");
        }

        @Override
        public Packet getDescriptionPacket() { // getDescriptionPacket
            NBTTagCompound nbt = new NBTTagCompound();
            this.writeToNBT(nbt);
            return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, nbt);
        }

        @Override
        public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
            this.readFromNBT(pkt.func_148857_g());
        }

        @Override
        @SideOnly(Side.CLIENT)
        public AxisAlignedBB getRenderBoundingBox() {
            return AxisAlignedBB.getBoundingBox(this.xCoord - 1, this.yCoord - 1, this.zCoord - 1, this.xCoord + 2, this.yCoord + 2, this.zCoord + 2);
        }
    }
}
