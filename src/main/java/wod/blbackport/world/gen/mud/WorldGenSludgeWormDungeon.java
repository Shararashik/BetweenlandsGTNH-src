package wod.blbackport.world.gen.mud;

import java.util.*;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.inventory.IInventory;
import thebetweenlands.world.loot.LootTables;
import thebetweenlands.world.loot.LootUtil;
import wod.blbackport.world.gen.mud.SludgeDungeons.Box;

/**
 * 1.12-dev WorldGenSludgeWormDungeon, ported through the 1.12 shims of this package (BlockPos, IBlockState, EnumFacing, W).
 * Differences: the BL world storage (locations, shared loot pool, location guard) is {@link SludgeDungeons}; loot comes
 * from the BL 1.7.10 tables (urns and alcoves: dungeon pot loot, chests: dungeon chest loot, shelves: pot loot); the
 * maze random is the generator one; entities and blocks of later parts (decay pit, triggered falling blocks, Crypt
 * Crawler ground spawner, moving walls) are placed since 0.80.
 */
public class WorldGenSludgeWormDungeon {
	/** 1.12: clearing base height + 1 (124 + 1); here the clearing land top is layer 80 + 4 (ClearingLandFeature), + 1 is 85 - 1. */
	public static final int CLEARING_Y = 84;

	private SludgeWormMazeBlockHelper blockHelper;
	private SludgeWormMazeMicroBuilds microBuild;
	private LightTowerBuildParts lightTowerBuild;
	private DecayPitBuildParts decayPitBuild;

	private SludgeDungeons.Dungeon location;
	private Random lootRng;
	public int lootContainers;

	private static final ThreadLocal<Boolean> CASCADING_GEN_MUTEX = new ThreadLocal<Boolean>() {
		@Override
		protected Boolean initialValue() {
			return false;
		}
	};

	public WorldGenSludgeWormDungeon() {
		this.blockHelper = new SludgeWormMazeBlockHelper(this);
		this.microBuild = new SludgeWormMazeMicroBuilds(this);
		this.lightTowerBuild = new LightTowerBuildParts(this);
		this.decayPitBuild = new DecayPitBuildParts(this);
	}

	public boolean generate(World world, Random rand, BlockPos pos) {
		if(CASCADING_GEN_MUTEX.get()) {
			return false;
		}
		
		CASCADING_GEN_MUTEX.set(true);
		
		try {
			//If in sludge plains clearinig use biome base height as gen Y pos
			if(wod.blbackport.world.BiomeClearings.isSludgePlainsClearing(world.getBiomeGenForCoords(pos.getX(), pos.getZ()))) {
				pos = new BlockPos(pos.getX(), CLEARING_Y, pos.getZ());
			}

			//Check for other sludge worm dungeons
			if(SludgeDungeons.get(world).overlaps(SludgeDungeons.mainBounds(pos.getX(), pos.getY(), pos.getZ()))) {
				return false;
			}
			
			this.lootRng = new Random(rand.nextLong());
	
			//conditions blah, blah...
			//TimeMeasurement.start("Full_Mudgeon");
	
			//Locations must be generated first such that location guard can be used
			//TimeMeasurement.start("World_Locations");
			this.generateLocations(world, rand, pos);
			//TimeMeasurement.finish("World_Locations");
	
			//TimeMeasurement.start("Maze");
			makeMaze(world, rand, pos);
			//TimeMeasurement.finish("Maze");
	
			//TimeMeasurement.start("Tower");
			generateTower(world, rand, pos.down().add(12, 0, 12));
			//TimeMeasurement.finish("Tower");
	
			//TimeMeasurement.start("Crypt");
			generateCryptCrawlerDungeon(world, rand, pos.down(25).add(-3, 0, -3));
			//TimeMeasurement.finish("Crypt");
	
			//TimeMeasurement.start("Pit");
			generateDecayPit(world, rand, pos.down(44).add(14, 0, 14));
			//TimeMeasurement.finish("Pit");
	
			generateDecayPitEntrance(world, rand, pos.down(59).add(-3, 0, -3));
			
			protectTowerInside(world, rand, pos.down().add(12, 0, 12));

			SludgeDungeons.get(world).markDirty();
			
			//TimeMeasurement.finish("Full_Mudgeon");

			return true;
		} finally {
			CASCADING_GEN_MUTEX.set(false);
		}
	}

	/**
	 * 1.12 DecorationHelper.generateSludgePlainsClearingDungeon = generateSubBiomeStructure(16, 16, 45, MIXED_GROUND): points of
	 * a 3x3 grid over 32x32 blocks from the chunk where the clearing reaches 45 blocks in all four directions, the ground in 8
	 * blocks under the height map; in random order until one generates, at the point shifted by -16, -16.
	 */
	public static boolean generateInClearing(World world, Random rand, int cx, int cz, net.minecraft.world.biome.BiomeGenBase clearing) {
		List<int[]> candidates = new ArrayList<int[]>();
		int r = 45;
		for (int xo = 0; xo < 32; xo += 3) for (int zo = 0; zo < 32; zo += 3) {
			int x = cx + xo, z = cz + zo;
			if (world.getBiomeGenForCoords(x, z - r) != clearing || world.getBiomeGenForCoords(x + r, z) != clearing
					|| world.getBiomeGenForCoords(x, z + r) != clearing || world.getBiomeGenForCoords(x - r, z) != clearing) continue;
			int y = world.getHeightValue(x, z);
			for (int i = 0; i > -8; i--, y--) {
				if (wod.blbackport.world.gen.WorldGenSpiritTree.mixedGround(world.getBlock(x, y, z))) {
					candidates.add(new int[]{x, y + 1, z});
					break;
				}
			}
		}
		Collections.shuffle(candidates, rand);
		for (int[] c : candidates) {
			WorldGenSludgeWormDungeon gen = new WorldGenSludgeWormDungeon();
			BlockPos pos = new BlockPos(c[0] - 16, c[1], c[2] - 16);
			if (gen.generate(world, rand, pos)) {
				gen.log(world, "generated");
				return true;
			}
		}
		return false;
	}

