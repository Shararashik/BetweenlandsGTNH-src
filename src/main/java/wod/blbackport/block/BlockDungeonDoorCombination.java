package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 BlockDungeonDoorCombination + TileEntityDungeonDoorCombination: a mud brick block whose front shows
 * three runes, the code of a rune door of the dungeon (the generator writes the door's code into it). meta = facing
 * (N 2, S 3, W 4, E 5, toward the placer); in creative right click on the front cycles the rune at the clicked height
 * (as on the door). The runes are drawn by RenderDungeonDoorRunes. Hardness 0.4, drops nothing.
 */
public class BlockDungeonDoorCombination extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon bricks, front;

    public BlockDungeonDoorCombination() {
        super(Material.rock);
        this.setHardness(0.4F);
        this.setStepSound(Block.soundTypeStone);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".dungeonDoorCombination");
        this.setCreativeTab(BLCreativeTabs.blocks);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.bricks = reg.registerIcon("thebetweenlands:mudBrick");
        this.front = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/dungeon_door_combination_front");
        this.blockIcon = this.bricks;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        int f = meta >= 2 && meta <= 5 ? meta : 3; // the item shows the front to the viewer (south)
        return side == f ? this.front : this.bricks;
    }

    @Override
    public int quantityDropped(Random r) { return 0; }

    @Override
    public int getRenderType() { return 0; } // normal cube, the runes by the TESR

    @Override
    public TileEntity createNewTileEntity(World w, int meta) { return new Tile(); }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack stack) {
        int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        w.setBlockMetadataWithNotify(x, y, z, new int[]{2, 5, 3, 4}[dir], 2);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) {
        if (!p.capabilities.isCreativeMode) return false;
        if (w.isRemote) return true;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof Tile) || side != w.getBlockMetadata(x, y, z)) return false;
        Tile t = (Tile) te;
        if (hy >= 0.0625F && hy < 0.375F) t.bottom_code = (t.bottom_code + 1) & 7;
        if (hy >= 0.375F && hy < 0.625F) t.mid_code = (t.mid_code + 1) & 7;
        if (hy >= 0.625F && hy <= 0.9375F) t.top_code = (t.top_code + 1) & 7;
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.click", 1.0F, 1.0F);
        t.markDirty();
        w.markBlockForUpdate(x, y, z);
        return true;
    }

    /** 1.12 TileEntityDungeonDoorCombination. */
    public static class Tile extends TileEntity {
        public int top_code, mid_code, bottom_code, renderTicks;

        @Override
        public void updateEntity() { this.renderTicks++; }

        public void setCode(int top, int mid, int bottom) {
            this.top_code = top & 7;
            this.mid_code = mid & 7;
            this.bottom_code = bottom & 7;
            this.markDirty();
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setInteger("top_code", this.top_code);
            n.setInteger("mid_code", this.mid_code);
            n.setInteger("bottom_code", this.bottom_code);
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            this.top_code = n.getInteger("top_code");
            this.mid_code = n.getInteger("mid_code");
            this.bottom_code = n.getInteger("bottom_code");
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
}
