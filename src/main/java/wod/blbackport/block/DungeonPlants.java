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
import wod.blbackport.client.model.JsonBlockModel;

/**
 * Sludge Worm Dungeon plants (3.9.6), part 2b-6. Models are the 1.12 JSON models (client/model/JsonBlockModel,
 * copied to assets/wodblbackport/models/block).
 * <ul>
 * <li>edge plants edgeShroom, edgeMoss, edgeLeaf (1.12 BlockEdgePlant): on the floor against a wall, meta = horizontal
 * facing away from the wall (S 0, W 1, N 2, E 3, toward the placer); a random one of 3 base models plus a wall part (1.12
 * forge multi-layer, random per position); moss and leaf take the grass colour; need a solid floor and the wall behind.</li>
 * <li>hanging plants cryptweed, stringRoots (1.12 BlockSludgeDungeonHangingPlant): hang from a solid ceiling or each
 * other, the lowest one has the bottom model, climbable. They do not grow (1.12 grows them only near dungeon fog).</li>
 * <li>palegrass, rotbulb (1.12 BlockSludgeDungeonPlant): crossed plants on a solid floor.</li>
 * </ul>
 * All break instantly and drop nothing by hand; a Betweenlands sickle cuts their herb (0.95, content/DungeonHerbs).
 */
public final class DungeonPlants {

    public static Block edgeShroom, edgeMoss, edgeLeaf, cryptweed, stringRoots, paleGrass, rotbulb;

    private DungeonPlants() {}

