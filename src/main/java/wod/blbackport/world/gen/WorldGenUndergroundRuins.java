package wod.blbackport.world.gen;

import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.items.BLItemRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.mud.IBlockState;

/**
 * 1.12 WorldGenUndergroundRuins (3.9.6): six small ruins of pitstone (bricks, tiles, pillars, brick walls, slabs, stairs)
 * on the pitstone floor of caves, ported line by line (structure1..6, random type and rotation); each first checks that
 * its walls stand in replaceable blocks and that the floor under it can be filled with at most 4 blocks of pitstone,
 * then fills it. Loot pots (BL 1.7.10 pots 1..3, random facing) with 1.12 underground_ruins_pot loot (1..3 items of what
 * exists in 1.7.10). The 1.12 bugs are kept: PITSTONE_CHISELED is the pillar, the "upside down" slab is a bottom slab.
 * The helper is the 1.12 WorldGenHelper (rotatedCubeVolume, rotatedCubeCantReplace, rotatedLootPot with the origin
 * shifted by width / 2, depth / 2); "is the area loaded" checks use chunkExists. The 1.12 location storage (RUINS, no
 * guard) is not kept. Placement (BackportDecorator): 200 attempts per chunk in all Betweenlands biomes as in 1.12.
 */
public class WorldGenUndergroundRuins extends WorldGenerator {

	public final IBlockState PITSTONE_TILES = IBlockState.of(BLBlockRegistry.pitstoneTiles);
	public final IBlockState PITSTONE_BRICKS = IBlockState.of(BLBlockRegistry.pitstoneBricks);
	public final IBlockState PITSTONE_PILLAR = IBlockState.of(BLBlockRegistry.pitstonePillar);
	public final IBlockState PITSTONE_BRICK_WALL = IBlockState.of(BLBlockRegistry.pitstoneBrickWall);
	public final IBlockState PITSTONE_CHISELED = IBlockState.of(BLBlockRegistry.pitstonePillar); // 1.12: the pillar
	public final IBlockState PITSTONE_BRICK_SLAB = IBlockState.of(BLBlockRegistry.pitstoneBrickSlab);
	public final IBlockState PITSTONE_BRICK_SLAB_UPSIDE_DOWN = IBlockState.of(BLBlockRegistry.pitstoneBrickSlab); // 1.12: bottom slab too
	public final IBlockState PITSTONE_BRICK_STAIRS = IBlockState.of(BLBlockRegistry.pitstoneBrickStairs);

	private static final int[] STAIR = {0, 3, 1, 2}, UPSIDE_DOWN_STAIR = {4, 7, 5, 6};

	protected int width, depth;

	public WorldGenUndergroundRuins() {
		super(false);
	}

	/** 1.12 WorldGenUndergroundRuins.generate: down from the given point (above the cave water level) to pitstone with air above. */
	@Override
	public boolean generate(World world, Random random, int x, int y, int z) {
		boolean stop = true;
		while (y > CAVE_WATER_HEIGHT) {
			if (world.getBlock(x, y - 1, z) == BLBlockRegistry.pitstone && world.isAirBlock(x, y, z)) {
				stop = false;
				break;
			}
			y--;
		}
		if (stop) return false;
		boolean generated;
		int type = random.nextInt(6);
		switch (type) {
			case 0: generated = this.structure1(world, random, x, y, z, null); break;
			case 1: generated = this.structure2(world, random, x, y, z, null); break;
			case 2: generated = this.structure3(world, random, x, y, z, null); break;
			case 3: generated = this.structure4(world, random, x, y, z, null); break;
			case 4: generated = this.structure5(world, random, x, y, z, null); break;
			default: generated = this.structure6(world, random, x, y, z, null); break;
		}
		if (generated) cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Underground ruins %d at %d %d %d", type + 1, x, y, z);
		return generated;
	}

	/** 1.7.10 cave water level (BL WorldProviderBetweenlands: 1.12 has 15). */
	public static final int CAVE_WATER_HEIGHT = 20;

