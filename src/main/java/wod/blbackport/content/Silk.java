package wod.blbackport.content;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.misc.ItemGeneric;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockMothHouse;
import wod.blbackport.block.BlockWeedwoodBushInfested;
import wod.blbackport.item.ItemSilkMask;

/**
 * Silk (3.9.6, stage 8): silk grubs, cocoons and thread, the moth house, the silk mask and the infested weedwood bushes.
 * 1.12 gets grubs only from bushes infested by a pheromone (not ported, author); here the infested bushes also occur
 * naturally: in a Betweenlands chunk with the chance "Infested Weedwood Bush Chance" a weedwood bush (and up to three
 * bushes joined to it) becomes infested at stage 1..3. Recipes as 1.12: moth house (thatch, weedwood sticks, reed rope,
 * weedwood slabs, weedwood chest), silk mask (reed rope, silk thread), cocoon -> 2 silk thread.
 */
public final class Silk implements IWorldGenerator {

    public static Item silkGrub, silkGrubCocoon, silkThread, silkMask;
    public static Block mothHouse;
    public static final Block[] infestedBushes = new Block[4];

    public static float bushChance = 0.4F, stageChance = 0.25F;

    private Silk() {}

    public static void loadConfig(Configuration config) {
        bushChance = config.getFloat("Infested Weedwood Bush Chance", "worldgen", 0.4F, 0.0F, 1.0F,
                "Chance per Betweenlands chunk that a weedwood bush there (and up to 3 bushes joined to it) is infested by silk moths (stage 1..3). "
                + "Not in 3.9.6, where only a pheromone (not ported) infests bushes. Only new chunks.");
        stageChance = config.getFloat("Infested Bush Stage Chance", "general", 0.25F, 0.01F, 1.0F,
                "Chance that a random tick moves an infested weedwood bush to its next stage (moths, grubs, cocoons, decay, then a dead bush and a Swarm). "
                + "1.12: 1 (every random tick, about a minute a stage); lower here so the natural ones last a few minutes per stage.");
    }

    public static void register() {
        silkGrub = new ItemFood(1, 0.2F, false).setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".silkGrub")
                .setTextureName(WoDBetweenlandsBackport.MODID + ":silk/silk_grub").setCreativeTab(BLCreativeTabs.items);
        silkGrubCocoon = new Item().setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".silkGrubCocoon")
                .setTextureName(WoDBetweenlandsBackport.MODID + ":silk/silk_grub_cocoon").setCreativeTab(BLCreativeTabs.items);
        silkThread = new Item().setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".silkThread")
                .setTextureName(WoDBetweenlandsBackport.MODID + ":silk/silk_thread").setCreativeTab(BLCreativeTabs.items);
        silkMask = new ItemSilkMask();
        GameRegistry.registerItem(silkGrub, "silkGrub");
        GameRegistry.registerItem(silkGrubCocoon, "silkGrubCocoon");
        GameRegistry.registerItem(silkThread, "silkThread");
        GameRegistry.registerItem(silkMask, "silkMask");

        mothHouse = GameRegistry.registerBlock(new BlockMothHouse(), "mothHouse");
        GameRegistry.registerTileEntity(BlockMothHouse.Tile.class, WoDBetweenlandsBackport.MODID + ":mothHouse");
        for (int i = 0; i < 4; i++) {
            infestedBushes[i] = GameRegistry.registerBlock(new BlockWeedwoodBushInfested(i + 1), "weedwoodBushInfested" + (i + 1));
        }

        GameRegistry.addRecipe(new ItemStack(mothHouse), "DDD", "SRS", "WCW",
                'D', BLBlockRegistry.thatch,
                'S', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1),
                'R', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1),
                'W', new ItemStack(BLBlockRegistry.weedwoodPlankSlab),
                'C', BLBlockRegistry.weedwoodChest);
        GameRegistry.addRecipe(new ItemStack(silkMask), " R ", "R R", "SSS",
                'R', ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1),
                'S', silkThread);
        GameRegistry.addShapelessRecipe(new ItemStack(silkThread, 2), silkGrubCocoon);

        GameRegistry.registerWorldGenerator(new Silk(), 20);
    }

    // ------------------------------------------------------------------------------------------- natural infestation

    @Override
    public void generate(Random rand, int chunkX, int chunkZ, World world, IChunkProvider gen, IChunkProvider provider) {
        if (!(world.provider instanceof WorldProviderBetweenlands) || bushChance <= 0 || rand.nextFloat() >= bushChance) return;
        int cx = chunkX * 16 + 8, cz = chunkZ * 16 + 8;
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = cx + rand.nextInt(16), z = cz + rand.nextInt(16);
            int top = world.getHeightValue(x, z); // getHeightValue: above the bush itself
            for (int y = top; y > top - 4 && y > 0; y--) {
                if (world.getBlock(x, y, z) != BLBlockRegistry.weedwoodBush) continue;
                if (wod.blbackport.world.gen.mud.SludgeDungeons.get(world).dungeonAt(x, y, z) != null) continue; // WoD: not inside a Sludge Worm Dungeon
                int stage = 1 + rand.nextInt(3);
                Block b = BlockWeedwoodBushInfested.forStage(stage);
                world.setBlock(x, y, z, b, 0, 2);
                int more = 0;
                int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
                for (int[] d : dirs) {
                    if (more >= 3) break;
                    if (world.getBlock(x + d[0], y + d[1], z + d[2]) == BLBlockRegistry.weedwoodBush) {
                        world.setBlock(x + d[0], y + d[1], z + d[2], b, 0, 2);
                        more++;
                    }
                }
                FMLLog.info("[WoDBLBackport] Infested weedwood bush (stage %d, %d blocks) at %d %d %d", stage, more + 1, x, y, z);
                return;
            }
        }
    }
}
