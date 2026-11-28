package wod.blbackport.world;

import cpw.mods.fml.common.IWorldGenerator;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.world.ChunkProviderBetweenlands;
import thebetweenlands.world.WorldProviderBetweenlands;
import thebetweenlands.world.biomes.BiomeDeepWaters;
import thebetweenlands.world.biomes.BiomePatchyIslands;
import thebetweenlands.world.biomes.BiomeSwampLands;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.BlockBarnacle;
import wod.blbackport.world.gen.WorldGenHearthgroveTree;
import wod.blbackport.world.gen.WorldGenNibbletwigTree;

/**
 * 1.12 biome decorator entries for the backported trees and barnacles, run after BL's own decoration of a new chunk
 * (only the Betweenlands dimension). Positions are picked the 1.12 way (DecoratorPositionProvider): x/z in the
 * populated 2x2 chunk area with a padding, y = height at the chunk corner + nextInt(16) - 8, so most attempts fail
 * on purpose and the counts below are the 1.12 numbers:
 *   Swamplands: 100 Nibbletwig trees (padding 10, air above swamp/dead grass, tree noise > -0.25);
 *   Patchy Islands: 5 Hearthgrove trees (padding 12, on grass, or in swamp water on dirt/mud/peat, tree noise);
 *   Deep Waters: barnacle clusters (padding 8, air above a full block, then tries +-8 in swamp water). 1.12 has 500
 *   attempts and 256 tries, but there barnacles need an opaque block, which BL 1.7.10 mud is not; on mud the 1.12 numbers
 *   covered the whole sea floor (0.11-0.13), so 50 attempts and 64 tries (author: far too many).
 */
public class BackportDecorator implements IWorldGenerator {

    public static int nibbletwigAttempts = 100, hearthgroveAttempts = 5, barnacleAttempts = 50, barnacleClusterTries = 64;
    /** Also generate the 1.12 dead trunk / rotten Weedwood tree; the 1.7.10 ones stay too (author: both, for variety). */
    public static boolean deadTrunk112 = true, rottenTree112 = true;
    /** Read by MixinBLRottenTreeIvy while a rotten tree is being generated (1.12: half of the trees). */
    public static boolean rottenTreeIvy = true;
    /** Stage 4B: 3.9.6 sunken idol heads (Patchy Islands) and underwater ruins (Deep Waters), 0.3 a chunk each. */
    public static float chiromawNestChance = 0.15F;
    public static int wightFortressExtraAttempts = 1;
    public static boolean sunkenIdolHeads = true, underwaterRuins = true, undergroundRuins = true, chiromawNests = true, spiritTrees = true, sludgeWormDungeons = true;
    /** Block at the 1.12 armour stand spot of the Sludge Worm Dungeon crypt ("modid:name" or "modid:name:meta"; empty = valonite block). */
    public static String cryptRewardBlock = "";
    public static String[] sludgeMenaceLoot = {"wodblbackport:ringOfMireWalking", "thebetweenlands:valoniteBlock"};
    private final wod.blbackport.world.gen.WorldGenSunkenIdolHead idolHead = new wod.blbackport.world.gen.WorldGenSunkenIdolHead();
    private final wod.blbackport.world.gen.WorldGenUnderwaterRuins ruins = new wod.blbackport.world.gen.WorldGenUnderwaterRuins();
    private final wod.blbackport.world.gen.WorldGenUndergroundRuins undergroundRuinsGen = new wod.blbackport.world.gen.WorldGenUndergroundRuins();

    private final WorldGenNibbletwigTree nibbletwig = new WorldGenNibbletwigTree(false);
    private final WorldGenHearthgroveTree hearthgrove = new WorldGenHearthgroveTree(false);
    private final wod.blbackport.world.gen.WorldGenDeadTrunk deadTrunk = new wod.blbackport.world.gen.WorldGenDeadTrunk();
    private final thebetweenlands.world.feature.trees.WorldGenSmallWeedWoodTree rottenTree = new thebetweenlands.world.feature.trees.WorldGenSmallWeedWoodTree();