	private boolean structure1(World world, Random random, int x, int y, int z, Object location) {
		width = 7;
		depth = 6;
		int direction = random.nextInt(4);
		if (rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, 1, 4, depth, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 6, 0, 0, 1, 4, depth, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, width, 4, 1, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 0, 0, 5, width, 4, 1, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, true))
			return false;
		
		
		makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, false);
		
		rotatedCubeVolume(world, x, y, z, 0, 0, 0, PITSTONE_TILES, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 6, 0, 0, PITSTONE_TILES, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 5, 0, 0, PITSTONE_TILES, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 0, PITSTONE_TILES, 2, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 5, PITSTONE_TILES, 5, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 1, 0, PITSTONE_BRICKS, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 5, PITSTONE_BRICKS, 5, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1 + random.nextInt(5), 1, 5, PITSTONE_CHISELED, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 6, 1, 0, PITSTONE_BRICKS, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 6, 1, 2 + random.nextInt(2), IBlockState.AIR, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 0, PITSTONE_BRICKS, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 6, 2, 0, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 5, PITSTONE_BRICKS, 7, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2 + random.nextInt(4), 2, 5, IBlockState.AIR, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 3, PITSTONE_BRICKS, 1, 1, 2, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 0, PITSTONE_BRICKS, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 3, 4, PITSTONE_BRICKS, 1, 1, 2, direction);

		rotatedLootPot(world, random, x, y, z, 1, 0, 1, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 5, 0, 1, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 1, 0, 4, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 5, 0, 4, direction, 1, 2, 3, null);
		return true;
	}


	private boolean structure2(World world, Random random, int x, int y, int z, Object location) {
		width = 9;
		depth = 11;
		int direction = random.nextInt(4);
		int height = 6 + random.nextInt(2);
		if (rotatedCubeCantReplace(world, x, y, z, 4, height - 3, 0, 5, height - 3, depth, direction) || rotatedCubeCantReplace(world, x, y, z, 0, height - 3, 6, 4, height - 3, 5, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 6, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 0, -1, 10, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 4, -1, 6, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 4, -1, 10, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 4, -1, 2, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 8, -1, 6, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 8, -1, 10, 1, 1, direction, true)
				|| !makePitstoneSupport(world, x, y, z, 8, -1, 2, 1, 1, direction, true))
			return false;
		
		
		makePitstoneSupport(world, x, y, z, 0, -1, 6, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 0, -1, 10, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 4, -1, 6, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 4, -1, 10, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 4, -1, 2, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 8, -1, 6, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 8, -1, 10, 1, 1, direction, false);
		makePitstoneSupport(world, x, y, z, 8, -1, 2, 1, 1, direction, false);

		rotatedCubeVolume(world, x, y, z, 0, 0, 6, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 10, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 0, 6, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 0, 10, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 0, 2, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 0, 6, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 0, 10, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 0, 2, PITSTONE_BRICKS, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 1, 6, PITSTONE_PILLAR, 1, 2 + random.nextInt(3), 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 1, 10, PITSTONE_PILLAR, 1, random.nextInt(3), 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 6, PITSTONE_PILLAR, 1, height - 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 10, PITSTONE_PILLAR, 1, height - 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 2, PITSTONE_PILLAR, 1, height - 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 1, 6, PITSTONE_PILLAR, 1, height - 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 1, 10, PITSTONE_PILLAR, 1, height - 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, 1, 2, PITSTONE_PILLAR, 1, height - 3, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, height - 2, 10, PITSTONE_BRICKS, 8, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2, height - 2, 9, PITSTONE_TILES, 6, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, height - 2, 8, PITSTONE_TILES, 5, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2, height - 2, 7, PITSTONE_TILES, 6, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, height - 2, 6, PITSTONE_BRICKS, 4, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 8, height - 2, 0, PITSTONE_BRICKS, 1, 1, 10, direction);
		rotatedCubeVolume(world, x, y, z, 7, height - 2, 1, PITSTONE_TILES, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 6, height - 2, 2, PITSTONE_TILES, 1, 1, 5, direction);
		rotatedCubeVolume(world, x, y, z, 5, height - 2, 3, PITSTONE_TILES, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 4, height - 2, 2, PITSTONE_BRICKS, 1, 1, 4, direction);

		rotatedCubeVolume(world, x, y, z, 8, height - 1, 10, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 8, height - 1, 1, PITSTONE_BRICK_WALL, 1, 1, 9, direction);
		rotatedCubeVolume(world, x, y, z, 8, height - 1, 2 + random.nextInt(7), IBlockState.AIR, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, height - 1, 2, PITSTONE_BRICK_WALL, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 4, height - 1, 3 + random.nextInt(2), IBlockState.AIR, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, height - 1, 6, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2, height - 1, 10, PITSTONE_BRICK_WALL, 6, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3 + random.nextInt(4), height - 1, 10, IBlockState.AIR, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, height - 1, 6, PITSTONE_BRICK_WALL, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, height - 1, 6, PITSTONE_BRICK_WALL, 1, 1, 1, direction);
		if (random.nextBoolean())
			rotatedCubeVolume(world, x, y, z, 8, height, 10, PITSTONE_CHISELED, 1, 1, 1, direction);


		rotatedLootPot(world, random, x, y, z, 7, height - 1, 9, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 5, height - 1, 4, direction, 1, 2, 4, null);
		rotatedLootPot(world, random, x, y, z, 1, 0, 7, direction, 1, 2, 4, null);
		rotatedLootPot(world, random, x, y, z, 7, 0, 9, direction, 1, 2, 4, null);
		return true;
	}

	private boolean structure3(World world, Random random, int x, int y, int z, Object location) {
		width = 6;
		depth = 6;
		int direction = 0;
		if (rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, width, 7, depth, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, true))
			return false;

		
		makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, false);

		rotatedCubeVolume(world, x, y, z, 1, 0, 1, PITSTONE_TILES, 4, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 0, PITSTONE_BRICKS, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 5, PITSTONE_BRICKS, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 0, 0, PITSTONE_BRICKS, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 0, 5, PITSTONE_BRICKS, 1, 2, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, 0, 0, getStateFromRotation(3, direction, PITSTONE_BRICK_STAIRS, STAIR), 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 1, getStateFromRotation(0, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 5, getStateFromRotation(1, direction, PITSTONE_BRICK_STAIRS, STAIR), 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 0, 1, getStateFromRotation(2, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 4, direction);

		rotatedCubeVolume(world, x, y, z, 0, 2, 0, PITSTONE_PILLAR, 1, 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 5, PITSTONE_PILLAR, 1, 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 2, 0, PITSTONE_PILLAR, 1, 3, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 2, 5, PITSTONE_PILLAR, 1, 3, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 5, 0, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 5, 5, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 5, 0, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 5, 5, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 5, 0, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 5, 1, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 1, 5, 5, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 5, 1, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 1, 1, 4, direction);

		rotatedCubeVolume(world, x, y, z, 1, 6, 0, PITSTONE_BRICK_SLAB, 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 6, 1, PITSTONE_BRICK_SLAB, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 1, 6, 5, PITSTONE_BRICK_SLAB, 4, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 5, 6, 1, PITSTONE_BRICK_SLAB, 1, 1, 4, direction);

		rotatedLootPot(world, random, x, y, z, 1, 1, 1, 0, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 4, 1, 1, 0, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 1, 1, 4, 0, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 4, 1, 4, 0, 1, 2, 3, null);
		return true;
	}

	private boolean structure4(World world, Random random, int x, int y, int z, Object location) {
		depth = 11;
		width = 5;
		int direction = random.nextInt(4);
		if (rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, width, 4, depth, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, true))
			return false;
		
		
		makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, false);

		rotatedCubeVolume(world, x, y, z, 0, 0, 0, PITSTONE_BRICKS, 1, 1, 11, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 4, PITSTONE_BRICKS, 1, 4, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 10, PITSTONE_BRICKS, 1, 4, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, 0, 4, PITSTONE_BRICKS, 1, 4, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, 0, 10, PITSTONE_BRICKS, 1, 4, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 0, 2, PITSTONE_BRICKS, 1, 1, 9, direction);
		rotatedCubeVolume(world, x, y, z, 2, 0, 10, PITSTONE_BRICKS, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 1, 2, PITSTONE_BRICKS, 1, 1, 9, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 3, PITSTONE_BRICKS, 1, 1, 8, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 5, PITSTONE_BRICK_SLAB, 1, 1, 5, direction);
		rotatedCubeVolume(world, x, y, z, 3, 1, 5, PITSTONE_BRICK_SLAB, 1, 1, 5, direction);
		rotatedCubeVolume(world, x, y, z, 2, 1, 10, PITSTONE_CHISELED, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, 2, 5, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 1, 1, 5, direction);
		rotatedCubeVolume(world, x, y, z, 3, 2, 5, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 1, 1, 5, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 3, PITSTONE_BRICKS, 1, 1, 8, direction);
		rotatedCubeVolume(world, x, y, z, 4, 2, 4, PITSTONE_BRICKS, 1, 1, 7, direction);
		rotatedCubeVolume(world, x, y, z, 2, 2, 10, PITSTONE_BRICKS, 1, 2, 1, direction);

		//TODO: Check stairs
		rotatedCubeVolume(world, x, y, z, 2, 2, 4, getStateFromRotation(3, direction, PITSTONE_BRICK_STAIRS, UPSIDE_DOWN_STAIR), 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, 3, 4, PITSTONE_BRICKS, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 2, 3, 4, PITSTONE_BRICKS, 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 3, 3, 4, PITSTONE_BRICKS, 1, 1, 6, direction);

		for (int i = 0; i <= 4; i++) {
			rotatedLootPot(world, random, x, y, z, 1, 0, 5 + i, direction, 1, 2, 4, null);
			rotatedLootPot(world, random, x, y, z, 3, 0, 5 + i, direction, 1, 2, 4, null);
		}
		return true;
	}


	private boolean structure5(World world, Random random, int x, int y, int z, Object location) {
		depth = 8;
		width = 7;
		int direction = random.nextInt(4);

		if (rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, width, 5, depth, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, true))
			return false;
		
		
		makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, false);

		rotatedCubeVolume(world, x, y, z, 1, 0, 0, PITSTONE_BRICKS, 7, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 6, PITSTONE_BRICKS, 7, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 0, PITSTONE_BRICKS, 1, 1, 7, direction);
		rotatedCubeVolume(world, x, y, z, 7, 0, 0, PITSTONE_BRICKS, 1, 1, 7, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 2, PITSTONE_BRICK_WALL, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 0, 4, PITSTONE_BRICK_WALL, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2, 0, 1, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, 0, 1, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 3, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 6, 0, 1, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 2, 0, 5, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 3, 0, 5, PITSTONE_BRICK_SLAB_UPSIDE_DOWN, 3, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 6, 0, 5, PITSTONE_BRICKS, 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, 1, 0, PITSTONE_TILES, 7, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 6, PITSTONE_TILES, 7, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 0, PITSTONE_TILES, 1, 2, 7, direction);
		rotatedCubeVolume(world, x, y, z, 7, 1, 0, PITSTONE_TILES, 1, 2, 7, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 0, PITSTONE_BRICK_WALL, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 4, 1, 6, PITSTONE_BRICK_WALL, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 7, 1, 3, PITSTONE_BRICK_WALL, 1, 2, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 1, PITSTONE_BRICK_WALL, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 1, 5, PITSTONE_BRICK_WALL, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 3, IBlockState.AIR, 1, 2, 1, direction);

		//TODO: Check stairs
		rotatedCubeVolume(world, x, y, z, 0, 2, 2, getStateFromRotation(3, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 3, getStateFromRotation(0, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 0, 2, 4, getStateFromRotation(1, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 1, 3, 0, getStateFromRotation(3, direction, PITSTONE_BRICK_STAIRS, STAIR), 7, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 1, 3, 1, getStateFromRotation(0, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 6, direction);
		rotatedCubeVolume(world, x, y, z, 2, 3, 6, getStateFromRotation(1, direction, PITSTONE_BRICK_STAIRS, STAIR), 6, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 7, 3, 1, getStateFromRotation(2, direction, PITSTONE_BRICK_STAIRS, STAIR), 1, 1, 5, direction);

		rotatedCubeVolume(world, x, y, z, 2, 4, 1, PITSTONE_BRICK_SLAB, 5, 1, 5, direction);

		rotatedLootPot(world, random, x, y, z, 2, 1, 1, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 2, 1, 5, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 6, 1, 1, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 6, 1, 5, direction, 1, 2, 3, null);
		return true;
	}

	private boolean structure6(World world, Random random, int x, int y, int z, Object location) {
		width = 7;
		depth = 7;
		int direction = random.nextInt(4);
		if (rotatedCubeCantReplace(world, x, y, z, 0, 0, 0, 3, 2, 1, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 1, 0, 0, 1, 1, 1, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 6, 0, 3, 1, 2, 3, direction)
				|| rotatedCubeCantReplace(world, x, y, z, 2, 0, 6, 4, 3, 1, direction))
			return false;
		if (!makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, true))
			return false;
		
		
		makePitstoneSupport(world, x, y, z, 0, -1, 0, width, depth, direction, false);

		rotatedCubeVolume(world, x, y, z, 0, 0, 0, PITSTONE_BRICKS, 1, 1, 3, direction);
		rotatedCubeVolume(world, x, y, z, 1, 0, 0, PITSTONE_BRICKS, 1, 1, 1, direction);
		rotatedCubeVolume(world, x, y, z, 6, 0, 3, PITSTONE_BRICKS, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 2, 0, 6, PITSTONE_BRICKS, 4, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 0, 1, 0, PITSTONE_BRICKS, 1, 1, 2, direction);
		rotatedCubeVolume(world, x, y, z, 6, 1, 4, PITSTONE_BRICKS, 1, 1, 4, direction);
		rotatedCubeVolume(world, x, y, z, 3, 1, 6, PITSTONE_BRICKS, 3, 1, 1, direction);

		rotatedCubeVolume(world, x, y, z, 5, 2, 6, PITSTONE_BRICKS, 2, 1, 1, direction);

		rotatedLootPot(world, random, x, y, z, 5, 0, 5, direction, 1, 2, 3, null);
		rotatedLootPot(world, random, x, y, z, 1, 0, 1, direction, 1, 2, 3, null);
		return true;
	}





	// ------------------------------------------------------------------------------------------- 1.12 WorldGenHelper

	/** Rotated position of (offsetX, offsetY, offsetZ) as rotatedCubeVolume places it (origin already shifted). */
	private int[] rot(int x, int y, int z, int ox, int oy, int oz, int r) {
		switch (r) {
			case 0: return new int[] {x + ox, y + oy, z + oz};
			case 1: return new int[] {x + oz, y + oy, z + this.depth - ox - 1};
			case 2: return new int[] {x + this.width - ox - 1, y + oy, z + this.depth - oz - 1};
			default: return new int[] {x + this.width - oz - 1, y + oy, z + ox};
		}
	}

	private static void set(World w, int[] p, IBlockState s) {
		w.setBlock(p[0], p[1], p[2], s.block, s.meta, 2); // setBlock
	}

	public final void rotatedCubeVolume(World world, int x, int y, int z, int offsetX, int offsetY, int offsetZ, IBlockState state, int sizeWidth, int sizeHeight, int sizeDepth, int rotation) {
		x -= this.width / 2;
		z -= this.depth / 2;
		for (int a = 0; a < sizeWidth; a++)
			for (int b = 0; b < sizeHeight; b++)
				for (int c = 0; c < sizeDepth; c++)
					set(world, this.rot(x, y, z, offsetX + a, offsetY + b, offsetZ + c, rotation), state);
	}

	public boolean rotatedCubeCantReplace(World world, int x, int y, int z, int offsetA, int offsetB, int offsetC, int sizeWidth, int sizeHeight, int sizeDepth, int direction) {
		x -= this.width / 2;
		z -= this.depth / 2;
		for (int a = 0; a < sizeWidth; a++)
			for (int b = 0; b < sizeHeight; b++)
				for (int c = 0; c < sizeDepth; c++) {
					int[] p = this.rot(x, y, z, offsetA + a, offsetB + b, offsetC + c, direction);
					if (!world.blockExists(p[0], p[1], p[2]) || !world.getBlock(p[0], p[1], p[2]).isReplaceable(world, p[0], p[1], p[2])) return true;
				}
		return false;
	}

	/** In the ruins class: fill the floor under the area with pitstone down to 4 blocks (simulate: only check). */
	private boolean makePitstoneSupport(World world, int x, int y, int z, int offsetX, int offsetY, int offsetZ, int sizeWidth, int sizeDepth, int direction, boolean simulate) {
		x -= this.width / 2;
		z -= this.depth / 2;
		for (int a = 0; a < sizeWidth; a++)
			for (int c = 0; c < sizeDepth; c++) {
				int[] p = this.rot(x, y, z, offsetX + a, offsetY, offsetZ + c, direction);
				if (!world.blockExists(p[0], p[1], p[2])) return false;
				int yy = p[1], times = 0;
				while (world.getBlock(p[0], yy, p[2]).isReplaceable(world, p[0], yy, p[2])) {
					if (!simulate) world.setBlock(p[0], yy, p[2], BLBlockRegistry.pitstone, 0, 2);
					yy--;
					if (++times > 4) {
						if (simulate) return false;
						break;
					}
				}
			}
		return true;
	}

	public IBlockState getStateFromRotation(int start, int rotation, IBlockState state, int[] sequence) {
		return IBlockState.of(state.block, sequence[(rotation + start) % sequence.length]);
	}

	public void rotatedLootPot(World world, Random rand, int x, int y, int z, int offsetX, int offsetY, int offsetZ, int rotation, int min, int max, int chance, Object lootTable) {
		x -= this.width / 2;
		z -= this.depth / 2;
		if (rand.nextInt(chance) == 0) return;
		int[] p = this.rot(x, y, z, offsetX, offsetY, offsetZ, rotation);
		Block[] pots = {BLBlockRegistry.lootPot1, BLBlockRegistry.lootPot2, BLBlockRegistry.lootPot3};
		world.setBlock(p[0], p[1], p[2], pots[rand.nextInt(3)], rand.nextInt(4), 2);
		TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
		if (te instanceof IInventory) fillPot((IInventory) te, rand);
	}

	// ------------------------------------------------------------------------------------------- loot

	/** 1.12 underground_ruins_pot, 1..3 rolls, items that exist in 1.7.10 (weight, item, meta, min, max). */
	private static Object[][] loot;

	private static Object[][] loot() {
		if (loot == null) {
			loot = new Object[][] {
				{40, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1), 2, 4},
				{35, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SULFUR, 1), 3, 6},
				{26, new ItemStack(BLItemRegistry.sapBall), 2, 6},
				{12, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.LURKER_SKIN, 1), 2, 3},
				{8, new ItemStack(wod.blbackport.block.Waystone.wayfinder), 1, 1}, // 1.12 bone wayfinder
				{18, new ItemStack(BLItemRegistry.anglerToothArrow), 2, 8},
				{12, new ItemStack(WoDBetweenlandsBackport.syrmoriteNugget), 2, 8},
				{12, new ItemStack(WoDBetweenlandsBackport.octineNugget), 2, 8},
				{11, new ItemStack(BLItemRegistry.poisonedAnglerToothArrow), 2, 8},
				{11, new ItemStack(BLItemRegistry.octineArrow), 2, 8},
				{11, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.LIMESTONE_FLUX, 1), 1, 3},
				{8, new ItemStack(BLItemRegistry.wightsHeart), 1, 1},
				{6, new ItemStack(BLItemRegistry.basiliskArrow), 1, 2},
				{15, new ItemStack(BLItemRegistry.weepingBluePetal), 1, 1},
				{15, new ItemStack(BLItemRegistry.reedDonut), 1, 1},
				{5, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.VALONITE_SHARD, 1), 1, 2}, // 1.12 valonite splinter
				{3, ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.AMULET_SOCKET, 1), 1, 1},
				{4, new ItemStack(BLItemRegistry.aspectrusCropSeed), 1, 2},
			};
		}
		return loot;
	}

	private static void fillPot(IInventory inv, Random rand) {
		Object[][] table = loot();
		int total = 0;
		for (Object[] e : table) total += (Integer) e[0];
		int rolls = 1 + rand.nextInt(3);
		for (int i = 0; i < rolls; i++) {
			int r = rand.nextInt(total);
			for (Object[] e : table) {
				r -= (Integer) e[0];
				if (r < 0) {
					ItemStack st = ((ItemStack) e[1]).copy(); // copy
					int min = (Integer) e[2], max = (Integer) e[3];
					st.stackSize = min + rand.nextInt(max - min + 1);
					int slot = rand.nextInt(inv.getSizeInventory());
					for (int k = 0; k < inv.getSizeInventory() && inv.getStackInSlot(slot) != null; k++) slot = (slot + 1) % inv.getSizeInventory();
					if (inv.getStackInSlot(slot) == null) inv.setInventorySlotContents(slot, st);
					break;
				}
			}
		}
	}
}
