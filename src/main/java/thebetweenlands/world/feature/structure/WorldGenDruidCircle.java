package thebetweenlands.world.feature.structure;

import java.util.Random;

import cpw.mods.fml.common.IWorldGenerator;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.utils.confighandler.ConfigHandler;

public class WorldGenDruidCircle implements IWorldGenerator {
	private final int height = 4;
	private final int baseRadius = 6;
	private final int checkRadius = 32;

	@Override
	public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator, IChunkProvider chunkProvider) {
		if(world.provider.dimensionId == 0) {
			generate(world, random, chunkX * 16, chunkZ * 16);
		}
	}

	/**
	 * WoD: the site search of WoDCompat 1.28 (was a mixin there), see thebetweenlands.wod.DruidCircles. The mod compared
	 * the block at getHeightValue (the first block above the ground) with the biome top block, so the check almost
	 * never passed, and only swamps were tried. Now one candidate chunk per grid cell (Druid Circle Min Distance),
	 * swamp/forest/plains/snowy biomes, ground by the top solid block (under tree crowns), no buildings near.
	 * Frequency of Druid Circles in the BL config no longer does anything.
	 */
	private void generate(World world, Random random, int startX, int startZ) {
		if (!thebetweenlands.wod.DruidCircles.isCandidateChunk(world, startX, startZ)) return;
		java.util.Map<String, Integer> reasons = new java.util.TreeMap<String, Integer>();
		for (int i = 0; i < thebetweenlands.wod.DruidCircles.ATTEMPTS; i++) {
			int x = thebetweenlands.wod.DruidCircles.randomCenter(random, startX);
			int z = thebetweenlands.wod.DruidCircles.randomCenter(random, startZ);
			int ground = thebetweenlands.wod.DruidCircles.findGround(world, x, z);
			if (ground >= 0 && !thebetweenlands.wod.DruidCircles.isNearBuilding(world, x, ground, z)) {
				if (generateStructure(world, random, x, ground + 1, z)) {
					thebetweenlands.wod.DruidCircles.logPlaced(world, x, ground + 1, z);
					return;
				}
				thebetweenlands.wod.DruidCircles.lastReason = "rejected by the mod";
			}
			String reason = thebetweenlands.wod.DruidCircles.lastReason.startsWith("buildings near") ? "buildings near" : thebetweenlands.wod.DruidCircles.lastReason;
			Integer count = reasons.get(reason);
			reasons.put(reason, count == null ? 1 : count + 1);
		}
		thebetweenlands.wod.DruidCircles.logNoSite(startX, startZ, reasons.toString());
	}

	public boolean generateStructure(World world, Random rand, int x, int y, int z) {
		// air check
		for(int newX = x - baseRadius; newX <= x + baseRadius; ++newX) {
			for(int newZ = z - baseRadius; newZ <= z + baseRadius; ++newZ) {
				for(int newY = y + 1; newY < y + height; ++newY) {
					if(!world.isAirBlock(newX, newY, newZ) && !world.getBlock(newX, newY, newZ).isReplaceable(world, newX, newY, newZ)) {
						return false;
					}
				}
			}
		}

		//circle
		for( int newX = baseRadius * -1; newX <= baseRadius; ++newX ) {
			for( int newZ = baseRadius * -1; newZ <= baseRadius; ++newZ ) {
				double dSq = newX * newX + newZ * newZ;
				if( Math.round(Math.sqrt(dSq)) == baseRadius && newX % 2 == 0 && newZ % 2 == 0 ) {
					placePillar(world, x + newX, y, z + newZ, rand);
				} else if( Math.round(Math.sqrt(dSq)) == baseRadius && newX % 2 != 0 && newZ % 2 != 0 ) {
					placeAir(world, x + newX, y, z + newZ);
				}

				if( Math.round(Math.sqrt(dSq)) <= baseRadius ) {
					world.setBlock(x + newX, y - 1, z + newZ, Blocks.grass);
				}
			}
		}

		world.setBlock(x, y, z, BLBlockRegistry.druidAltar);
		world.setBlock(x, y - 1, z, BLBlockRegistry.druidSpawner);

		return true;
	}

	private void placeAir(World world, int x, int y, int z) {
		for( int yNew = y; height + y >= yNew; ++yNew ) {
			world.setBlock(x, yNew, z, Blocks.air);
		}
	}

	private void placePillar(World world, int x, int y, int z, Random rand) {
		int randHeight = rand.nextInt(3) + 3;
		for( int yy = y; randHeight + y >= yy; ++yy ) {
			int randDirection = rand.nextInt(4);
			if( rand.nextBoolean() ) {
				world.setBlock(x, yy, z, getRandomBlock(rand), randDirection, 3);
			} else {
				world.setBlock(x, yy, z, Blocks.stone);
				for( int vineCount = 0; vineCount < 4; vineCount++ ) {
					setRandomFoliage(world, x, yy, z, rand);
				}
			}
		}
	}

	private void setRandomFoliage(World world, int x, int y, int z, Random rand) {
		switch( rand.nextInt(4) ) { // get random side
		case 0:
			if( world.getBlock(x + 1, y, z) == Blocks.air ) {
				world.setBlock(x + 1, y, z, Blocks.vine, 2, 3);
			}
			break;
		case 1:
			if( world.getBlock(x - 1, y, z) == Blocks.air ) {
				world.setBlock(x - 1, y, z, Blocks.vine, 8, 3);
			}
			break;
		case 2:
			if( world.getBlock(x, y, z + 1) == Blocks.air ) {
				world.setBlock(x, y, z + 1, Blocks.vine, 4, 3);
			}
			break;
		case 3:
			if( world.getBlock(x, y, z - 1) == Blocks.air ) {
				world.setBlock(x, y, z - 1, Blocks.vine, 1, 3);
			}
			break;
		}
	}

	private Block getRandomBlock(Random rand) {
		switch( rand.nextInt(5) ) {
		case 0: return BLBlockRegistry.druidStone1;
		case 1: return BLBlockRegistry.druidStone2;
		case 2: return BLBlockRegistry.druidStone3;
		case 3: return BLBlockRegistry.druidStone4;
		case 4: return BLBlockRegistry.druidStone5;
		default: return Blocks.stone;
		}
	}
}
