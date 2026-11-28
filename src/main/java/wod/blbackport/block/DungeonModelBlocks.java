package wod.blbackport.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.BakedBlockModel;

/**
 * Sludge Worm Dungeon part 2b-1 (3.9.6): dungeon blocks drawn from the 1.12 Java models (BakedBlockRenderer).
 * <ul>
 * <li>dungeonWallCandle (1.12 BlockDungeonWallCandle): on the side of a block, meta = horizontal facing (S 0, W 1, N 2,
 * E 3, away from the wall) | 4 lit; right click lights / puts it out (sounds), light 13 when lit, smoke and flame;
 * no collision, hardness 0.1.</li>
 * <li>mudFlowerPotCandle (1.12 BlockMudFlowerPotCandle): candle in a mud flower pot, meta 1 = lit, the same lighting.</li>
 * <li>woodenSupportBeamRotten1/2 (1.12 BlockWoodenSupportBeam): placed on the side of a solid block, meta = facing | 4
 * top (upper half clicked: the beam hangs from above, else it stands upside down as in the 1.12 blockstate x 180); no
 * collision, wood, drops when the block behind is gone.</li>
 * <li>mudTowerBrazier (1.12 BlockBrazier): two blocks high (meta 0 lower with the model, 1 upper), needs a solid block
 * below; the top of the upper half is a fire source (fire on it burns forever, used by the light tower).</li>
 * </ul>
 */
public final class DungeonModelBlocks {

    public static Block mudBrickAlcove, dungeonDoorCombination, dungeonDoorRunes, dungeonDoorRunesMimic, dungeonDoorRunesCrawler;
    public static Block wallCandle, flowerPotCandle, supportBeam1, supportBeam2, brazier, mudBrickSpikeTrap, mudTilesSpikeTrap, mudBricksClimbable;
    public static int renderId = -1;

    private DungeonModelBlocks() {}

    static float yawOf(int facing) { // 1.12 blockstate y: north 0, east 90, south 180, west 270
        return (((facing & 3) + 2) & 3) * 90.0F;
    }

    static int facingFromSide(int side) { // ForgeDirection side -> horizontal index S 0, W 1, N 2, E 3
        switch (side) { case 2: return 2; case 3: return 0; case 4: return 1; case 5: return 3; default: return -1; }
    }

    static int[] offset(int facing) { // horizontal index -> (dx, dz) of the facing
        switch (facing & 3) { case 0: return new int[]{0, 1}; case 1: return new int[]{-1, 0}; case 2: return new int[]{0, -1}; default: return new int[]{1, 0}; }
    }

    /** Base of the model blocks: not opaque, own render type, one model sheet. */
    public abstract static class ModelBlock extends Block implements IBakedBlock {
        protected final String sheetName;
        @SideOnly(Side.CLIENT)
        protected IIcon sheet;

