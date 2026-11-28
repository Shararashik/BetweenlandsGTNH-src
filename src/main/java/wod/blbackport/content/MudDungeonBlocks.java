package wod.blbackport.content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.blocks.BlockBLStairs;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Sludge Worm Dungeon part 2a (3.9.6): the plain cube blocks of the dungeon, textures from 1.12
 * (`textures/blocks/mud_dungeon/`). Only building blocks with their 1.12 behaviour, no recipes (as in 1.12, they are
 * dungeon blocks).
 * <ul>
 * <li>mudBricksCarved (1.12 MUD_BRICKS_CARVED): meta 0..3 decayed mud bricks 1..4, 4 carved, 5..8 carved decayed 1..4,
 * 9 carved edge, 10..13 carved edge decayed 1..4. Mud bricks themselves are the 1.7.10 `mudBrick`.</li>
 * <li>wormDungeonPillar: 0 vertical, 1..4 vertical decayed, 5 vertical fully decayed, 6 top, 7..10 top decayed, 11 top
 * fully decayed.</li>
 * <li>mudTiles: 0 tiles, 1 tiles decayed, 2 cracked, 3 cracked decayed. In 1.12 the decayed tiles have connected
 * textures per side (rotated face models); here a decayed side uses the "island" texture when no tile is next to it in
 * that plane and the fully connected texture otherwise.</li>
 * <li>rottenBarkCarved: 16 carved rotten bark variants (meta = variant), all sides the carved texture as in the 1.12
 * blockstate.</li>
 * <li>stairs and slabs of decayed mud bricks 1..4, compacted mud slab.</li>
 * <li>weak (collapsing) blocks, 1.12 BlockGenericCollapsing: a player walking on them (not sneaking) makes them fall
 * after the tick rate, and they break where they land: weak betweenstone tiles, weak mossy betweenstone tiles, weak
 * polished limestone, weak smooth cragrock.</li>
 * <li>compactedMudMirage (1.12 BlockGenericMirage): looks like compacted mud, no collision.</li>
 * </ul>
 */
public final class MudDungeonBlocks {

    public static Block mudBricksCarved, wormDungeonPillar, mudTiles, rottenBarkCarved;
    public static Block[] decayStairs = new Block[4], decaySlabs = new Block[4];
    public static Block compactedMudSlab, weakBetweenstoneTiles, weakMossyBetweenstoneTiles, weakPolishedLimestone, weakSmoothCragrock, compactedMudMirage;

    private MudDungeonBlocks() {}

    static final String[] CARVED = {"mud_bricks_decay_1", "mud_bricks_decay_2", "mud_bricks_decay_3", "mud_bricks_decay_4", "mud_bricks_carved",
            "mud_bricks_carved_decay_1", "mud_bricks_carved_decay_2", "mud_bricks_carved_decay_3", "mud_bricks_carved_decay_4", "mud_bricks_carved_edge",
            "mud_bricks_carved_edge_decay_1", "mud_bricks_carved_edge_decay_2", "mud_bricks_carved_edge_decay_3", "mud_bricks_carved_edge_decay_4"};
    static final String[] PILLAR = {"worm_pillar_vertical", "worm_pillar_vertical_decay_1", "worm_pillar_vertical_decay_2", "worm_pillar_vertical_decay_3",
            "worm_pillar_vertical_decay_4", "worm_pillar_vertical_decay_full", "worm_pillar_top", "worm_pillar_top_decay_1", "worm_pillar_top_decay_2",
            "worm_pillar_top_decay_3", "worm_pillar_top_decay_4", "worm_pillar_top_decay_full"};

    /** A block with one texture per metadata on all sides. */
    public static class MetaBlock extends Block {
        protected final String[] textures;
        @SideOnly(Side.CLIENT)
        protected IIcon[] icons;

        public MetaBlock(Material m, String name, String[] textures, float hardness, float resistance, SoundType sound) {
            super(m);
            this.textures = textures;
            this.setHardness(hardness).setResistance(resistance);
            this.setStepSound(sound);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            this.icons = new IIcon[this.textures.length];
            for (int i = 0; i < this.textures.length; i++) this.icons[i] = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + this.textures[i]);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return this.icons[meta < this.icons.length ? meta : 0];
        }