	public void log(World world, String how) {
		cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Worm Dungeon %s at %d %d %d (dim %d), %d loot containers", how,
				this.location.x, this.location.y, this.location.z, world.provider.dimensionId, this.lootContainers);
	}

	/**
	 * Rebuilds the decay pit of an already generated dungeon (0.84, for dungeons made before part 7): the pit dome is
	 * cleared and built again with the control, chains, invisible floor and a new target (old targets in the pit go away).
	 */
	public void rebuildDecayPit(World world, SludgeDungeons.Dungeon d) {
		this.location = d;
		this.lootRng = new Random(world.rand.nextLong());
		BlockPos pos = new BlockPos(d.x, d.y, d.z).down(44).add(14, 0, 14);
		for (Object o : world.getEntitiesWithinAABB(wod.blbackport.entity.dungeon.EntityDecayPitTarget.class, net.minecraft.util.AxisAlignedBB.getBoundingBox(
				pos.getX() - 16, pos.getY() - 16, pos.getZ() - 16, pos.getX() + 16, pos.getY() + 2, pos.getZ() + 16))) {
			((net.minecraft.entity.Entity) o).setDead();
		}
		this.generateDecayPit(world, world.rand, pos);
		SludgeDungeons.get(world).markDirty();
	}

	/** Structure position of the last generate call (null before). */
	public BlockPos getPos() {
		return this.location == null ? null : new BlockPos(this.location.x, this.location.y, this.location.z);
	}

	public void generateLocations(World world, Random rand, BlockPos pos) {
		//Main location for spawning, fog, loot etc.
		SludgeDungeons storage = SludgeDungeons.get(world);

		location = new SludgeDungeons.Dungeon(pos.getX(), pos.getY(), pos.getZ());
		location.seed = rand.nextLong();
		storage.dungeons.add(location);

		//Locations below are just for segmentation and location titles

		//Maze
		location.addArea("maze",new Box(pos.getX(), pos.getY() - 1, pos.getZ(), pos.getX() + 29, pos.getY() - 8 * 5 - 3, pos.getZ() + 29));

		//Barrishee Lair
		location.addArea("barrishee_lair",new Box(pos.getX() + 20, pos.getY() - 24, pos.getZ() - 3, pos.getX() + 29, pos.getY() - 19, pos.getZ()));

		//Crypt Walkways
		location.addArea("winding_walkways",
				new Box(pos.getX() - 3, pos.getY() - 43, pos.getZ() - 3, pos.getX(), pos.getY() - 24, pos.getZ() + 29),
				new Box(pos.getX(), pos.getY() - 43, pos.getZ() - 3, pos.getX() + 29 , pos.getY() - 24, pos.getZ())
				);

		//Crypt Tunnels
		location.addArea("crypt_tunnels",
				//entrance to tunnels
				new Box(pos.getX() + 4, pos.getY() - 50, pos.getZ() + 28, pos.getX() - 3, pos.getY() - 43, pos.getZ() + 23),
				//tunnels, in order starting from entrance
				new Box(pos.getX() - 3 , pos.getY() - 45, pos.getZ() + 23, pos.getX() + 2 , pos.getY() - 50, pos.getZ() + 21),
				new Box(pos.getX() - 3 , pos.getY() - 50, pos.getZ() + 20, pos.getX() + 1 , pos.getY() - 46, pos.getZ() + 21),
				new Box(pos.getX() + 1 , pos.getY() - 47, pos.getZ() + 20, pos.getX() - 3 , pos.getY() - 51, pos.getZ() + 18),
				new Box(pos.getX() - 3 , pos.getY() - 52, pos.getZ() + 18, pos.getX() + 1 , pos.getY() - 48, pos.getZ() + 16),
				new Box(pos.getX() - 3 , pos.getY() - 49, pos.getZ() + 16, pos.getX() + 1 , pos.getY() - 53, pos.getZ() + 12),
				new Box(pos.getX() - 3 , pos.getY() - 51, pos.getZ() + 12, pos.getX() + 1 , pos.getY() - 57, pos.getZ() + 10),
				new Box(pos.getX() - 3 , pos.getY() - 52, pos.getZ() + 10, pos.getX() + 2 , pos.getY() - 57, pos.getZ() + 7 ),
				new Box(pos.getX() - 3 , pos.getY() - 53, pos.getZ() + 7 , pos.getX() + 2 , pos.getY() - 57, pos.getZ() + 4 ),
				new Box(pos.getX() - 2 , pos.getY() - 57, pos.getZ() + 4 , pos.getX() + 4 , pos.getY() - 51, pos.getZ() - 1 ),
				new Box(pos.getX() + 3 , pos.getY() - 57, pos.getZ() - 2 , pos.getX() + 23, pos.getY() - 54, pos.getZ() + 1 ),
				new Box(pos.getX() + 22, pos.getY() - 57, pos.getZ() - 1 , pos.getX() + 28, pos.getY() - 51, pos.getZ() + 4 ),
				new Box(pos.getX() + 28, pos.getY() - 57, pos.getZ() + 4 , pos.getX() + 25, pos.getY() - 54, pos.getZ() + 22),
				new Box(pos.getX() + 28, pos.getY() - 57, pos.getZ() + 22, pos.getX() + 22, pos.getY() - 51, pos.getZ() + 27),
				new Box(pos.getX() + 23, pos.getY() - 57, pos.getZ() + 28, pos.getX() + 3 , pos.getY() - 54, pos.getZ() + 25),
				new Box(pos.getX() + 4 , pos.getY() - 57, pos.getZ() + 27, pos.getX() - 2 , pos.getY() - 51, pos.getZ() + 22)
				);

		//Crypt
		location.addArea("crypt",new Box(pos.getX() - 3, pos.getY() - 57, pos.getZ() + 22, pos.getX() + 7, pos.getY() - 54, pos.getZ() + 12));

		//Pit
		location.addArea("pit",
				//entrance
				new Box(pos.getX() + 1 , pos.getY() - 43, pos.getZ() + 1 , pos.getX() + 9 , pos.getY() - 48, pos.getZ() + 4 ),
				//dome
				new Box(pos.getX() + 1 , pos.getY() - 49, pos.getZ() + 1 , pos.getX() + 28, pos.getY() - 43, pos.getZ() + 22),
				new Box(pos.getX() + 4 , pos.getY() - 49, pos.getZ() + 22, pos.getX() + 25, pos.getY() - 43, pos.getZ() + 28),
				new Box(pos.getX() + 3 , pos.getY() - 54, pos.getZ() + 19, pos.getX() + 26, pos.getY() - 49, pos.getZ() + 9 ),
				new Box(pos.getX() + 4 , pos.getY() - 49, pos.getZ() + 9 , pos.getX() + 24, pos.getY() - 54, pos.getZ() + 4 ),
				new Box(pos.getX() + 8 , pos.getY() - 49, pos.getZ() + 3 , pos.getX() + 21, pos.getY() - 52, pos.getZ() + 4 ),
				new Box(pos.getX() + 3 , pos.getY() - 49, pos.getZ() + 19, pos.getX() + 26, pos.getY() - 54, pos.getZ() + 22),
				new Box(pos.getX() + 6 , pos.getY() - 49, pos.getZ() + 22, pos.getX() + 22, pos.getY() - 54, pos.getZ() + 26),
				new Box(pos.getX() + 22, pos.getY() - 49, pos.getZ() + 22, pos.getX() + 23, pos.getY() - 51, pos.getZ() + 23),
				new Box(pos.getX() + 21, pos.getY() - 54, pos.getZ() + 8 , pos.getX() + 8 , pos.getY() - 58, pos.getZ() + 21)
				);
	}

	private void protectTowerInside(World world, Random rand, BlockPos pos) {
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();

		int height = 16;
		int radius = 9;

		for (int yy = y; y + height >= yy; yy++) {
			for (int i = radius * -1; i <= radius; ++i) {
				for (int j = radius * -1; j <= radius; ++j) {
					double dSq = i * i + j * j;

					if (Math.round(Math.sqrt(dSq)) <= radius) {
						this.guard(new BlockPos(x + i, yy, z + j), true);
					}
				}
			}
		}
	}
	
	private void generateCryptCrawlerDungeon(World world, Random rand, BlockPos pos) {
		for (int x = 0; x < 32; x ++)
			for (int z = 0; z < 3; z ++)
				for (int y = -18; y < 0; y ++)
					this.setBlockAndNotifyAdequately(world, pos.add(x, y, z), IBlockState.AIR);

		for (int x = 0; x < 3; x ++)
			for (int z = 3; z < 32; z ++)
				for (int y = -18; y < 0; y ++)
					this.setBlockAndNotifyAdequately(world, pos.add(x, y, z), IBlockState.AIR);

		//temp
		/*		for (int x = 0; x < 32; x ++)
			for (int z = 0; z < 32; z ++)
				for (int y = -33; y < -19; y ++)
				this.setBlockAndNotifyAdequately(world, pos.add(x, y, z), IBlockState.AIR);
		 */

		//S
		for (int x = 1; x < 32; x++)
			for (int z = 1; z < 3; z++) {
				this.setBlockAndNotifyAdequately(world, pos.add(x, 0, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -6, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -12, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -18, z), blockHelper.COMPACTED_MUD);

				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -1, z), blockHelper.COMPACTED_MUD);
				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -7, z), blockHelper.COMPACTED_MUD);
				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -13, z), blockHelper.COMPACTED_MUD);

				this.setBlockAndNotifyAdequately(world, pos.add(x, -5, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -11, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -17, z), blockHelper.COMPACTED_MUD);
			}
		//E
		for (int x = 1; x < 3; x++)
			for (int z = 3; z < 32; z++) {
				this.setBlockAndNotifyAdequately(world, pos.add(x, 0, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -6, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -12, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -18, z), blockHelper.COMPACTED_MUD);

				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -1, z), blockHelper.COMPACTED_MUD);
				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -7, z), blockHelper.COMPACTED_MUD);
				if (rand.nextBoolean())
					this.setBlockAndNotifyAdequately(world, pos.add(x, -13, z), blockHelper.COMPACTED_MUD);

				this.setBlockAndNotifyAdequately(world, pos.add(x, -5, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -11, z), blockHelper.COMPACTED_MUD);
				this.setBlockAndNotifyAdequately(world, pos.add(x, -17, z), blockHelper.COMPACTED_MUD);
			}

		microBuild.buildCryptCrawlerWalkways(world, pos, EnumFacing.SOUTH, rand);

		// Plants S
		addHangingPlants(world, pos.add(1, 0, 1), rand, 32, 0, 3);
		addHangingPlants(world, pos.add(1, 0, 1), rand, 32, -6, 3);
		addHangingPlants(world, pos.add(1, 0, 1), rand, 32, -12, 3);

		addGroundPlants(world, pos.add(1, 0, 1), rand, 32, -5, 3, true, false, true, true);
		addGroundPlants(world, pos.add(1, 0, 1), rand, 32, -11, 3, true, false, true, true);
		addGroundPlants(world, pos.add(1, 0, 1), rand, 32, -17, 3, true, false, true, true);

		addEdgePlant(world, pos.add(1, 0, 1), rand, 32, -5, 3);
		addEdgePlant(world, pos.add(1, 0, 1), rand, 32, -11, 3);
		addEdgePlant(world, pos.add(1, 0, 1), rand, 32, -17, 3);

		addWallPlants(world, pos.add(0, -3, 0), rand, 32, 2, 1, EnumFacing.SOUTH);
		addWallPlants(world, pos.add(0, -9, 0), rand, 32, 2, 1, EnumFacing.SOUTH);
		addWallPlants(world, pos.add(0, -15, 0), rand, 32, 2, 1, EnumFacing.SOUTH);

		addWallPlants(world, pos.add(0, -3, 3), rand, 32, 2, 1, EnumFacing.NORTH);
		addWallPlants(world, pos.add(0, -9, 3), rand, 32, 2, 1, EnumFacing.NORTH);
		addWallPlants(world, pos.add(0, -15, 3), rand, 32 ,2, 1, EnumFacing.NORTH);

		//Plants E
		addHangingPlants(world, pos.add(1, 0, 3), rand, 3, 0, 32);
		addHangingPlants(world, pos.add(1, 0, 3), rand, 3, -6, 32);
		addHangingPlants(world, pos.add(1, 0, 3), rand, 32, -12, 3);

		addGroundPlants(world, pos.add(1, 0, 3), rand, 3, -5, 32, true, false, true, true);
		addGroundPlants(world, pos.add(1, 0, 3), rand, 3, -11, 32, true, false, true, true);
		addGroundPlants(world, pos.add(1, 0, 3), rand, 3, -17, 32, true, false, true, true);

		addEdgePlant(world, pos.add(1, 0, 3), rand, 3, -5, 32);
		addEdgePlant(world, pos.add(1, 0, 3), rand, 3, -11, 32);
		addEdgePlant(world, pos.add(1, 0, 3), rand, 3, -17, 32);

		addWallPlants(world, pos.add(0, -3, 0), rand, 1, 2, 32, EnumFacing.EAST);
		addWallPlants(world, pos.add(0, -9, 0), rand, 1, 2, 32, EnumFacing.EAST);
		addWallPlants(world, pos.add(0, -15, 0), rand, 1, 2, 32, EnumFacing.EAST);

		addWallPlants(world, pos.add(3, -3, 3), rand, 1, 2, 32 ,EnumFacing.WEST);
		addWallPlants(world, pos.add(3, -9, 3), rand, 1, 2, 32, EnumFacing.WEST);
		addWallPlants(world, pos.add(3, -15, 3), rand, 1, 2, 32, EnumFacing.WEST);

		addSphericalChamber(world, rand, pos.add(4, -29, 27)); // entrance
		addSphericalChamber(world, rand, pos.add(4, -29, 4));

		addSphericalChamber(world, rand, pos.add(27, -29, 4));
		addSphericalChamber(world, rand, pos.add(27, -29, 27));

		microBuild.buildCryptCrawlerBottomTunnels(world, pos.add(0, -33, 0), EnumFacing.SOUTH, rand);// zeros
		microBuild.buildCryptCrawlerBottomTunnels(world, pos.add(0, -33, 31), EnumFacing.EAST, rand);
		microBuild.buildCryptCrawlerBottomTunnels(world, pos.add(31, -33, 0), EnumFacing.WEST, rand);
		microBuild.buildCryptCrawlerBottomTunnels(world, pos.add(31, -33, 31), EnumFacing.NORTH, rand);

		microBuild.buildCryptCrawlerTunnelsConnect(world, pos.add(0, -33, 0), EnumFacing.SOUTH, rand);

		for (int y = -33; y < -23; y++) {
			addGroundPlants(world, pos.add(1, y, 1), rand, 32, 0, 32, false, false, true, true);
			addEdgePlant(world, pos.add(1, y, 1), rand, 32, 0, 32);
		}

		for (int y = -26; y < -18; y++)
			addHangingPlants(world, pos.add(1, y, 1), rand, 32, 0, 32);
	}

	public void addGroundPlants(World world, BlockPos pos, Random rand, int x, int y, int z, boolean addMudNoise, boolean addMoss, boolean addWeeds, boolean addMushrooms) {
		for (int horizontalX = 0; horizontalX < x; horizontalX++)
			for (int horizontalZ = 0; horizontalZ < z; horizontalZ++) {
				if (addMudNoise)
					if (plantingChance(rand) && isPlantableAbove(world, pos.add(horizontalX, y, horizontalZ)))
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y, horizontalZ), blockHelper.COMPACTED_MUD_SLAB);
				if (isPlantableAbove(world, pos.add(horizontalX, y, horizontalZ)))
					if (addWeeds && plantingChance(rand))
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y + 1, horizontalZ), getRandomFloorPlant(rand));
					else if (addMushrooms && plantingChance(rand))
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y + 1, horizontalZ), getRandomMushroom(rand));
					else if (addMoss && rand.nextBoolean())
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y + 1, horizontalZ), blockHelper.MOSS.facing(EnumFacing.UP));
			}
	}

	public void addHangingPlants(World world, BlockPos pos, Random rand, int x, int y, int z) {
		for (int horizontalX = 0; horizontalX < x; horizontalX++)
			for (int horizontalZ = 0; horizontalZ < z; horizontalZ++) {
				if (plantingChance(rand) && isPlantableBelow(world, pos.add(horizontalX, y, horizontalZ))) {
					IBlockState plant = getRandomHangingPlant(rand);
					this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y - 1, horizontalZ), plant);
					if (plantingChance(rand) && W.isAir(world, pos.add(horizontalX, y - 2, horizontalZ))) {
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y - 2, horizontalZ), plant);
						if (plantingChance(rand) && W.isAir(world, pos.add(horizontalX, y - 3, horizontalZ)))
							this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y - 3, horizontalZ), plant);
					}
				}
			}
	}

	public void addWallPlants(World world, BlockPos pos, Random rand, int x, int y, int z, EnumFacing facing) {
		for (int horizontalX = 0; horizontalX < x; horizontalX++)
			for (int horizontalZ = 0; horizontalZ < z; horizontalZ++)
				for (int vertical = 0; vertical < y; vertical++)
					if (plantingChance(rand) && isPlantableWall(world, pos.add(horizontalX, vertical, horizontalZ), facing))
						this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, vertical, horizontalZ).offset(facing), blockHelper.MOSS.facing(facing));
	}

	public void addEdgePlant(World world, BlockPos pos, Random rand, int x, int y, int z) {
		for (int horizontalX = 0; horizontalX < x; horizontalX++)
			for (int horizontalZ = 0; horizontalZ < z; horizontalZ++) {
				for (EnumFacing facing : EnumFacing.HORIZONTALS) {
					if (W.isSideSolid(world, pos.add(horizontalX, y + 1, horizontalZ).offset(facing), facing.getOpposite())) {
						if (plantingChance(rand) && isPlantableAbove(world, pos.add(horizontalX, y, horizontalZ)))
							this.setBlockAndNotifyAdequately(world, pos.add(horizontalX, y + 1, horizontalZ), blockHelper.getRandomEdgePlant(rand, facing.getOpposite()));
					}
				}
			}
	}

	public void addSphericalChamber(World world, Random rand, BlockPos pos) {
		for (int xx = - 4; xx <= 4; xx++) {
			for (int zz = - 4; zz <= 4; zz++) {
				for (int yy = -4; yy <= 4; yy++) {
					double dSqSphere = Math.pow(xx, 2.0D) + Math.pow(zz, 2.0D) + Math.pow(yy, 2.0D);
					if (Math.round(Math.sqrt(dSqSphere)) <= 4)
						if (dSqSphere >= Math.pow(3, 2.0D))
							this.setBlockAndNotifyAdequately(world, pos.add(xx, yy, zz), blockHelper.COMPACTED_MUD);
						else
							this.setBlockAndNotifyAdequately(world, pos.add(xx, yy, zz), IBlockState.AIR);
				}
			}
		}

		this.setBlockAndNotifyAdequately(world, pos.add(0, -4, 0), blockHelper.COMPACTED_MUD); // something other here maybe?
		this.setBlockAndNotifyAdequately(world, pos.add(0, -3, 0), blockHelper.AIR);
		this.setBlockAndNotifyAdequately(world, pos.add(0, 2, 0), blockHelper.HANGER);
		this.setBlockAndNotifyAdequately(world, pos.add(0, 1, 0), blockHelper.HANGER);
		this.setBlockAndNotifyAdequately(world, pos, blockHelper.getRandomBeam(EnumFacing.NORTH, rand, 0, 2, false));
		this.setBlockAndNotifyAdequately(world, pos.add(-1, -3, -1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(0, -3, -1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(1, -3, -1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(-1, -3, 1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(0, -3, 1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(1, -3, 1), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)

		this.setBlockAndNotifyAdequately(world, pos.add(-1, -3, 0), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)
		this.setBlockAndNotifyAdequately(world, pos.add(1, -3, 0), blockHelper.AIR); // 1.12: mud brick roof sloping into the Crypt Crawler pit; here a real 3x3 pit, the slopes are drawn by RenderCCGroundSpawner (0.83)

		addHangingBlockEntity(world, pos);
		addCCGroundSpawnerEntity(world, pos.add(0, -3, 0));
	}

	public boolean plantingChance(Random rand) {
		return rand.nextBoolean() && rand.nextBoolean();
	}

	public boolean isPlantableAbove(World world, BlockPos pos) {
		IBlockState state = W.get(world, pos);
		return W.canSustainPlant(state) && W.isAir(world, pos.up());
	}

	public boolean isPlantableBelow(World world, BlockPos pos) {
		IBlockState state = W.get(world, pos);
		return W.canSustainPlant(state) && W.isAir(world, pos.down());
	}

	public boolean isPlantableWall(World world, BlockPos pos, EnumFacing facing) {
		IBlockState state = W.get(world, pos);
		return W.isFullBlock(state) && W.isAir(world, pos.offset(facing));
	}

	public void generateTower(World world, Random rand, BlockPos pos) {
		int x = pos.getX();
		int y = pos.getY();
		int z = pos.getZ();

		int height = 16;
		int radius = 9;
		int radiusMud = 15;
		int level1 = 0;
		int level2 = 8;
		int level3 = 16;

		for (int yy = y + 1; y + 1 + height >= yy; yy++) {
			for (int i = radiusMud * -1; i <= radiusMud; ++i) {
				for (int j = radiusMud * -1; j <= radiusMud; ++j) {
					this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), IBlockState.AIR);
				}
			}
		}

		for (int i = radiusMud * -1; i <= radiusMud; ++i) {
			for (int j = radiusMud * -1; j <= radiusMud; ++j) {
				double dSq = i * i + j * j;
				if (Math.round(Math.sqrt(dSq)) == radiusMud -1)
					this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, y, z + j), blockHelper.getMudBricksForLevel(rand, 0, 1));
				if (Math.round(Math.sqrt(dSq)) == radiusMud)
					this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, y, z + j), rand.nextInt(3) == 0 ? blockHelper.getMudSlabsForLevel(rand, 0, EnumBlockHalfBL.BOTTOM) : blockHelper.getMudBricksForLevel(rand, 0, 1));
			}
		}

		for (int yy = y; y + height >= yy; yy++) {
			for (int i = radius * -1; i <= radius; ++i) {
				for (int j = radius * -1; j <= radius; ++j) {
					double dSq = i * i + j * j;

					if (Math.round(Math.sqrt(dSq)) == radius && yy - y < level2)
						this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.PITSTONE_BRICKS);

					if (Math.round(Math.sqrt(dSq)) == radius && yy - y > level2 && yy - y < level3) {
						if(yy == y + level2 + 1)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.getMudBricksForLevel(rand, 0, 2));
						else if(yy == y + level2 + 6)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.getMudBricksForLevel(rand, 0, 3));
						else
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.getMudBricksForLevel(rand, 0, 1));
					}

					if (yy == y + level1)
						if (Math.round(Math.sqrt(dSq)) <= radius - 8)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.PITSTONE_TILES);

					if (yy == y + level2) {
						if (Math.round(Math.sqrt(dSq)) == radius - 8)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.PITSTONE_TILES);
						if (Math.round(Math.sqrt(dSq)) == radius)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.getRandomBeam(EnumFacing.SOUTH, rand, 0, 0, false));
					}

					if (yy == y + level3)
						if (Math.round(Math.sqrt(dSq)) == radius)
							this.setBlockAndNotifyAdequately(world, new BlockPos(x + i, yy, z + j), blockHelper.getRandomBeam(EnumFacing.SOUTH, rand, 0, 0, false));
				}
			}
		}

		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.SOUTH, rand, level1, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.EAST, rand, level1, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.NORTH, rand, level1, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.WEST, rand, level1, 0);

		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.SOUTH, rand, level2, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.EAST, rand, level2, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.NORTH, rand, level2, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.WEST, rand, level2, 0);

		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.SOUTH, rand, level3, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.EAST, rand, level3, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.NORTH, rand, level3, 0);
		lightTowerBuild.addTowerFloor(world, pos, EnumFacing.WEST, rand, level3, 0);

		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.SOUTH, rand, level1, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.SOUTH, rand, level2, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.EAST, rand, level1, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.EAST, rand, level2, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.NORTH, rand, level1, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.NORTH, rand, level2, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.WEST, rand, level1, 0);
		lightTowerBuild.addTowerDoorways(world, pos, EnumFacing.WEST, rand, level2, 0);

		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.SOUTH, rand, level1, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.EAST, rand, level2, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.NORTH, rand, level3, 0, true);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.EAST, rand, level1, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.NORTH, rand, level2, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.WEST, rand, level3, 0, true);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.NORTH, rand, level1, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.WEST, rand, level2, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.SOUTH, rand, level3, 0, true);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.WEST, rand, level1, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.SOUTH, rand, level2, 0, false);
		lightTowerBuild.buildsSpiralStairPart(world, pos, EnumFacing.EAST, rand, level3, 0, true);

		lightTowerBuild.addLightBeams(world, pos, EnumFacing.SOUTH, rand, level1, 0);
		lightTowerBuild.addLightBeams(world, pos, EnumFacing.SOUTH, rand, level2, 0);
		lightTowerBuild.addLightBeams(world, pos, EnumFacing.SOUTH, rand, level3, 0);

		lightTowerBuild.buildsMazeGate(world, pos.add(12, 0, 10), EnumFacing.WEST, rand, level1, 0);
	}

	public void generateDecayPit(World world, Random rand, BlockPos pos) {
		for (int xx = - 14; xx <= 14; xx++) {
			for (int zz = - 14; zz <= 14; zz++) {
				for (int yy = 0; yy > -16; yy--) {
					double dSqDome = Math.pow(xx, 2.0D) + Math.pow(zz, 2.0D) + Math.pow(yy, 2.0D);
					
					if (Math.round(Math.sqrt(dSqDome)) < 15) {
						BlockPos offsetPos = pos.add(xx, yy, zz);
						
						this.setBlockAndNotifyAdequately(world, offsetPos, IBlockState.AIR);
					
						//Prevent block placing in boss room
						this.guard(offsetPos, true);
					}
				}
			}
		}

		decayPitBuild.buildMainAreaPart(world, pos.down(14), EnumFacing.SOUTH, rand, 0, 0);
		decayPitBuild.buildMainAreaPart(world, pos.down(14), EnumFacing.EAST, rand, 0, 0);
		decayPitBuild.buildMainAreaPart(world, pos.down(14), EnumFacing.NORTH, rand, 0, 0);
		decayPitBuild.buildMainAreaPart(world, pos.down(14), EnumFacing.WEST, rand, 0, 0);
		decayPitBuild.addSpikes(world, pos.down(14), EnumFacing.SOUTH, rand, 0, 0);
		decayPitBuild.addSpikes(world, pos.down(14), EnumFacing.EAST, rand, 0, 0);
		decayPitBuild.addSpikes(world, pos.down(14), EnumFacing.NORTH, rand, 0, 0);
		decayPitBuild.addSpikes(world, pos.down(14), EnumFacing.WEST, rand, 0, 0);
		this.setBlockAndNotifyAdequately(world, pos.down(14), blockHelper.DECAY_PIT_CONTROL);
		this.setBlockAndNotifyAdequately(world, pos.up(1), blockHelper.DECAY_PIT_HANGING_CHAIN);

		for (int y = 0; y < 7; y++) {
			addGroundPlants(world, pos.down(11).add(-11, y, -11), rand, 22, 0, 22, false, false, true, false);
			addEdgePlant(world, pos.down(11).add(-11, y, -11), rand, 22, 0, 22);
		}
		addHangingPlants(world, pos.add(-11, 1, -11), rand, 22, 0, 22);

		// S = 0, W = 1, N = 2, E = 3

		this.setBlockAndNotifyAdequately(world, pos.add(0, -4, -12), blockHelper.DECAY_PIT_GROUND_CHAIN.facing(EnumFacing.SOUTH));
		this.setBlockAndNotifyAdequately(world, pos.add(12, -4, 0), blockHelper.DECAY_PIT_GROUND_CHAIN.facing(EnumFacing.WEST));
		this.setBlockAndNotifyAdequately(world, pos.add(0, -4, 12), blockHelper.DECAY_PIT_GROUND_CHAIN.facing(EnumFacing.NORTH));
		this.setBlockAndNotifyAdequately(world, pos.add(-12, -4, 0), blockHelper.DECAY_PIT_GROUND_CHAIN.facing(EnumFacing.EAST));

		wod.blbackport.entity.dungeon.EntityDecayPitTarget target = new wod.blbackport.entity.dungeon.EntityDecayPitTarget(world);
		target.setLocationAndAngles(pos.getX() + 0.5D, pos.getY() - 6, pos.getZ() + 0.5D, 0.0F, 0.0F); // setLocationAndAngles
		world.spawnEntityInWorld(target);
		cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Decay pit target at %d %d %d", pos.getX(), pos.getY() - 6, pos.getZ());
	}

	public void generateDecayPitEntrance(World world, Random rand, BlockPos pos) {
		lightTowerBuild.buildPitEntrance(world, pos, EnumFacing.EAST, rand, 0, 0);
	}

	public void makeMaze(World world, Random rand, BlockPos pos) {
		for (int level = 0; level <= 7; level++) {
			int yy = -6 -(level * 6);
			if (level == 7)
				buildRoof(world, pos.add(0, yy - 3, 0).up(8), rand, 7, 7, level);

			if (level < 7 && level >= 0)
				generateMaze(world, rand, pos.add(0, yy, 0), level);

			if (level <= 7) {
				// create STAIRS
				if (level == 1 || level == 3 || level == 5|| level == 7) {
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 5, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					if (level != 7) {
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 0, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 1, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 2, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 3, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 4, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
					}
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 1, 1), getMudBricksForLevel(rand, level, 1));
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 2, 1), getMudBricksForLevel(rand, level, 2));
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 3, 1), getMudBricksForLevel(rand, level, 3));
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 4, 1), getStairsForLevel(rand, level, EnumFacing.NORTH, EnumHalf.BOTTOM));
					if (W.isAir(world, pos.add(1, yy + 1, 2)))
						this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 1, 2), getMudBricksForLevel(rand, level, 1));
					placeRuneCombination(world, pos.add(0, yy + 2, 0), level, rand);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 3, 2), getStairsForLevel(rand, level, EnumFacing.NORTH, EnumHalf.BOTTOM));
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 2, 3), getStairsForLevel(rand, level, EnumFacing.WEST, EnumHalf.BOTTOM));
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 1, 3), getMudBricksForLevel(rand, level, 1));
					this.setBlockAndNotifyAdequately(world, pos.add(2, yy + 1, 3), getStairsForLevel(rand, level, EnumFacing.WEST, EnumHalf.BOTTOM));
				} else {
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 5, 28), blockHelper.MUD_BRICKS_CLIMBABLE_NORTH);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 0, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 1, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 2, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 3, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					this.setBlockAndNotifyAdequately(world, pos.add(1, yy + 4, 0), blockHelper.MUD_BRICKS_CLIMBABLE_SOUTH);
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 1, 27), getMudBricksForLevel(rand, level, 1));
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 2, 27), getMudBricksForLevel(rand, level, 2));
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 3, 27), getMudBricksForLevel(rand, level, 3));
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 4, 27), getStairsForLevel(rand, level, EnumFacing.SOUTH, EnumHalf.BOTTOM));
					if (W.isAir(world, pos.add(27, yy + 1, 26)))
						this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 1, 26), getMudBricksForLevel(rand, level, 1));
					placeRuneCombination(world, pos.add(0, yy + 2, 0), level, rand);
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 3, 26), getStairsForLevel(rand, level, EnumFacing.SOUTH, EnumHalf.BOTTOM));
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 2, 25), getStairsForLevel(rand, level, EnumFacing.EAST, EnumHalf.BOTTOM));
					this.setBlockAndNotifyAdequately(world, pos.add(27, yy + 1, 25), getMudBricksForLevel(rand, level, 1));
					this.setBlockAndNotifyAdequately(world, pos.add(26, yy + 1, 25), getStairsForLevel(rand, level, EnumFacing.EAST, EnumHalf.BOTTOM));
				}
				if (level != 7)
					addCeilingSlabs(world, pos.add(0, yy + 4, 0), 7, 7, rand, level);
				stairsAir(world, rand, pos.add(0, yy, 0), level);
				addHangingPlants(world, pos.add(1, yy + 5, 1), rand, 28, 0, 28);
				addEdgePlant(world, pos.add(1, yy, 1), rand, 28, 0, 28);
			}
			//	System.out.println("Y height is: " + (pos.getY() + yy) + " level: " + level);
		}
	}

	// Maze generation layers
	public void generateMaze(World world, Random rand, BlockPos pos, int level) {
		int sizeY = 6;
		int mazeWidth = 7;
		int mazeHeight = 7;

		int[][] maze = null;
		PerfectMazeGenerator generator = new PerfectMazeGenerator(mazeWidth, mazeHeight, rand);
		maze = generator.generateMaze();
		for (int layer = 0; layer < sizeY; layer++)
			switch (layer) {
			case 0:
				break;
			case 1:
				buildLevel(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				createAir(world, pos.add(0, layer, 0), rand, mazeWidth, mazeHeight, level);
				addFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				break;
			case 2:
				buildLevel(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				addFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				break;
			case 3:
				buildLevel(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				addFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				break;
			case 4:
				buildLevel(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				addFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				break;
			case 5:
				buildRoof(world, pos.up(layer), rand, mazeWidth, mazeHeight, level);
				addMazeCellFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				buildFloor(world, pos, rand, mazeWidth, mazeHeight, true, false, level);
				addFeature(world, pos.up(layer), rand, mazeWidth, mazeHeight, maze, level, layer);
				break;
			}
		//	System.out.println("Generated Maze At: X: " + pos.getX() + " Y: " + pos.getY() + " Z: " + pos.getZ());
	}

	// Levels
	private void buildLevel(World world, BlockPos pos, Random rand, int w, int h, int[][] maze, int level, int layer) {
		for (int i = 0; i < h; i++) {
			// draw the north edge
			for (int j = 0; j < w; j++) {
				if ((maze[j][i] & 1) == 0) {
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4), (layer == 1 || layer == 2 || layer == 3) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4 + 1, 0, i * 4), getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4 + 2, 0, i * 4), getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4 + 3, 0, i * 4), getMudBricksForLevel(rand, level, layer));
					if (layer == 3)
						addBeamSupports(world, pos.add(j * 4, 0, i * 4), rand, pos);
					if (layer == 4)
						addBeams(world, pos.add(j * 4, 0, i * 4), rand, level, pos);
				} else
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4), getMudBricksForLevel(rand, level, layer));
			}
			for (int j = 0; j < w; j++) {
				// draw the west edge

				if ((maze[j][i] & 8) == 0) {
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4), (layer == 1 || layer == 2 || layer == 3) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4 + 1), getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4 + 2), getMudBricksForLevel(rand, level, layer));
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4 + 3), getMudBricksForLevel(rand, level, layer));
					if (layer == 3)
						addBeamSupports(world, pos.add(j * 4, 0, i * 4), rand, pos);
					if (layer == 4)
						addBeams(world, pos.add(j * 4, 0, i * 4), rand, level, pos);
				}

				if ((maze[j][i] & 4) == 0) {
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4), (layer == 1 || layer == 2 || layer == 3) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
					if (layer == 3)
						addBeamSupports(world, pos.add(j * 4, 0, i * 4), rand, pos);
					if (layer == 4)
						addBeams(world, pos.add(j * 4, 0, i * 4), rand, level, pos);
				}

				if ((maze[j][i] & 2) == 0) {
					this.setBlockAndNotifyAdequately(world, pos.add(j * 4, 0, i * 4), (layer == 1 || layer == 2 || layer == 3) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
					if (layer == 3)
						addBeamSupports(world, pos.add(j * 4, 0, i * 4), rand, pos);
					if (layer == 4)
						addBeams(world, pos.add(j * 4, 0, i * 4), rand, level, pos);
				}

				this.setBlockAndNotifyAdequately(world, pos.add(w * 4, 0, i * 4), (layer == 1 || layer == 2 || layer == 3) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
				this.setBlockAndNotifyAdequately(world, pos.add(w * 4, 0, i * 4 + 1), getMudBricksForLevel(rand, level, layer));
				this.setBlockAndNotifyAdequately(world, pos.add(w * 4, 0, i * 4 + 2), getMudBricksForLevel(rand, level, layer));
				this.setBlockAndNotifyAdequately(world, pos.add(w * 4, 0, i * 4 + 3), getMudBricksForLevel(rand, level, layer));
				if (layer == 3)
					addBeamSupports(world, pos.add(w * 4, 0, i * 4), rand, pos);
				if (layer == 4)
					addBeams(world, pos.add(w * 4, 0, i * 4), rand, level, pos);
			}
		}
		// draw the bottom line
		for (int j = 0; j <= w * 4; j++) {
			this.setBlockAndNotifyAdequately(world, pos.add(j, 0, h * 4), (j % 4 == 0 && (layer == 1 || layer == 2 || layer == 3)) ? getPillarsForLevel(rand, level, layer) : getMudBricksForLevel(rand, level, layer));
			if (layer == 3 && j % 4 == 0)
				addBeamSupports(world, pos.add(j, 0, h * 4), rand, pos);
			if (layer == 4 && j % 4 == 0)
				addBeams(world, pos.add(j, 0, h * 4), rand, level, pos);
		}
	}

	private void addBeamSupports(World world, BlockPos pos, Random rand, BlockPos posOrigin) {
		EnumFacing[] sides = EnumFacing.HORIZONTALS;
		for (EnumFacing facing : sides) {
			if (!isSolidStructureBlock(W.get(world, pos.offset(facing))) && W.isAir(world, pos.offset(facing)))
				if (isWithinMazeAreaForGen(posOrigin, pos.offset(facing)))
					this.setBlockAndNotifyAdequately(world, pos.offset(facing), getRandomSupportBeam(facing, true, rand));
		}
	}

	private void addBeams(World world, BlockPos pos, Random rand, int level, BlockPos posOrigin) {
		EnumFacing[] sides = EnumFacing.HORIZONTALS;
		for (EnumFacing facing : sides) {
			for (int count = 1; count <= 2; count++)
				if (!isSolidStructureBlock(W.get(world, pos.offset(facing, count))) && W.isAir(world, pos.offset(facing, count)))
					if (isWithinMazeAreaForGen(posOrigin, pos.offset(facing, count)))
						this.setBlockAndNotifyAdequately(world, pos.offset(facing, count), getRandomBeam(facing.rotateY(), rand, level, count, false));
			if (isWithinMazeAreaForGen(posOrigin, pos.offset(facing, 3))) {
				if (level >= 5 && rand.nextInt(level == 5 ? 30 : 25) == 0)
					addFallingBlockEntity(world, pos.offset(facing, 1));
				if (level >= 5 && rand.nextInt(level == 5 ? 30 : 25) == 0)
					addFallingBlockEntity(world, pos.offset(facing, 2));
				if (level >= 5 && rand.nextInt(level == 5 ? 30 : 25) == 0)
					addFallingBlockEntity(world, pos.offset(facing, 3));
			}
		}
	}

	private void addFallingBlockEntity(World world, BlockPos pos) {
		wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock falling_block = new wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock(world);
		falling_block.setPosition(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F);
		world.spawnEntityInWorld(falling_block);
	}

	private void addHangingBlockEntity(World world, BlockPos pos) {
		wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock falling_block = new wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock(world);
		falling_block.setPosition(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F);
		falling_block.setHanging(true);
		world.spawnEntityInWorld(falling_block);
	}

	private void addCCGroundSpawnerEntity(World world, BlockPos pos) {
		wod.blbackport.entity.dungeon.EntityCCGroundSpawner ground_spawner = new wod.blbackport.entity.dungeon.EntityCCGroundSpawner(world);
		ground_spawner.setPosition(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F);
		world.spawnEntityInWorld(ground_spawner);
	}

	// Ceiling Slabs
	private void addCeilingSlabs(World world, BlockPos pos, int w, int h, Random rand, int level) {
		for (int i = 0; i <= h * 4; i++)
			for (int j = 0; j <= w * 4; j++)
				if(j%4 != 0 && i%4 != 0) {
					if(W.isAir(world, pos.add(j, 0, i)) && !isSolidStructureBlock(W.get(world, pos.add(j, 0, i)))) {
						if(level == 0)
							this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), getMudSlabsForLevel(rand, level, EnumBlockHalfBL.TOP));
						if(level != 0 && rand.nextInt(level) == 0)
							this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), getMudSlabsForLevel(rand, level, EnumBlockHalfBL.TOP));
					}
				}
	}

	private void addMazeCellFeature(World world, BlockPos pos, Random rand, int w, int h, int[][] maze, int level, int layer) {
		// byte directions 1 = SOUTH, 2 = NORTH, 4 = WEST, 8 = EAST

		for (int i = 0; i < h; i++) {
			for (int j = 0; j < w; j++) {
				if ((maze[j][i] & 2) == 0 && (maze[j][i] & 4) == 0 && (maze[j][i] & 8) == 0) {
					// SOUTH
					if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4), level == 5 ? true : false))
						if (!isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, -4, 3 + i * 4))))
							microBuild.selectFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.NORTH, rand, level, layer);
				}
				if ((maze[j][i] & 1) == 0 && (maze[j][i] & 4) == 0 && (maze[j][i] & 8) == 0) {
					// NORTH
					if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4), level == 5 ? true : false))
						if (!isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, -4, 1 + i * 4))))
							microBuild.selectFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.SOUTH, rand, level, layer);
				}
				if ((maze[j][i] & 1) == 0 && (maze[j][i] & 2) == 0 && (maze[j][i] & 4) == 0) {
					// EAST
					if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4), level == 5 ? true : false))
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, -4, 2 + i * 4))))
							microBuild.selectFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.WEST, rand, level, layer);
				}
				if ((maze[j][i] & 1) == 0 && (maze[j][i] & 2) == 0 && (maze[j][i] & 8) == 0) {
					// WEST
					if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4), level == 5 ? true : false))
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, -4, 2 + i * 4))))
							microBuild.selectFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.EAST, rand, level, layer);
				}

				if (level == 2) {
					if ((maze[j][i] & 1) == 0 && (maze[j][i] & 2) == 0 && (maze[j][i] & 4) != 0 && (maze[j][i] & 8) != 0)
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)))
							microBuild.spikeFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.WEST, rand, level, layer);

					if ((maze[j][i] & 1) != 0 && (maze[j][i] & 2) != 0 && (maze[j][i] & 4) == 0 && (maze[j][i] & 8) == 0)
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)))
							microBuild.spikeFeature(world, pos.add(2 + j * 4, -4, 2 + i * 4), EnumFacing.NORTH, rand, level, layer);
				}

				if (level == 6) {
					if ((maze[j][i] & 1) == 0 && (maze[j][i] & 2) == 0 && (maze[j][i] & 4) != 0 && (maze[j][i] & 8) != 0)
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)))
							spawnMovingWall(world, pos.add(2 + j * 4, -3, 2 + i * 4));

					if ((maze[j][i] & 1) != 0 && (maze[j][i] & 2) != 0 && (maze[j][i] & 4) == 0 && (maze[j][i] & 8) == 0)
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -4, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -4, 2 + i * 4)))
							spawnMovingWall(world, pos.add(2 + j * 4, -3, 2 + i * 4));
				}
			}
		}
	}

	private void spawnMovingWall(World world, BlockPos pos) {
		wod.blbackport.entity.dungeon.EntityMovingWall wall = new wod.blbackport.entity.dungeon.EntityMovingWall(world, true);
		wall.setPosition(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F);
		world.spawnEntityInWorld(wall);
	}

	private boolean isBlackListedForGen(BlockPos pos, BlockPos posIn) {
		if(posIn.getX() == pos.getX() && posIn.getZ() == pos.getZ())
			return true;
		return false;
	}

	private boolean isBlackListedForGenSpecial(BlockPos pos, BlockPos posIn, boolean crapCheck) {
		if(posIn.getX() == pos.getX() && posIn.getZ() == pos.getZ() && crapCheck)
			return true;
		return false;
	}

	private boolean isBlackListedAreaForGen(BlockPos pos, BlockPos posIn, int radius) {
		for (int x = -radius; x <= radius; x++)
			for (int z = -radius; z <= radius; z++)
				if(posIn.getX() == pos.add(x, 0, z).getX() && posIn.getZ() == pos.add(x, 0, z).getZ())
					return true;
		return false;
	}

	private boolean isBlackListedAreaForGenSpecial(BlockPos pos, BlockPos posIn, int radius, boolean crapCheck) {
		for (int x = -radius; x <= radius; x++)
			for (int z = -radius; z <= radius; z++)
				if(posIn.getX() == pos.add(x, 0, z).getX() && posIn.getZ() == pos.add(x, 0, z).getZ() && crapCheck)
					return true;
		return false;
	}

	private boolean isWithinMazeAreaForGen(BlockPos posOrigin, BlockPos posIn) {
		for (int x = 0; x <= 28; x++)
			for (int z = 0; z <= 28; z++)
				if(posIn.getX() == posOrigin.add(x, 0, z).getX() && posIn.getZ() == posOrigin.add(x, 0, z).getZ())
					return true;
		return false;
	}

	// Roots, Alcoves, Torches and upside down Stairs for the ceiling
	private void addFeature(World world, BlockPos pos, Random rand, int w, int h, int[][] maze, int level, int layer) {
		for (int i = 0; i < h; i++) {
			for (int j = 0; j < w; j++) {
				if ((maze[j][i] & 1) == 0) {
					if (layer == 2) {
						if (!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4), level == 5 ? true : false))
							if (rand.nextInt(25) == 0 && !isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, 0, 1 + i * 4))) && W.get(world, pos.add(2 + j * 4, 0, i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
								this.setBlockAndNotifyAdequately(world, pos.add(2 + j * 4, 0, 1 + i * 4), blockHelper.DUNGEON_WALL_CANDLE_SOUTH);
							else {
								if (rand.nextInt(5) == 0 && level != 2)
									if(W.get(world, pos.add(2 + j * 4, 0, i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(2 + j * 4, 0, i * 4), blockHelper.MUD_BRICKS_ALCOVE_SOUTH, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(1 + j * 4, 0, i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(1 + j * 4, 0, i * 4), blockHelper.MUD_BRICKS_ALCOVE_SOUTH, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(3 + j * 4, 0, i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(3 + j * 4, 0, i * 4), blockHelper.MUD_BRICKS_ALCOVE_SOUTH, rand, level);
							}
					}

					if (layer == 4) {
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j *  4, 0, 1 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 1 + i * 4), getStairsForLevel(rand, level, EnumFacing.NORTH, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, 0, 1 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(2 + j * 4, 0, 1 + i * 4), getStairsForLevel(rand, level, EnumFacing.NORTH, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 1 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 1 + i * 4), getStairsForLevel(rand, level, EnumFacing.NORTH, EnumHalf.TOP));
					}

					if (layer == 5) {
						if (rand.nextInt(3) == 0)
							if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -6, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -6, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -6, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -6, 2 + i * 4), level == 5 ? true : false)) {
								if(W.isAir(world, pos.add(1 + j * 4, -4, 1 + rand.nextInt(2) + i * 4)))
									setRandomRoot(world, pos.add(1 + j * 4, -4, 1 + rand.nextInt(2) + i * 4), rand);
							}
					}
				}

				if ((maze[j][i] & 8) == 0) {
					if (layer == 2) {
						if (!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4), level == 5 ? true : false))
							if (rand.nextInt(25) == 0 && !isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, 0, 2 + i * 4))) && W.get(world, pos.add(j * 4, 0, 2 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
								this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 2 + i * 4), blockHelper.DUNGEON_WALL_CANDLE_EAST);
							else {
								if (rand.nextInt(5) == 0 && level != 2)
									if(W.get(world, pos.add(j * 4, 0, 2 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(j * 4, 0, 2 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_EAST, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(j * 4, 0, 1 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(j * 4, 0, 1 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_EAST, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(j * 4, 0, 3 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(j * 4, 0, 3 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_EAST, rand, level);
							}
					}

					if (layer == 4) {
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, 0, 1 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 1 + i * 4), getStairsForLevel(rand, level, EnumFacing.WEST, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, 0, 2 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 2 + i * 4), getStairsForLevel(rand, level, EnumFacing.WEST, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, 0, 3 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 3 + i * 4), getStairsForLevel(rand, level, EnumFacing.WEST, EnumHalf.TOP));
					}
				}

				if ((maze[j][i] & 4) == 0) {
					if (layer == 2) {
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4), level == 5 ? true : false))
							if (rand.nextInt(25) == 0 && !isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 2 + i * 4))) && W.get(world, pos.add(4 + j * 4, 0, 2 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
								this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 2 + i * 4), blockHelper.DUNGEON_WALL_CANDLE_WEST);
							else {
								if (rand.nextInt(5) == 0 && level != 2)
									if(W.get(world, pos.add(4 + j * 4, 0, 2 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(4 + j * 4, 0, 2 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_WEST, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(4 + j * 4, 0, 1 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(4 + j * 4, 0, 1 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_WEST, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(4 + j * 4, 0,  3 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(4 + j * 4, 0, 3 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_WEST, rand, level);
							}
					}

					if (layer == 4) {
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 1 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 1 + i * 4), getStairsForLevel(rand, level, EnumFacing.EAST, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 2 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 2 + i * 4), getStairsForLevel(rand, level, EnumFacing.EAST, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 3 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 3 + i * 4), getStairsForLevel(rand, level, EnumFacing.EAST, EnumHalf.TOP));
					}
				}

				if ((maze[j][i] & 2) == 0) {
					if (layer == 2) {
						if(!isBlackListedForGen(pos.add(2, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGen(pos.add(26, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4)) && !isBlackListedForGenSpecial(pos.add(26, 0, 2), pos.add(2 + j * 4, -3, 2 + i * 4), level == 3 ? true : false) && !isBlackListedForGenSpecial(pos.add(2, 0, 26), pos.add(2 + j * 4, -3, 2 + i * 4), level == 5 ? true : false))
							if (rand.nextInt(25) == 0 && !isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, 0, 3 + i * 4))) && W.get(world, pos.add(2 + j * 4, 0, 4 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
								this.setBlockAndNotifyAdequately(world, pos.add(2 + j * 4, 0, 3 + i * 4), blockHelper.DUNGEON_WALL_CANDLE_NORTH);
							else {
								if (rand.nextInt(5) == 0 && level != 2)
									if(W.get(world, pos.add(2 + j * 4, 0, 4 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(2 + j * 4, 0, 4 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_NORTH, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(1 + j * 4, 0, 4 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(1 + j * 4, 0, 4 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_NORTH, rand, level);
								if (rand.nextInt(5) == 0)
									if(W.get(world, pos.add(3 + j * 4, 0, 4 + i * 4)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudBricksCarved)
										setAlcoveForLevel(world, pos.add(3 + j * 4, 0, 4 + i * 4), blockHelper.MUD_BRICKS_ALCOVE_NORTH, rand, level);
							}
					}

					if (layer == 4) {
						if (!isSolidStructureBlock(W.get(world, pos.add(1 + j * 4, 0, 3 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(1 + j * 4, 0, 3 + i * 4), getStairsForLevel(rand, level, EnumFacing.SOUTH, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(2 + j * 4, 0, 3 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(2 + j * 4, 0, 3 + i * 4), getStairsForLevel(rand, level, EnumFacing.SOUTH, EnumHalf.TOP));
						if (!isSolidStructureBlock(W.get(world, pos.add(3 + j * 4, 0, 3 + i * 4))))
							this.setBlockAndNotifyAdequately(world, pos.add(3 + j * 4, 0, 3 + i * 4), getStairsForLevel(rand, level, EnumFacing.SOUTH, EnumHalf.TOP));	
					}
				}
			}
		}
	}

	// Places doors and code blocks
	private void placeRuneCombination(World world, BlockPos pos, int level, Random rand) {
		if (level <= 6) {
			if (level == 1 || level == 3 || level == 5) {
				this.setBlockAndNotifyAdequately(world, pos.add(1, 0, 2), blockHelper.DUNGEON_DOOR_COMBINATION_EAST);
				this.setBlockAndNotifyAdequately(world, pos.add(27, 0, 26), blockHelper.DUNGEON_DOOR_WEST);
				setRandomCombinations(world, pos.add(1, 0, 2), pos.add(27, 0, 26), rand, false);

				if(level == 3) {
					this.setBlockAndNotifyAdequately(world, pos.add(26, 0, 1), blockHelper.DUNGEON_DOOR_MIMIC_SOUTH);
					setRandomCombinations(world, pos.add(1, 0, 2), pos.add(26, 0, 1), rand, true);
					for(int x = -1; x <= 1; x++)
						for(int y = -1; y <= 1; y++)
							this.setBlockAndNotifyAdequately(world, pos.add(26 + x, y, 0), IBlockState.AIR);
					microBuild.addBarrisheeCubby(world, pos.add(20, -2, -3), EnumFacing.SOUTH, rand, level);
				}
				if(level == 5) {
					this.setBlockAndNotifyAdequately(world, pos.add(1, 0, 26), blockHelper.DUNGEON_DOOR_CRAWLER_EAST);
					setRandomCombinations(world, pos.add(1, 0, 2), pos.add(1, 0, 26), rand, true);
					for(int z = -1; z <= 1; z++)
						for(int y = -1; y <= 1; y++)
							this.setBlockAndNotifyAdequately(world, pos.add(0, y, 26 + z), IBlockState.AIR);
				}
			} else {
				this.setBlockAndNotifyAdequately(world, pos.add(27, 0, 26), blockHelper.DUNGEON_DOOR_COMBINATION_WEST);
				this.setBlockAndNotifyAdequately(world, pos.add(1, 0, 2), blockHelper.DUNGEON_DOOR_EAST);
				setRandomCombinations(world, pos.add(27, 0, 26), pos.add(1, 0, 2), rand, false);
			}
		}
		if (level == 7)
			this.setBlockAndNotifyAdequately(world, pos.add(1, 0, 2), getMudBricksForLevel(rand, level, 2));
	}

	public void setRandomCombinations(World world, BlockPos codePos, BlockPos lockPos, Random rand, boolean isMimic) {
		IBlockState codeState = W.get(world, codePos);
		IBlockState lockState = W.get(world, lockPos);
		TileEntity tileCodeTe = W.tile(world, codePos);
		wod.blbackport.block.BlockDungeonDoorCombination.Tile tileCode = tileCodeTe instanceof wod.blbackport.block.BlockDungeonDoorCombination.Tile ? (wod.blbackport.block.BlockDungeonDoorCombination.Tile) tileCodeTe : null;
		if (tileCode instanceof wod.blbackport.block.BlockDungeonDoorCombination.Tile) {
			if(!isMimic) {
				tileCode.top_code = rand.nextInt(8);
				tileCode.mid_code = rand.nextInt(8);
				tileCode.bottom_code = rand.nextInt(8);
			}
			TileEntity tileLockTe = W.tile(world, lockPos);
		wod.blbackport.block.BlockDungeonDoorRunes.Tile tileLock = tileLockTe instanceof wod.blbackport.block.BlockDungeonDoorRunes.Tile ? (wod.blbackport.block.BlockDungeonDoorRunes.Tile) tileLockTe : null;
			if (tileLock instanceof wod.blbackport.block.BlockDungeonDoorRunes.Tile) {
				tileLock.top_code = tileCode.top_code;
				tileLock.mid_code = tileCode.mid_code;
				tileLock.bottom_code = tileCode.bottom_code;
				tileLock.is_in_dungeon = true;
			}
		}
		W.notify(world, codePos);
		W.notify(world, lockPos);
	}

	//Air Gaps for Stairs and barrier placements
	private void stairsAir(World world, Random rand, BlockPos pos, int level) {
		if (level == 1 || level == 3 || level == 5 || level == 7) {
			this.setBlockAndNotifyAdequately(world, pos.add(1, 5, 1), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 5, 2), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 5, 3), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 4, 2), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 4, 3), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 3, 3), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(2, 4, 3), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(2, 3, 3), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 6, 1), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 6, 2), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(1, 6, 3), IBlockState.AIR);
		} else if (level == 0 || level == 2 || level == 4 || level == 6) {
			this.setBlockAndNotifyAdequately(world, pos.add(27, 5, 27), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(27, 5, 26), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(27, 5, 25), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(27, 4, 26), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(27, 4, 25), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(27, 3, 25), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(26, 4, 25), IBlockState.AIR);
			this.setBlockAndNotifyAdequately(world, pos.add(26, 3, 25), IBlockState.AIR);
			if(level != 0) {
				this.setBlockAndNotifyAdequately(world, pos.add(27, 6, 27), IBlockState.AIR);
				this.setBlockAndNotifyAdequately(world, pos.add(27, 6, 26), IBlockState.AIR);
				this.setBlockAndNotifyAdequately(world, pos.add(27, 6, 25), IBlockState.AIR);
			}
		}
	}

	// Air gap for maze
	private void createAir(World world, BlockPos pos, Random rand, int w, int h, int level) {
		for (int i = 0; i < h * 4; i++)
			for (int j = 0; j < w * 4; j++)
				for (int k = 0; k <= 3; k++)
					if (!isSolidStructureBlock(W.get(world, pos.add(j, k, i))))
						this.setBlockAndNotifyAdequately(world, pos.add(j, k, i), IBlockState.AIR);
	}

	// Floor
	private void buildFloor(World world, BlockPos pos, Random rand, int w, int h, boolean addFeature, boolean addSpawners, int level) {
		for (int i = 0; i <= h * 4; i++) {
			for (int j = 0; j <= w * 4; j++) {
				if(!isSolidStructureBlock(W.get(world, pos.add(j, 0, i))))
					this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), getTilesForLevel(rand, level));
				if (rand.nextInt(15) == 0 && addFeature && !isSolidStructureBlock(W.get(world, pos.add(j, 1, i))) && W.get(world, pos.add(j, 0, i)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudTiles) {
					if (!isBlackListedAreaForGen(pos.add(2, 0, 2), pos.add(j, 0, i), 1) && !isBlackListedAreaForGen(pos.add(26, 0, 26), pos.add(j, 0, i), 1) && !isBlackListedAreaForGenSpecial(pos.add(26, 0, 2), pos.add(j, 0, i), 1, level == 3 ? true : false) && !isBlackListedAreaForGenSpecial(pos.add(2, 0, 26), pos.add(j, 0, i), 1, level == 5 ? true : false)) {
						if (rand.nextBoolean() && rand.nextBoolean())
							this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), blockHelper.getMudTilesWater(rand));
						else
							if (rand.nextBoolean() && rand.nextBoolean() && level >= 4)
								this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), blockHelper.PUFFSHROOM);
					}
				} 

				if (W.get(world, pos.add(j, 0, i)).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudTiles && W.isAir(world, pos.add(j, 1, i)))
					if (rand.nextInt(15) == 0)
						if (!isBlackListedAreaForGen(pos.add(2, 0, 2), pos.add(j, 0, i), 1) && !isBlackListedAreaForGen(pos.add(26, 0, 26), pos.add(j, 0, i), 1)  && !isBlackListedAreaForGenSpecial(pos.add(26, 0, 2), pos.add(j, 0, i), 1, level == 3 ? true : false) && !isBlackListedAreaForGenSpecial(pos.add(2, 0, 26), pos.add(j, 0, i), 1, level == 5 ? true : false))
							this.setBlockAndNotifyAdequately(world, pos.add(j, 1, i), rand.nextBoolean() ? getRandomMushroom(rand) : getRandomFloorPlant(rand));
			}
		}
	}

	// Roof
	private void buildRoof(World world, BlockPos pos, Random rand, int w, int h, int level) {
		for (int i = 0; i <= h * 4; i++) {
			for (int j = 0; j <= w * 4; j++) {
				//if (W.isAir(world, pos.add(j, 0, i)))
				this.setBlockAndNotifyAdequately(world, pos.add(j, 0, i), blockHelper.COMPACTED_MUD);
			}
		}
	}

	// Places alcoves and sets TE level (used for textures atm)
	public void setAlcoveForLevel(World world, BlockPos pos, IBlockState state, Random rand, int level) {
		this.setBlockAndNotifyAdequately(world, pos, state);
		TileEntity alcoveTe = W.tile(world, pos);
		wod.blbackport.block.BlockMudBrickAlcove.Tile alcove = alcoveTe instanceof wod.blbackport.block.BlockMudBrickAlcove.Tile ? (wod.blbackport.block.BlockMudBrickAlcove.Tile) alcoveTe : null;
		if (alcove != null) {
			alcove.setUpGreeble(rand); // 1.12 BlockMudBrickAlcove.onBlockAdded
			alcove.setDungeonLevel(level);
		}
	}

	public IBlockState getMudBricksForLevel(Random rand, int level, int layer) {
		return blockHelper.getMudBricksForLevel(rand, level, layer);
	}

	public IBlockState getPillarsForLevel(Random rand, int level, int layer) {
		return blockHelper.getPillarsForLevel(rand, level, layer);
	}

	public IBlockState getTilesForLevel(Random rand, int level) {
		return blockHelper.getTilesForLevel(rand, level);
	}

	public IBlockState getStairsForLevel(Random rand, int level, EnumFacing facing, EnumHalf half) {
		return blockHelper.getStairsForLevel(rand, level, facing, half);
	}

	public IBlockState getMudSlabsForLevel(Random rand, int level, EnumBlockHalfBL half) {
		return blockHelper.getMudSlabsForLevel(rand, level, half);
	}

	public IBlockState getRandomMushroom(Random rand) {
		return blockHelper.getRandomMushroom(rand);
	}

	public IBlockState getRandomFloorPlant(Random rand) {
		return blockHelper.getRandomFloorPlant(rand);
	}

	public IBlockState getRandomHangingPlant(Random rand) {
		return blockHelper.getRandomHangingPlant(rand);
	}

	public IBlockState getRandomBeam(EnumFacing facing, Random rand, int level, int count, boolean randomiseLine) {
		return blockHelper.getRandomBeam(facing, rand, level, count, randomiseLine);
	}

	public IBlockState getRandomSupportBeam(EnumFacing facing, boolean isTop, Random rand) {
		return blockHelper.getRandomSupportBeam(facing, isTop, rand);
	}

	public void setRandomRoot(World world, BlockPos pos, Random rand) {
		blockHelper.setRandomRoot(world, pos, rand);
	}

	public boolean isSolidStructureBlock(IBlockState state) {
		return blockHelper.STRUCTURE_BLOCKS.get(state) != null;
	}

	private void guard(BlockPos pos, boolean guarded) {
		this.location.setGuarded(pos.getX(), pos.getY(), pos.getZ(), guarded);
	}

	/** 1.12 isProtectedBlock: everything but air, spawners, pots and urns, plants, roots, ore blocks, chests, weak blocks, water, moss. */
	protected boolean isProtectedBlock(IBlockState state) {
		Block block = state.getBlock();
		if (state.equals(SludgeWormMazeBlockHelper.cryptReward())) return false; // the crypt reward can be mined
		return !state.isAir() && block != thebetweenlands.blocks.BLBlockRegistry.blSpawner
				&& block != wod.blbackport.block.MudLootPots.pot1 && block != wod.blbackport.block.MudLootPots.pot2 && block != wod.blbackport.block.MudLootPots.pot3
				&& block != thebetweenlands.blocks.BLBlockRegistry.root && block != thebetweenlands.blocks.BLBlockRegistry.hanger
				&& !(block instanceof net.minecraft.block.BlockBush) && !(block instanceof wod.blbackport.block.DungeonPlants.Hanging) && !(block instanceof wod.blbackport.block.DungeonPlants.EdgePlant) && !(block instanceof wod.blbackport.block.DungeonPlants.Cross)
				&& block != thebetweenlands.blocks.BLBlockRegistry.valoniteBlock && block != thebetweenlands.blocks.BLBlockRegistry.syrmoriteBlock && block != thebetweenlands.blocks.BLBlockRegistry.octineBlock
				&& block != thebetweenlands.blocks.BLBlockRegistry.weedwoodChest
				&& block != wod.blbackport.content.MudDungeonBlocks.weakPolishedLimestone && block != wod.blbackport.content.MudDungeonBlocks.weakBetweenstoneTiles
				&& block != wod.blbackport.content.MudDungeonBlocks.weakMossyBetweenstoneTiles
				&& block != wod.blbackport.WoDBetweenlandsBackport.lootUrn && block != thebetweenlands.blocks.BLBlockRegistry.stagnantWaterFluid
				&& block != thebetweenlands.blocks.BLBlockRegistry.wallPlants;
	}

	/** 1.12 WorldGenerator.setBlockAndNotifyAdequately (doBlockNotify false: flag 2) + location guard + loot. */
	public void setBlockAndNotifyAdequately(World worldIn, BlockPos pos, IBlockState state) {
		this.guard(pos, this.isProtectedBlock(state));

		W.set(worldIn, pos, state, 2);

		if(state.block instanceof wod.blbackport.block.BlockDungeonDoorRunes && !wod.blbackport.block.BlockDungeonDoorRunes.invisible(state.meta)) {
			// 1.12 onBlockAdded: the 8 invisible parts of the 3x3 door
			int f = wod.blbackport.block.BlockDungeonDoorRunes.facing(state.meta);
			((wod.blbackport.block.BlockDungeonDoorRunes) state.block).placeParts(worldIn, pos.getX(), pos.getY(), pos.getZ(), f);
			for(int a = -1; a <= 1; a++) for(int b = -1; b <= 1; b++)
				this.guard(f == 2 || f == 3 ? pos.add(a, b, 0) : pos.add(0, b, a), true);
		}

		TileEntity tile = W.tile(worldIn, pos);
		if(tile instanceof IInventory) this.fillLoot(pos, state, (IInventory) tile);
	}

	/** 1.12 getLootTableForBlock + shared loot pool, with the BL 1.7.10 loot tables. */
	protected void fillLoot(BlockPos pos, IBlockState state, IInventory inv) {
		Block block = state.getBlock();
		Random random = new Random(this.lootRng.nextLong());
		if(block == wod.blbackport.WoDBetweenlandsBackport.lootUrn || block == wod.blbackport.block.DungeonModelBlocks.mudBrickAlcove) {
			if(this.location.isInside("crypt", pos.getX(), pos.getY(), pos.getZ())) {
				LootUtil.generateLoot(inv, random, LootTables.DUNGEON_POT_LOOT, 2, 3);
			} else {
				LootUtil.generateLoot(inv, random, LootTables.DUNGEON_POT_LOOT, 1, 3);
			}
			if(inv instanceof wod.blbackport.tile.TileEntityLootUrn) ((wod.blbackport.tile.TileEntityLootUrn) inv).markLootRolled();
			this.lootContainers++;
		} else if(block == thebetweenlands.blocks.BLBlockRegistry.weedwoodChest) {
			if(this.location.isInside("barrishee_lair", pos.getX(), pos.getY(), pos.getZ())) {
				LootUtil.generateLoot(inv, random, LootTables.DUNGEON_CHEST_LOOT, 6, 9);
			} else {
				LootUtil.generateLoot(inv, random, LootTables.DUNGEON_CHEST_LOOT, 4, 7);
			}
			wod.blbackport.item.ItemDeepWaterRecord.maybeAdd(inv, random, 8); // stage 7: Deep Water Theme disc
			wod.blbackport.block.Waystone.maybeAddWayfinder(inv, random, 18); // 1.12 sludge_worm_dungeon_chest: weight 2 of 179, 4..6 rolls
			this.lootContainers++;
		} else if(block == thebetweenlands.blocks.BLBlockRegistry.itemShelf) {
			LootUtil.generateLoot(inv, random, LootTables.COMMON_POT_LOOT, 1, 2);
			this.lootContainers++;
		}
	}
}