        protected ModelBlock(Material m, String name, String sheetName) {
            super(m);
            this.sheetName = sheetName;
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public boolean isOpaqueCube() { return false; } // isOpaqueCube

        @Override
        public boolean renderAsNormalBlock() { return false; } // renderAsNormalBlock

        @Override
        public int getRenderType() { return renderId; } // getRenderType

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.sheet = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + this.sheetName);
            this.blockIcon = this.sheet; // particles
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) { return this.sheet; }
    }

    /** Wall candle and pot candle: lit toggle, light 13, particles. */
    public static class Candle extends ModelBlock {
        private final boolean wall;
        @SideOnly(Side.CLIENT)
        private IIcon unlit;
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model;

        public Candle(boolean wall) {
            super(Material.rock, wall ? "dungeonWallCandle" : "mudFlowerPotCandle", wall ? "dungeon_wall_candle" : "mud_flower_pot_candle");
            this.wall = wall;
            this.setHardness(wall ? 0.1F : 0.3F);
            this.setStepSound(Block.soundTypeStone);
        }

        boolean lit(int meta) { return this.wall ? (meta & 4) != 0 : (meta & 1) != 0; }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            super.registerBlockIcons(reg);
            this.unlit = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + this.sheetName + "_unlit");
        }

        @SideOnly(Side.CLIENT)
        private BakedBlockModel model() {
            if (this.model == null) this.model = new BakedBlockModel(this.wall ? new wod.blbackport.client.model.block.ModelDungeonWallCandle()
                    : new wod.blbackport.client.model.block.ModelMudFlowerPotCandle(), 1.0F);
            return this.model;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            this.model().renderWorld(Tessellator.instance, this.lit(meta) ? this.sheet : this.unlit, x, y, z, this.wall ? yawOf(meta) : 0.0F, light, 1, 1, 1);
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            GL11.glPushMatrix();
            GL11.glScalef(1.4F, 1.4F, 1.4F);
            GL11.glTranslatef(0, 0.1F, 0);
            this.model().renderInventory(this.unlit, 180.0F);
            GL11.glPopMatrix();
        }

        @Override
        public int getLightValue(IBlockAccess w, int x, int y, int z) {
            return w.getBlock(x, y, z) == this && this.lit(w.getBlockMetadata(x, y, z)) ? 13 : 0;
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; } // no collision

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) { // setBlockBoundsBasedOnState
            if (!this.wall) {
                this.setBlockBounds(0.3125F, 0.0F, 0.3125F, 0.6875F, 0.75F, 0.6875F);
                return;
            }
            switch (w.getBlockMetadata(x, y, z) & 3) {
                case 1: this.setBlockBounds(0.25F, 0, 0.25F, 1, 0.875F, 0.75F); break;   // west: wall to the east
                case 3: this.setBlockBounds(0, 0, 0.25F, 0.75F, 0.875F, 0.75F); break;   // east
                case 0: this.setBlockBounds(0.25F, 0, 0, 0.75F, 0.875F, 0.75F); break;   // south
                default: this.setBlockBounds(0.25F, 0, 0.25F, 0.75F, 0.875F, 1); break; // north
            }
        }

        @Override
        public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) { // canPlaceBlockOnSide
            if (!this.wall) return w.getBlock(x, y - 1, z).isSideSolid(w, x, y - 1, z, ForgeDirection.UP);
            int f = facingFromSide(side);
            if (f < 0) return false;
            int[] o = offset(f);
            return w.getBlock(x - o[0], y, z - o[1]).isSideSolid(w, x - o[0], y, z - o[1], ForgeDirection.getOrientation(side));
        }

        @Override
        public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) { // onBlockPlaced
            return this.wall ? Math.max(0, facingFromSide(side)) : 0;
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy, float hz) { // onBlockActivated
            if (w.isRemote) return true;
            int meta = w.getBlockMetadata(x, y, z) ^ (this.wall ? 4 : 1);
            w.setBlockMetadataWithNotify(x, y, z, meta, 3);
            if (this.lit(meta)) w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "mob.ghast.fireball", 0.05F, 1.0F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
            else w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.fizz", 0.1F, 2.0F + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8F);
            w.func_147451_t(x, y, z); // updateAllLightTypes
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random rand) { // randomDisplayTick
            int meta = w.getBlockMetadata(x, y, z);
            if (!this.lit(meta)) return;
            double ox = 0, oz = 0, py = this.wall ? 0.9375D : 0.75D;
            if (this.wall) {
                int f = meta & 3;
                if (f == 1) ox = 0.09375; else if (f == 3) ox = -0.09375; else if (f == 2) oz = 0.09375; else oz = -0.09375;
            }
            w.spawnParticle("smoke", x + 0.5 + ox, y + py, z + 0.5 + oz, 0, 0, 0);
            w.spawnParticle("flame", x + 0.5 + ox, y + py, z + 0.5 + oz, 0, 0, 0);
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) { // onNeighborBlockChange
            if (!this.wall) {
                if (!w.getBlock(x, y - 1, z).isSideSolid(w, x, y - 1, z, ForgeDirection.UP)) {
                    this.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
                    w.setBlockToAir(x, y, z);
                }
                return;
            }
            int[] o = offset(w.getBlockMetadata(x, y, z));
            if (w.isAirBlock(x - o[0], y, z - o[1])) {
                this.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0); // dropBlockAsItem
                w.setBlockToAir(x, y, z);
            }
        }

        @Override
        public int damageDropped(int meta) { return 0; } // damageDropped
    }

    /** Rotten wooden support beam (models 1 and 2). */
    public static class SupportBeam extends ModelBlock {
        private final int variant;
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model;

        public SupportBeam(int variant) {
            super(Material.wood, "woodenSupportBeamRotten" + variant, "wooden_support_beam_rotten_" + variant);
            this.variant = variant;
            this.setHardness(2.0F).setResistance(5.0F);
            this.setStepSound(Block.soundTypeWood);
        }

        @SideOnly(Side.CLIENT)
        private BakedBlockModel model() {
            if (this.model == null) this.model = new BakedBlockModel(this.variant == 1 ? new wod.blbackport.client.model.block.ModelWoodSupportBeam1()
                    : new wod.blbackport.client.model.block.ModelWoodSupportBeam2(), 1.0F);
            return this.model;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            Tessellator t = Tessellator.instance;
            if ((meta & 4) != 0) this.model().renderWorld(t, this.sheet, x, y, z, yawOf(meta), light, 1, 1, 1);
            else this.model().renderAttached(t, this.sheet, x, y, z, 1, -(yawOf(meta) + 180.0F), light); // 1.12: x 180 then y; here y then x, so the yaw is negated
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            this.model().renderInventory(this.sheet, 180.0F);
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
            if ((w.getBlockMetadata(x, y, z) & 1) == 0) this.setBlockBounds(0.25F, 0, 0, 0.75F, 1, 1); // along z
            else this.setBlockBounds(0, 0, 0.25F, 1, 1, 0.75F);
        }

        @Override
        public boolean canPlaceBlockOnSide(World w, int x, int y, int z, int side) {
            int f = facingFromSide(side);
            if (f < 0) return false;
            int[] o = offset(f);
            return w.getBlock(x - o[0], y, z - o[1]).isSideSolid(w, x - o[0], y, z - o[1], ForgeDirection.getOrientation(side));
        }

        @Override
        public int onBlockPlaced(World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
            return Math.max(0, facingFromSide(side)) | (hy > 0.5F ? 4 : 0);
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            int[] o = offset(w.getBlockMetadata(x, y, z));
            if (w.isAirBlock(x - o[0], y, z - o[1])) {
                this.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
                w.setBlockToAir(x, y, z);
            }
        }

        @Override
        public int damageDropped(int meta) { return 0; }

        @Override
        public boolean isWood(IBlockAccess w, int x, int y, int z) { return true; }
    }

    /** Mud tower brazier, two blocks high. */
    public static class Brazier extends ModelBlock {
        @SideOnly(Side.CLIENT)
        private BakedBlockModel model;

        public Brazier() {
            super(Material.wood, "mudTowerBrazier", "mud_tower_brazier");
            this.setHardness(1.5F).setResistance(10.0F);
            this.setStepSound(Block.soundTypeWood);
        }

        @SideOnly(Side.CLIENT)
        private BakedBlockModel model() {
            if (this.model == null) this.model = new BakedBlockModel(new wod.blbackport.client.model.block.ModelMudTowerBrazier(), 1.0F);
            return this.model;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            if (meta != 0) return false;
            this.model().renderWorld(Tessellator.instance, this.sheet, x, y, z, 0.0F, light, 1, 1, 1);
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) {
            GL11.glPushMatrix();
            GL11.glScalef(0.5F, 0.5F, 0.5F);
            GL11.glTranslatef(0, -0.5F, 0);
            this.model().renderInventory(this.sheet, 0.0F);
            GL11.glPopMatrix();
        }

        @Override
        public boolean isFireSource(World w, int x, int y, int z, ForgeDirection side) {
            return side == ForgeDirection.UP && w.getBlockMetadata(x, y, z) == 1;
        }

        @Override
        public boolean isSideSolid(IBlockAccess w, int x, int y, int z, ForgeDirection side) {
            return side == ForgeDirection.UP && w.getBlockMetadata(x, y, z) == 1;
        }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) { // canPlaceBlockAt
            return w.isAirBlock(x, y + 1, z) && w.getBlock(x, y - 1, z).getMaterial().blocksMovement(); // blocksMovement
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) { // onBlockPlacedBy
            w.setBlock(x, y + 1, z, this, 1, 2);
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            int meta = w.getBlockMetadata(x, y, z);
            if (meta == 1 ? w.getBlock(x, y - 1, z) != this : w.isAirBlock(x, y - 1, z) || w.getBlock(x, y + 1, z) != this) {
                w.setBlockToAir(x, y, z);
                if (meta == 0) this.dropBlockAsItem(w, x, y, z, 0, 0);
            }
        }

        @Override
        public Item getItemDropped(int meta, Random rand, int fortune) { // getItemDropped
            return meta == 1 ? null : Item.getItemFromBlock(this);
        }

        @Override
        public int damageDropped(int meta) { return 0; }
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, name);
        return b;
    }

    public static void register() {
        wallCandle = reg(new Candle(true), "dungeonWallCandle");
        flowerPotCandle = reg(new Candle(false), "mudFlowerPotCandle");
        supportBeam1 = reg(new SupportBeam(1), "woodenSupportBeamRotten1");
        supportBeam2 = reg(new SupportBeam(2), "woodenSupportBeamRotten2");
        brazier = reg(new Brazier(), "mudTowerBrazier");
        mudBrickSpikeTrap = reg(new BlockSpikeTrap(false), "mudBrickSpikeTrap");
        mudTilesSpikeTrap = reg(new BlockSpikeTrap(true), "mudTilesSpikeTrap");
        GameRegistry.registerTileEntity(BlockSpikeTrap.Tile.class, WoDBetweenlandsBackport.MODID + ":mudSpikeTrap");
        mudBricksClimbable = reg(new BlockMudBricksClimbable(), "mudBricksClimbable");
        dungeonDoorRunes = reg(new BlockDungeonDoorRunes("dungeonDoorRunes", false, false), "dungeonDoorRunes");
        dungeonDoorRunesMimic = reg(new BlockDungeonDoorRunes("dungeonDoorRunesMimic", true, true), "dungeonDoorRunesMimic");
        dungeonDoorRunesCrawler = reg(new BlockDungeonDoorRunes("dungeonDoorRunesCrawler", true, false), "dungeonDoorRunesCrawler");
        GameRegistry.registerTileEntity(BlockDungeonDoorRunes.Tile.class, WoDBetweenlandsBackport.MODID + ":dungeonDoorRunes");
        dungeonDoorCombination = reg(new BlockDungeonDoorCombination(), "dungeonDoorCombination");
        mudBrickAlcove = reg(new BlockMudBrickAlcove(), "mudBrickAlcove");
        DungeonPlants.register();
        GameRegistry.registerTileEntity(BlockMudBrickAlcove.Tile.class, WoDBetweenlandsBackport.MODID + ":mudBrickAlcove");
        GameRegistry.registerTileEntity(BlockDungeonDoorCombination.Tile.class, WoDBetweenlandsBackport.MODID + ":dungeonDoorCombination");
    }
}