    private static int hash(int x, int y, int z) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return (int) (l >> 16) & 0x7fffffff;
    }

    /** Base: no collision, not opaque, instant break, no drops. */
    /** Herb meta (content/DungeonHerbs) of each plant, for the sickle. */
    static final java.util.Map<Block, Integer> HERB = new java.util.HashMap<Block, Integer>();

    static boolean sickleHarvestable(Block b) { return HERB.containsKey(b) && wod.blbackport.content.DungeonHerbs.herb != null; }

    static java.util.ArrayList<ItemStack> sickleDrops(Block b) {
        java.util.ArrayList<ItemStack> l = new java.util.ArrayList<ItemStack>();
        if (sickleHarvestable(b)) l.add(wod.blbackport.content.DungeonHerbs.herb(HERB.get(b)));
        return l;
    }

    abstract static class Plant extends Block implements IBakedBlock, thebetweenlands.items.tools.ISickleHarvestable {
        @Override public boolean isHarvestable(ItemStack item, IBlockAccess w, int x, int y, int z) { return sickleHarvestable(this); }
        @Override public java.util.ArrayList<ItemStack> getHarvestableDrops(ItemStack item, IBlockAccess w, int x, int y, int z, int fortune) { return sickleDrops(this); }

        Plant(String name) {
            super(Material.plants); // plants
            this.setHardness(0.0F);
            this.setStepSound(Block.soundTypeGrass); // grass sound
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.plants);
        }

        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return DungeonModelBlocks.renderId; }
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
        @Override public int quantityDropped(Random r) { return 0; }
        @Override public Item getItemDropped(int m, Random r, int f) { return null; }

        abstract boolean canStay(World w, int x, int y, int z, int meta);

        /** Item: the particle icon as a crossed pair of quads. */
        @SideOnly(Side.CLIENT)
        static void flatItem(IIcon i) {
            if (i == null) return;
            Tessellator t = Tessellator.instance;
            GL11.glDisable(GL11.GL_CULL_FACE);
            t.startDrawingQuads();
            t.addVertexWithUV(-0.5, -0.5, 0, i.getMinU(), i.getMaxV());
            t.addVertexWithUV(0.5, -0.5, 0, i.getMaxU(), i.getMaxV());
            t.addVertexWithUV(0.5, 0.5, 0, i.getMaxU(), i.getMinV());
            t.addVertexWithUV(-0.5, 0.5, 0, i.getMinU(), i.getMinV());
            t.addVertexWithUV(0, -0.5, -0.5, i.getMinU(), i.getMaxV());
            t.addVertexWithUV(0, -0.5, 0.5, i.getMaxU(), i.getMaxV());
            t.addVertexWithUV(0, 0.5, 0.5, i.getMaxU(), i.getMinV());
            t.addVertexWithUV(0, 0.5, -0.5, i.getMinU(), i.getMinV());
            t.draw();
            GL11.glEnable(GL11.GL_CULL_FACE);
        }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) { return w.getBlock(x, y, z).isReplaceable(w, x, y, z); }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            if (!this.canStay(w, x, y, z, w.getBlockMetadata(x, y, z))) w.setBlockToAir(x, y, z);
        }

        static boolean solidFloor(World w, int x, int y, int z) {
            return w.getBlock(x, y - 1, z).isSideSolid(w, x, y - 1, z, ForgeDirection.UP);
        }
    }

    /** 1.12 BlockEdgePlant. */
    public static class EdgePlant extends Plant {
        private final String[] baseNames, wallNames;
        private final boolean tinted;
        @SideOnly(Side.CLIENT)
        private JsonBlockModel[] base, wall;

        EdgePlant(String name, String[] baseNames, String[] wallNames, boolean tinted) {
            super(name);
            this.baseNames = baseNames;
            this.wallNames = wallNames;
            this.tinted = tinted;
            this.setHardness(0.1F);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.base = new JsonBlockModel[this.baseNames.length];
            for (int i = 0; i < this.base.length; i++) this.base[i] = JsonBlockModel.load(reg, this.baseNames[i]);
            this.wall = new JsonBlockModel[this.wallNames.length];
            for (int i = 0; i < this.wall.length; i++) this.wall[i] = JsonBlockModel.load(reg, this.wallNames[i]);
            this.blockIcon = this.base[0].anyIcon();
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }

        static int[] wallOffset(int facing) { // the block behind: opposite of the facing (S 0, W 1, N 2, E 3)
            switch (facing & 3) { case 0: return new int[]{0, -1}; case 1: return new int[]{1, 0}; case 2: return new int[]{0, 1}; default: return new int[]{-1, 0}; }
        }

        @Override
        boolean canStay(World w, int x, int y, int z, int meta) {
            int[] o = wallOffset(meta);
            ForgeDirection face = ForgeDirection.getOrientation(new int[]{3, 4, 2, 5}[meta & 3]);
            return solidFloor(w, x, y, z) && w.getBlock(x + o[0], y, z + o[1]).isSideSolid(w, x + o[0], y, z + o[1], face);
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack s) {
            int dir = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            w.setBlockMetadataWithNotify(x, y, z, (dir + 2) & 3, 2);
        }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
            switch (w.getBlockMetadata(x, y, z) & 3) {
                case 0: this.setBlockBounds(0, 0, 0, 1, 0.25F, 0.5F); break;  // south: wall to the north
                case 1: this.setBlockBounds(0.5F, 0, 0, 1, 0.25F, 1); break;  // west
                case 2: this.setBlockBounds(0, 0, 0.5F, 1, 0.25F, 1); break;  // north
                default: this.setBlockBounds(0, 0, 0, 0.5F, 0.25F, 1); break; // east
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            float yaw = (meta & 3) * 90.0F; // blockstate: south 0, west 90, north 180, east 270
            int tint = this.tinted ? w.getBiomeGenForCoords(x, z).getBiomeGrassColor(x, y, z) : 0xFFFFFF; // getBiomeGrassColor
            int h = hash(x, y, z);
            Tessellator t = Tessellator.instance;
            this.base[h % this.base.length].render(t, x, y, z, yaw, light, tint);
            this.wall[(h >> 8) % this.wall.length].render(t, x, y, z, yaw, light, tint);
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) { flatItem(this.blockIcon); }
    }

    /** 1.12 BlockSludgeDungeonHangingPlant. */
    public static class Hanging extends Plant {
        private final String model;
        @SideOnly(Side.CLIENT)
        private JsonBlockModel mid, bottom;

        Hanging(String name, String model) {
            super(name);
            this.model = model;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.mid = JsonBlockModel.load(reg, this.model);
            this.bottom = JsonBlockModel.load(reg, this.model + "_bottom");
            this.blockIcon = this.mid.anyIcon();
        }

        @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int s, int m) { return this.blockIcon; }

        @Override
        boolean canStay(World w, int x, int y, int z, int meta) {
            Block above = w.getBlock(x, y + 1, z);
            return above == this || above.isSideSolid(w, x, y + 1, z, ForgeDirection.DOWN);
        }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) {
            return super.canPlaceBlockAt(w, x, y, z) && this.canStay(w, x, y, z, 0);
        }

        @Override
        public boolean isLadder(IBlockAccess w, int x, int y, int z, EntityLivingBase e) { return true; }

        @Override
        public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) { this.setBlockBounds(0.25F, 0, 0.25F, 0.75F, 1, 0.75F); }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean renderBaked(IBlockAccess w, int x, int y, int z, int meta, int light) {
            (w.getBlock(x, y - 1, z) == this ? this.mid : this.bottom).render(Tessellator.instance, x, y, z, 0.0F, light, 0xFFFFFF);
            return true;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void renderBakedInventory(int meta) { flatItem(this.blockIcon); }
    }

    /** 1.12 BlockSludgeDungeonPlant: crossed plant (vanilla cross render). */
    public static class Cross extends Block implements thebetweenlands.items.tools.ISickleHarvestable {
        @Override public boolean isHarvestable(ItemStack item, IBlockAccess w, int x, int y, int z) { return sickleHarvestable(this); }
        @Override public java.util.ArrayList<ItemStack> getHarvestableDrops(ItemStack item, IBlockAccess w, int x, int y, int z, int fortune) { return sickleDrops(this); }

        Cross(String name, String texture) {
            super(Material.plants);
            this.setHardness(0.0F);
            this.setStepSound(Block.soundTypeGrass);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + texture);
            this.setCreativeTab(BLCreativeTabs.plants);
            this.setBlockBounds(0.1F, 0, 0.1F, 0.9F, 0.8F, 0.9F);
        }

        @Override public boolean isOpaqueCube() { return false; }
        @Override public boolean renderAsNormalBlock() { return false; }
        @Override public int getRenderType() { return 1; }
        @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
        @Override public int quantityDropped(Random r) { return 0; }

        @Override
        public boolean canPlaceBlockAt(World w, int x, int y, int z) {
            return w.getBlock(x, y, z).isReplaceable(w, x, y, z) && Plant.solidFloor(w, x, y, z);
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            if (!Plant.solidFloor(w, x, y, z)) w.setBlockToAir(x, y, z);
        }
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, name);
        return b;
    }

    public static void register() {
        edgeShroom = reg(new EdgePlant("edgeShroom", new String[]{"edge_shroom", "edge_shroom_1", "edge_shroom_2"}, new String[]{"edge_shroom_wall_part"}, false), "edgeShroom");
        edgeMoss = reg(new EdgePlant("edgeMoss", new String[]{"edge_moss_1", "edge_moss_2", "edge_moss_3"},
                new String[]{"edge_moss_wall_part_1", "edge_moss_wall_part_2", "edge_moss_wall_part_3"}, true), "edgeMoss");
        edgeLeaf = reg(new EdgePlant("edgeLeaf", new String[]{"edge_leaf_1", "edge_leaf_2", "edge_leaf_3"}, new String[]{"edge_leaf_wall_part"}, true), "edgeLeaf");
        cryptweed = reg(new Hanging("cryptweed", "cryptweed"), "cryptweed");
        stringRoots = reg(new Hanging("stringRoots", "string_roots"), "stringRoots");
        paleGrass = reg(new Cross("paleGrass", "pale_grass"), "paleGrass");
        rotbulb = reg(new Cross("rotbulb", "rotbulb"), "rotbulb");
        HERB.put(edgeShroom, 0); HERB.put(edgeMoss, 1); HERB.put(edgeLeaf, 2); HERB.put(rotbulb, 3);
        HERB.put(paleGrass, 4); HERB.put(stringRoots, 5); HERB.put(cryptweed, 6);
    }
}