    public static void loadConfig(Configuration config) {
        nibbletwigAttempts = config.getInt("Nibbletwig Tree Attempts", "worldgen", 100, 0, 1000,
                "1.12 Swamplands attempts per chunk (most fail by design, as in 1.12).");
        hearthgroveAttempts = config.getInt("Hearthgrove Tree Attempts", "worldgen", 5, 0, 1000,
                "1.12 Patchy Islands attempts per chunk.");
        deadTrunk112 = config.getBoolean("Dead Trunk 1.12", "worldgen", true,
                "Also generate the 1.12 Swamplands dead trunks (2.25 attempts per chunk, sunk 8-12 blocks, taller, ivy on 1 in 5); the 1.7.10 ones stay.");
        rottenTree112 = config.getBoolean("Rotten Weedwood Tree 1.12", "worldgen", true,
                "Also generate the 1.12 Sludge Plains rotten Weedwood trees (4 attempts on mud, poison ivy on half of them); the 1.7.10 ones stay.");
        barnacleAttempts = config.getInt("Barnacle Cluster Attempts", "worldgen", 50, 0, 5000,
                "Deep Waters cluster attempts per chunk (1.12: 500, far too many on 1.7.10 mud floors).");
        barnacleClusterTries = config.getInt("Barnacle Cluster Tries", "worldgen", 64, 1, 256,
                "Spots tried per barnacle cluster (1.12: 256).");
        sunkenIdolHeads = config.getBoolean("Sunken Idol Heads", "worldgen", true,
                "3.9.6 sunken idol heads in Patchy Islands (0.3 attempts per chunk, on the bottom under water, chest with loot below).");
        undergroundRuins = config.getBoolean("Underground Ruins", "worldgen", true,
                "3.9.6 underground ruins: six small pitstone ruins with loot pots on the pitstone floor of caves, all Betweenlands biomes (200 attempts per chunk as in 1.12, most fail).");
        underwaterRuins = config.getBoolean("Underwater Ruins", "worldgen", true,
                "3.9.6 underwater cragrock ruins in Deep Waters (0.3 attempts per chunk; shelter, arch, pillars, ring, shrine with an Angler spawner).");
        spiritTrees = config.getBoolean("Spirit Trees", "worldgen", true,
                "3.9.6 Spirit Tree in Swamplands Clearings (one attempt per chunk where the clearing reaches 36 blocks in all four directions; tree, two circles of wisp posts, roots).");
        sludgeWormDungeons = config.getBoolean("Sludge Worm Dungeons", "worldgen", true,
                "3.9.6 Sludge Worm Dungeon in Sludge Plains Clearings (one attempt per chunk where the clearing reaches 45 blocks in all four directions; light tower, 7-level maze, crypt, decay pit).");
        cryptRewardBlock = config.getString("Sludge Worm Dungeon Crypt Reward Block", "worldgen", "",
                "Reward block in the crypt of the Sludge Worm Dungeon (behind the Crypt Crawler rune door of maze level 5), where 1.12 has an armour stand with ancient armour. "
                + "\"modid:name\" or \"modid:name:meta\", e.g. \"Thaumcraft:blockCosmeticSolid:4\"; empty = Betweenlands valonite block. Not protected by the dungeon guard.").trim();
        sludgeMenaceLoot = config.getStringList("Sludge Menace Loot", "worldgen", new String[] {"wodblbackport:ringOfMireWalking", "thebetweenlands:valoniteBlock"},
                "Items the Sludge Menace (boss of the Sludge Worm Dungeon) drops on death, one per line: \"modid:name\", \"modid:name:meta\" or \"modid:name:meta:count\" "
                + "(meta * = 0), e.g. \"minecraft:diamond:0:3\". The 1.12 loot (ring of dispersion, amulet slot) does not exist in 1.7.10. Unknown names are skipped with a warning in the log.");
        chiromawNests = config.getBoolean("Chiromaw Matriarch Nests", "worldgen", true,
                "3.9.6 Chiromaw Matriarch nests on the floating islands of Raised Isles (cragrock pile, nest, matriarch, eggs and items).");
        chiromawNestChance = config.getFloat("Chiromaw Matriarch Nest Chance", "worldgen", 0.15F, 0.0F, 1.0F,
                "Attempts per Raised Isles chunk to place a Chiromaw Matriarch nest (3.9.6: 0.15).");
        wightFortressExtraAttempts = config.getInt("Wight Fortress Extra Attempts", "worldgen", 1, 0, 16,
                "Extra attempts per Marsh chunk for the Betweenlands 1.7.10 Wight Fortress at a random point of the chunk (the mod itself tries only at the chunk corner, y 81, "
                + "where the four corners of a 32 x 32 area must be mixed ground with air above and the whole 32 x 42 x 32 volume air). 0 = as the mod.");
    }