        @Override
        public int damageDropped(int meta) { return meta; } // damageDropped

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < this.textures.length; i++) list.add(new ItemStack(item, 1, i));
        }
    }

    /** ItemBlock of a MetaBlock: subtypes, name = block name + "." + meta. */
    public static class MetaItem extends ItemBlock {
        public MetaItem(Block block) {
            super(block);
            this.setHasSubtypes(true); // setHasSubtypes
            this.setMaxDamage(0);
        }

        @Override
        public int getMetadata(int meta) { return meta; } // getMetadata

        @Override
        public String getUnlocalizedName(ItemStack stack) { // getUnlocalizedName(stack)
            return super.getUnlocalizedName() + "." + stack.getItemDamage();
        }
    }

    /** Mud tiles: decayed sides pick the island or the connected texture. */
    public static class MudTiles extends MetaBlock {
        @SideOnly(Side.CLIENT)
        private IIcon decayNews, crackedDecayNews;

        public MudTiles() {
            super(Material.rock, "mudTiles", new String[]{"mud_tiles", "mud_tiles_decay_island", "mud_tiles_cracked", "mud_tiles_cracked_decay_island"},
                    1.5F, 10.0F, Block.soundTypeStone);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            super.registerBlockIcons(reg);
            this.decayNews = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_tiles_decay_news");
            this.crackedDecayNews = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":mud_dungeon/mud_tiles_cracked_decay_news");
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) { // getIcon(world)
            int meta = w.getBlockMetadata(x, y, z);
            if (meta != 1 && meta != 3) return this.getIcon(side, meta);
            int axis = side >> 1; // 0 = y, 1 = z, 2 = x
            boolean connected = false;
            int[][] dirs = axis == 0 ? new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}} : axis == 1 ? new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}}
                    : new int[][]{{0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
            for (int[] d : dirs) {
                if (w.getBlock(x + d[0], y + d[1], z + d[2]) == this) {
                    int m = w.getBlockMetadata(x + d[0], y + d[1], z + d[2]);
                    if (m == 1 || m == 3) connected = true;
                }
            }
            return connected ? (meta == 1 ? this.decayNews : this.crackedDecayNews) : this.getIcon(side, meta);
        }
    }

    /** 1.12 BlockGenericCollapsing. */
    public static class Collapsing extends BlockFalling {
        public Collapsing(Material m, String name, String texture) {
            super(m);
            this.setHardness(1.5F).setResistance(10.0F);
            this.setStepSound(Block.soundTypeStone);
            this.setBlockName(WoDBetweenlandsBackport.MODID + "." + name);
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + texture);
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public void onBlockAdded(World w, int x, int y, int z) { } // onBlockAdded: does not fall on its own

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) { } // onNeighborBlockChange

        @Override
        public void onEntityWalking(World w, int x, int y, int z, Entity e) { // onEntityWalking
            if (!w.isRemote && e instanceof EntityPlayer && !e.isSneaking()) w.scheduleBlockUpdate(x, y, z, this, this.tickRate(w)); // scheduleBlockUpdate
        }

        @Override
        public void updateTick(World w, int x, int y, int z, Random rand) { // updateTick
            if (w.isRemote || !BlockFalling.func_149831_e(w, x, y - 1, z) || y < 0) return; // canFallBelow
            w.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "dig.stone", 0.5F, 0.6F);
            EntityFallingBlock f = new EntityFallingBlock(w, x + 0.5F, y + 0.5F, z + 0.5F, this, w.getBlockMetadata(x, y, z));
            f.field_145812_b = 1; // fallTime: else it removes itself at once in 1.7.10 when the block is still there
            w.setBlockToAir(x, y, z); // setBlockToAir
            w.spawnEntityInWorld(f);
        }

        @Override
        public void func_149828_a(World w, int x, int y, int z, int meta) { // onEndFalling (func_149828_a(World,IIII))
            if (w.isRemote) return;
            w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(this) + (meta << 12)); // break particles and sound
            w.setBlockToAir(x, y, z);
        }
    }

    /** 1.12 BlockGenericMirage: compacted mud without collision. */
    public static class Mirage extends Block {
        public Mirage() {
            super(Material.ground); // ground
            this.setHardness(1.2F).setResistance(10.0F);
            this.setStepSound(Block.soundTypeGravel); // gravel sound
            this.setBlockName(WoDBetweenlandsBackport.MODID + ".compactedMudMirage");
            this.setBlockTextureName(WoDBetweenlandsBackport.MODID + ":compacted_mud");
            this.setCreativeTab(BLCreativeTabs.blocks);
        }

        @Override
        public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; } // getCollisionBoundingBoxFromPool

        @Override
        public boolean isOpaqueCube() { return false; } // isOpaqueCube
    }

    private static Block reg(Block b, String name) {
        GameRegistry.registerBlock(b, name);
        return b;
    }

    public static void register() {
        Block.SoundType stone = Block.soundTypeStone, wood = Block.soundTypeWood;
        Material rock = Material.rock;
        mudBricksCarved = new MetaBlock(rock, "mudBricksCarved", CARVED, 1.5F, 10.0F, stone);
        GameRegistry.registerBlock(mudBricksCarved, MetaItem.class, "mudBricksCarved");
        wormDungeonPillar = new MetaBlock(rock, "wormDungeonPillar", PILLAR, 1.5F, 10.0F, stone);
        GameRegistry.registerBlock(wormDungeonPillar, MetaItem.class, "wormDungeonPillar");
        mudTiles = new MudTiles();
        GameRegistry.registerBlock(mudTiles, MetaItem.class, "mudTiles");
        String[] bark = new String[16];
        for (int i = 0; i < 16; i++) bark[i] = "rotten_bark_carved_" + (i + 1);
        rottenBarkCarved = new MetaBlock(Material.wood, "rottenBarkCarved", bark, 2.0F, 5.0F, wood);
        GameRegistry.registerBlock(rottenBarkCarved, MetaItem.class, "rottenBarkCarved");

        String m = WoDBetweenlandsBackport.MODID + ".";
        for (int i = 0; i < 4; i++) {
            String name = "mudBrickDecay" + (i + 1);
            decayStairs[i] = new BlockBLStairs(mudBricksCarved, i).setBlockName(m + name + "Stairs");
            GameRegistry.registerBlock(decayStairs[i], name + "Stairs");
            decaySlabs[i] = slab(name, mudBricksCarved, i);
        }
        compactedMudSlab = slab("compactedMud", WoDBetweenlandsBackport.compactedMud, 0);

        weakBetweenstoneTiles = reg(new Collapsing(rock, "weakBetweenstoneTiles", "weak_betweenstone_tiles"), "weakBetweenstoneTiles");
        weakMossyBetweenstoneTiles = reg(new Collapsing(rock, "weakMossyBetweenstoneTiles", "weak_mossy_betweenstone_tiles"), "weakMossyBetweenstoneTiles");
        weakPolishedLimestone = reg(new Collapsing(rock, "weakPolishedLimestone", "weak_polished_limestone"), "weakPolishedLimestone");
        weakSmoothCragrock = reg(new Collapsing(rock, "weakSmoothCragrock", "weak_smooth_cragrock"), "weakSmoothCragrock");
        compactedMudMirage = reg(new Mirage(), "compactedMudMirage");
    }

    private static Block slab(String name, Block base, int meta) {
        BackportStone.SlabOf slab = new BackportStone.SlabOf(false, base, meta, name + "Slab", null);
        BackportStone.SlabOf slabDouble = new BackportStone.SlabOf(true, base, meta, name + "Slab", slab);
        GameRegistry.registerBlock(slab, BackportStone.SlabItem.class, name + "Slab", slab, slabDouble, false);
        GameRegistry.registerBlock(slabDouble, BackportStone.SlabItem.class, name + "SlabDouble", slab, slabDouble, true);
        return slab;
    }
}