    @Override
    public void generate(Random rand, int chunkX, int chunkZ, World world, IChunkProvider gen, IChunkProvider provider) {
        if (!(world.provider instanceof WorldProviderBetweenlands)) return;
        int cx = chunkX * 16, cz = chunkZ * 16;
        BiomeGenBase biome = world.getBiomeGenForCoords(cx + 16, cz + 16);
        int baseY = world.getHeightValue(cx, cz); // getHeightValue at the chunk corner, as 1.12 DecoratorPositionProvider
        CaveDecor.populate(world, rand, cx, cz); // 3.9.6 populateCaves (new parts), all biomes
        boolean treesHere = !(gen instanceof ChunkProviderBetweenlands)
                || ((ChunkProviderBetweenlands) gen).evalTreeNoise(cx * 0.01, cz * 0.01) > -0.25; // canShortThingsGenerateHere

        if (biome instanceof BiomeSwampLands && deadTrunk112) {
            // 1.12 BiomeDecoratorSwamplands: generate(2.25F, generateDeadTrunk), before the trees
            int n = 2 + (rand.nextFloat() <= 0.25F ? 1 : 0);
            for (int i = 0; i < n; i++) {
                int x = cx + pad(rand, 8), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 8);
                if (world.isAirBlock(x, y, z) && isMixedGround(world.getBlock(x, y - 1, z))) {
                    this.deadTrunk.generate(world, rand, x, y - 1 - (8 + rand.nextInt(5)), z);
                }
            }
        }
        if (biome instanceof thebetweenlands.world.biomes.BiomeSludgePlains && !BiomeClearings.isSludgePlainsClearing(biome) && rottenTree112 && treesHere) {
            // 1.12 BiomeDecoratorSludgePlains: generate(4, generateRottenWeedwoodTree), padding 14, on mud
            for (int i = 0; i < 4; i++) {
                int x = cx + pad(rand, 14), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 14);
                if (world.isAirBlock(x, y, z) && world.getBlock(x, y - 1, z) == BLBlockRegistry.mud) {
                    rottenTreeIvy = rand.nextInt(2) == 0;
                    try {
                        this.rottenTree.generate(world, rand, x, y - 1, z);
                    } finally {
                        rottenTreeIvy = true;
                    }
                }
            }
        }
        if (biome instanceof BiomePatchyIslands && sunkenIdolHeads && rand.nextFloat() <= 0.3F) {
            // 1.12 BiomeDecoratorPatchyIslands: generate(0.3F, generateSunkenIdolHead): mixed ground below, water above
            int x = cx + pad(rand, 8), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 8);
            if (isMixedGround(world.getBlock(x, y - 1, z)) && world.getBlock(x, y + 1, z) == BLBlockRegistry.swampWater) {
                this.idolHead.generate(world, rand, x, y, z);
            }
        }
        if (biome instanceof BiomeDeepWaters && underwaterRuins && rand.nextFloat() <= 0.3F) {
            // 1.12 BiomeDecoratorDeepWaters: generate(0.3F, generateUnderwaterRuins), same check
            int x = cx + pad(rand, 8), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 8);
            if (isMixedGround(world.getBlock(x, y - 1, z)) && world.getBlock(x, y + 1, z) == BLBlockRegistry.swampWater) {
                this.ruins.generate(world, rand, x, y, z);
            }
        }
        if (undergroundRuins) {
            // 1.12 BiomeDecoratorBetweenlands: generate(200, generateUndergroundRuins), all biomes: x/z padding 10, y 15 + nextInt(20)
            // (cave water 15 .. under the pitstone top 45), air with underground below; here y 20 + nextInt(14) (cave water 20, pitstone 34)
            for (int i = 0; i < 200; i++) {
                int x = cx + pad(rand, 10), y = wod.blbackport.world.gen.WorldGenUndergroundRuins.CAVE_WATER_HEIGHT + rand.nextInt(14), z = cz + pad(rand, 10);
                if (world.isAirBlock(x, y, z) && world.getBlock(x, y - 1, z).getMaterial() == net.minecraft.block.material.Material.rock
                        && wod.blbackport.world.gen.mud.SludgeDungeons.get(world).dungeonAt(x, y, z) == null) {
                    this.undergroundRuinsGen.generate(world, rand, x, y, z);
                }
            }
        }
        if (biome instanceof thebetweenlands.world.biomes.BiomeMarsh) {
            // extra Wight Fortress attempts (author: a bit more often); same checks as BL 1.7.10 DecorationHelper.generateWightFortress
            for (int i = 0; i < wightFortressExtraAttempts; i++) {
                int x = cx + rand.nextInt(16), y = 81, z = cz + rand.nextInt(16);
                if (fortressCorner(world, x, y, z) && fortressCorner(world, x + 32, y, z + 32) && fortressCorner(world, x + 32, y, z) && fortressCorner(world, x, y, z + 32)) {
                    if (this.wightFortress.generate(world, rand, x, y, z)) {
                        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Extra Wight Fortress at %d %d %d", x, y, z);
                    }
                }
            }
        }
        if (biome instanceof BiomeRaisedIsles && CaveDecor.simulacra) {
            // 3.9.6 BiomeDecoratorRaisedIsles: generate(3, generateRootmanSimulacrum): y = 136 + nextInt(32) (1.12), here 40 lower
            for (int i = 0; i < 3; i++) {
                int x = cx + pad(rand, 8), y = wod.blbackport.world.gen.FloatingIslands.ISLAND_MIN_Y - 9 + rand.nextInt(32), z = cz + pad(rand, 8);
                wod.blbackport.world.gen.WorldGenSimulacrum.generate(world, rand, x, y, z, wod.blbackport.world.gen.WorldGenSimulacrum.ROOTMAN);
            }
        }
        if (spiritTrees && BiomeClearings.isSwamplandsClearing(biome)) {
            // 3.9.6 BiomeDecoratorSwamplandsClearing: generate(1, generateSwamplandsClearingSpiritTree), first of its decorations
            wod.blbackport.world.gen.WorldGenSpiritTree.generateInClearing(world, rand, cx, cz, biome);
        }
        if (sludgeWormDungeons && BiomeClearings.isSludgePlainsClearing(biome)) {
            // 3.9.6 BiomeDecoratorSludgePlainsClearing: generate(1, generateSludgePlainsClearingDungeon), first of its decorations
            wod.blbackport.world.gen.mud.WorldGenSludgeWormDungeon.generateInClearing(world, rand, cx, cz, biome);
        }
        if (biome instanceof BiomeRaisedIsles && chiromawNests && rand.nextFloat() <= chiromawNestChance) {
            // 3.9.6 BiomeDecoratorRaisedIsles (after the Coarse Islands decoration): generate(0.15F, generateChiromawMatriarchNest):
            // getRandomPos(6), world height there, air with mixed ground below, y >= 145 (here the floating island height)
            int x = cx + pad(rand, 6), z = cz + pad(rand, 6);
            int y = world.getHeightValue(x, z);
            if (world.isAirBlock(x, y, z) && isMixedGround(world.getBlock(x, y - 1, z)) && y >= wod.blbackport.world.gen.FloatingIslands.ISLAND_MIN_Y) {
                wod.blbackport.world.gen.WorldGenChiromawNest.generate(world, rand, x, y - 1, z);
            }
        }
        if (biome instanceof BiomeSwampLands && treesHere) {
            for (int i = 0; i < nibbletwigAttempts; i++) {
                int x = cx + pad(rand, 10), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 10);
                if (world.isAirBlock(x, y, z) && isGrass(world.getBlock(x, y - 1, z))) {
                    this.nibbletwig.generate(world, rand, x, y - 1, z);
                }
            }
        } else if (biome instanceof BiomePatchyIslands && treesHere) {
            for (int i = 0; i < hearthgroveAttempts; i++) {
                int x = cx + pad(rand, 12), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 12);
                Block below = world.getBlock(x, y - 1, z);
                if (world.isAirBlock(x, y, z) && isGrass(below)
                        || world.getBlock(x, y, z) == BLBlockRegistry.swampWater && isDirt(below)) {
                    this.hearthgrove.generate(world, rand, x, y - 1, z);
                }
            }
        } else if (biome instanceof BiomeDeepWaters) {
            for (int i = 0; i < barnacleAttempts; i++) {
                int x = cx + pad(rand, 8), y = baseY + rand.nextInt(16) - 8, z = cz + pad(rand, 8);
                Block below = world.getBlock(x, y - 1, z);
                if (world.isAirBlock(x, y, z) && below.renderAsNormalBlock()) { // 1.12 isFullCube (mud is not opaque here)
                    int n = barnacleCluster(world, rand, x, y, z);
                    if (n > 0) cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Barnacle cluster at %d %d %d: %d", x, y, z, n);
                }
            }
        }
    }

    /** 1.12 DecoratorPositionProvider.offsetXZ(padding). */
    private static int pad(Random rand, int padding) {
        return rand.nextInt(32 - padding * 2) + padding;
    }

    /** 1.12 SurfaceType.GRASS. */
    private static boolean isGrass(Block b) {
        return b == BLBlockRegistry.swampGrass || b == BLBlockRegistry.deadGrass;
    }

    private final thebetweenlands.world.feature.structure.WorldGenWightFortress wightFortress = new thebetweenlands.world.feature.structure.WorldGenWightFortress();

    /** BL 1.7.10 DecorationHelper.checkSurface(MIXED, x, y, z): mixed ground below, air at the point. */
    private static boolean fortressCorner(World w, int x, int y, int z) {
        return thebetweenlands.world.biomes.decorators.data.SurfaceType.MIXED.matchBlock(w.getBlock(x, y - 1, z)) && w.isAirBlock(x, y, z);
    }

    /** 1.12 SurfaceType.MIXED_GROUND (grass, dirt, sand, cragrock) with the 1.7.10 blocks. */
    public static boolean isMixedGround(Block b) {
        return isGrass(b) || isDirt(b) || b == BLBlockRegistry.silt || b == BLBlockRegistry.genericStone;
    }

    /** 1.12 SurfaceType.DIRT with the 1.7.10 blocks. */
    private static boolean isDirt(Block b) {
        return b == BLBlockRegistry.swampDirt || b == BLBlockRegistry.mud || b == BLBlockRegistry.peat
                || b == BLBlockRegistry.sludgyDirt;
    }

    /** 1.12 WorldGenBarnacleCluster(BARNACLE_1_2, offset 8, attempts 256): stage 1 clusters on solid faces in water. */
    private static int barnacleCluster(World world, Random rand, int x, int y, int z) {
        int placed = 0;
        while (y > 0 && (world.isAirBlock(x, y, z) || world.getBlock(x, y, z).isLeaves(world, x, y, z))) y--;
        for (int i = 0; i < barnacleClusterTries; i++) {
            int px = x + rand.nextInt(8) - rand.nextInt(8);
            int py = y + rand.nextInt(5) - rand.nextInt(5);
            int pz = z + rand.nextInt(8) - rand.nextInt(8);
            if (world.getBlock(px, py, pz) != BLBlockRegistry.swampWater || world.getBlockMetadata(px, py, pz) != 0) continue;
            int facing = rand.nextInt(6); // the way the barnacle points; it sits on the opposite side
            int attach = facing ^ 1;
            if (BlockBarnacle.canAttach(world, px, py, pz, attach)) {
                world.setBlock(px, py, pz, WoDBetweenlandsBackport.barnacle, attach, 2);
                placed++;
            }
        }
        return placed;
    }
}
