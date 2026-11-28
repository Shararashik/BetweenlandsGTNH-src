package wod.blbackport.world.gen.mud;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.world.World;

/**
 * Port of the 1.12 SludgeWormMazeBlockHelper (porthelper.py): the block states of the Sludge Worm Dungeon mapped to
 * the backport and BL 1.7.10 blocks. Not ported yet / substitutes: the light tower beam blocks (part 4: pitstone), the
 * energy barriers and the decay pit floor blocks (parts 4, 7: air), mud tiles with water (stagnant water), compacted mud
 * slope (compacted mud slab), mud brick roof (mud brick stairs), puffshroom (flat head mushroom), dead moss and lichen
 * (BL wallPlants), ground items (items lying there since 0.81) and armour stands (nothing).
 */
public class SludgeWormMazeBlockHelper {

	private static IBlockState s(Block b) { return IBlockState.of(b); }
	private static IBlockState s(Block b, int meta) { return IBlockState.of(b, meta); }
	private static IBlockState k(Block b, int meta, IBlockState.Kind kind) { return IBlockState.of(b, meta, kind); }
	private static IBlockState h(Block b) { return IBlockState.of(b, 0, IBlockState.Kind.HORIZONTAL); }
	private static IBlockState st(Block b) { return IBlockState.of(b, 0, IBlockState.Kind.STAIRS); }
	private static IBlockState sl(Block b) { return IBlockState.of(b, 0, IBlockState.Kind.SLAB); }

	
	public IBlockState AIR = IBlockState.AIR;
	public IBlockState MOB_SPAWNER = s(thebetweenlands.blocks.BLBlockRegistry.blSpawner);

	//shrooms
	public IBlockState BLACK_HAT_MUSHROOM = s(thebetweenlands.blocks.BLBlockRegistry.blackHatMushroom);
	public IBlockState FLAT_HEAD_MUSHROOM = s(thebetweenlands.blocks.BLBlockRegistry.flatHeadMushroom);
	public IBlockState ROTBULB = s(wod.blbackport.block.DungeonPlants.rotbulb);

	//floor plants
	public IBlockState TALL_SLUDGECREEP = s(thebetweenlands.blocks.BLBlockRegistry.sludgecreep);
	public IBlockState PALE_GRASS = s(wod.blbackport.block.DungeonPlants.paleGrass);
	
	//wall plants
	public IBlockState MOSS = k(thebetweenlands.blocks.BLBlockRegistry.wallPlants, 2, IBlockState.Kind.WALL_PLANT);
	public IBlockState LICHEN = k(thebetweenlands.blocks.BLBlockRegistry.wallPlants, 8, IBlockState.Kind.WALL_PLANT);

	//edge plants
	public IBlockState EDGE_SHROOM = h(wod.blbackport.block.DungeonPlants.edgeShroom);
	public IBlockState EDGE_MOSS = h(wod.blbackport.block.DungeonPlants.edgeMoss);
	public IBlockState EDGE_LEAF = h(wod.blbackport.block.DungeonPlants.edgeLeaf);

	//hanging plants
	public IBlockState CRYPTWEED = s(wod.blbackport.block.DungeonPlants.cryptweed);
	public IBlockState STRING_ROOTS = s(wod.blbackport.block.DungeonPlants.stringRoots);
	public IBlockState HANGER = s(thebetweenlands.blocks.BLBlockRegistry.hanger);

	public IBlockState STAGNANT_WATER = s(thebetweenlands.blocks.BLBlockRegistry.stagnantWaterFluid);

	public IBlockState DUNGEON_WALL_CANDLE_NORTH = h(wod.blbackport.block.DungeonModelBlocks.wallCandle).facing(EnumFacing.NORTH);
	public IBlockState DUNGEON_WALL_CANDLE_EAST = h(wod.blbackport.block.DungeonModelBlocks.wallCandle).facing(EnumFacing.EAST);
	public IBlockState DUNGEON_WALL_CANDLE_SOUTH = h(wod.blbackport.block.DungeonModelBlocks.wallCandle).facing(EnumFacing.SOUTH);
	public IBlockState DUNGEON_WALL_CANDLE_WEST = h(wod.blbackport.block.DungeonModelBlocks.wallCandle).facing(EnumFacing.WEST);
	public IBlockState CHEST = k(thebetweenlands.blocks.BLBlockRegistry.weedwoodChest, 2, IBlockState.Kind.FACING6);
	public IBlockState WORM_DUNGEON_PILLAR = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 0);
	public IBlockState WORM_DUNGEON_PILLAR_TOP = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 6);
	public IBlockState WORM_DUNGEON_PILLAR_DECAY_1 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 1);
	public IBlockState WORM_DUNGEON_PILLAR_TOP_DECAY_1 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 7);
	public IBlockState WORM_DUNGEON_PILLAR_DECAY_2 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 2);
	public IBlockState WORM_DUNGEON_PILLAR_TOP_DECAY_2 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 8);
	public IBlockState WORM_DUNGEON_PILLAR_DECAY_3 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 3);
	public IBlockState WORM_DUNGEON_PILLAR_TOP_DECAY_3 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 9);
	public IBlockState WORM_DUNGEON_PILLAR_DECAY_4 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 4);
	public IBlockState WORM_DUNGEON_PILLAR_TOP_DECAY_4 = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 10);
	public IBlockState WORM_DUNGEON_PILLAR_DECAY_FULL = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 5);
	public IBlockState WORM_DUNGEON_PILLAR_TOP_DECAY_FULL = s(wod.blbackport.content.MudDungeonBlocks.wormDungeonPillar, 11);

	public IBlockState MUD_TILES = s(wod.blbackport.content.MudDungeonBlocks.mudTiles, 0);
	public IBlockState MUD_TILES_DECAY = s(wod.blbackport.content.MudDungeonBlocks.mudTiles, 1);
	public IBlockState MUD_TILES_CRACKED = s(wod.blbackport.content.MudDungeonBlocks.mudTiles, 2);
	public IBlockState MUD_TILES_CRACKED_DECAY = s(wod.blbackport.content.MudDungeonBlocks.mudTiles, 3);
	public IBlockState MUD_TILES_WATER = s(wod.blbackport.content.MudDungeonBlocks.mudTiles, 3); // 1.12 tiles with a water puddle: no such block here, flowing water flooded the stairs (0.67), cracked decayed tiles instead

	public IBlockState MUD_BRICK_STAIRS = st(thebetweenlands.blocks.BLBlockRegistry.mudBrickStairs);
	public IBlockState MUD_BRICK_STAIRS_DECAY_1 = st(wod.blbackport.content.MudDungeonBlocks.decayStairs[0]);
	public IBlockState MUD_BRICK_STAIRS_DECAY_2 = st(wod.blbackport.content.MudDungeonBlocks.decayStairs[1]);
	public IBlockState MUD_BRICK_STAIRS_DECAY_3 = st(wod.blbackport.content.MudDungeonBlocks.decayStairs[2]);
	public IBlockState MUD_BRICK_STAIRS_DECAY_4 = st(wod.blbackport.content.MudDungeonBlocks.decayStairs[3]);

	public IBlockState MUD_BRICK_SLAB = sl(thebetweenlands.blocks.BLBlockRegistry.mudBrickSlab);
	public IBlockState MUD_BRICK_SLAB_DECAY_1 = sl(wod.blbackport.content.MudDungeonBlocks.decaySlabs[0]);
	public IBlockState MUD_BRICK_SLAB_DECAY_2 = sl(wod.blbackport.content.MudDungeonBlocks.decaySlabs[1]);
	public IBlockState MUD_BRICK_SLAB_DECAY_3 = sl(wod.blbackport.content.MudDungeonBlocks.decaySlabs[2]);
	public IBlockState MUD_BRICK_SLAB_DECAY_4 = sl(wod.blbackport.content.MudDungeonBlocks.decaySlabs[3]);

	public IBlockState MUD_BRICKS = s(thebetweenlands.blocks.BLBlockRegistry.mudBrick);
	public IBlockState MUD_BRICKS_DECAY_1 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 0);
	public IBlockState MUD_BRICKS_DECAY_2 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 1);
	public IBlockState MUD_BRICKS_DECAY_3 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 2);
	public IBlockState MUD_BRICKS_DECAY_4 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 3);
	public IBlockState MUD_BRICKS_CARVED = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 4);
	public IBlockState MUD_BRICKS_CARVED_DECAY_1 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 5);
	public IBlockState MUD_BRICKS_CARVED_DECAY_2 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 6);
	public IBlockState MUD_BRICKS_CARVED_DECAY_3 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 7);
	public IBlockState MUD_BRICKS_CARVED_DECAY_4 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 8);
	public IBlockState MUD_BRICKS_CARVED_EDGE = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 9);
	public IBlockState MUD_BRICKS_CARVED_EDGE_DECAY_1 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 10);
	public IBlockState MUD_BRICKS_CARVED_EDGE_DECAY_2 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 11);
	public IBlockState MUD_BRICKS_CARVED_EDGE_DECAY_3 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 12);
	public IBlockState MUD_BRICKS_CARVED_EDGE_DECAY_4 = s(wod.blbackport.content.MudDungeonBlocks.mudBricksCarved, 13);
	public IBlockState MUD_BRICKS_SPIKE_TRAP = k(wod.blbackport.block.DungeonModelBlocks.mudBrickSpikeTrap, 1, IBlockState.Kind.FACING6);
	public IBlockState MUD_TILES_SPIKE_TRAP = k(wod.blbackport.block.DungeonModelBlocks.mudTilesSpikeTrap, 1, IBlockState.Kind.FACING6);
	
	public IBlockState MUD = s(thebetweenlands.blocks.BLBlockRegistry.mud);
	public IBlockState COMPACTED_MUD = s(wod.blbackport.WoDBetweenlandsBackport.compactedMud);
	public IBlockState COMPACTED_MUD_SLOPE = sl(wod.blbackport.content.MudDungeonBlocks.compactedMudSlab);
	public IBlockState MUD_BRICK_ROOF = st(thebetweenlands.blocks.BLBlockRegistry.mudBrickStairs);
	public IBlockState PUFFSHROOM = s(wod.blbackport.block.Puffshroom.puffshroom, 0); // 1.12 Puffshroom floor trap (0.106; 0.69..0.105 a decayed tile)
	public IBlockState ROTTEN_BARK = s(thebetweenlands.blocks.BLBlockRegistry.rottenWeedwoodBark);

	public IBlockState ROOT = s(thebetweenlands.blocks.BLBlockRegistry.root);

	public IBlockState DUNGEON_DOOR_COMBINATION_EAST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorCombination, 5, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_COMBINATION_WEST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorCombination, 4, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_EAST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunes, 5, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_WEST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunes, 4, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_NORTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunes, 2, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_SOUTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunes, 3, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_MIMIC_EAST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesMimic, 5, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_MIMIC_WEST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesMimic, 4, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_MIMIC_NORTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesMimic, 2, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_MIMIC_SOUTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesMimic, 3, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_CRAWLER_EAST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesCrawler, 5, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_CRAWLER_WEST = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesCrawler, 4, IBlockState.Kind.FACING6);

	public IBlockState DUNGEON_DOOR_CRAWLER_NORTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesCrawler, 2, IBlockState.Kind.FACING6);
	public IBlockState DUNGEON_DOOR_CRAWLER_SOUTH = k(wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesCrawler, 3, IBlockState.Kind.FACING6);

	public IBlockState LOOT_URN_1 = k(wod.blbackport.WoDBetweenlandsBackport.lootUrn, 0, IBlockState.Kind.URN);
	public IBlockState LOOT_URN_2 = k(wod.blbackport.WoDBetweenlandsBackport.lootUrn, 4, IBlockState.Kind.URN);
	public IBlockState LOOT_URN_3 = k(wod.blbackport.WoDBetweenlandsBackport.lootUrn, 8, IBlockState.Kind.URN);

	public IBlockState MUD_BRICKS_ALCOVE_NORTH = h(wod.blbackport.block.DungeonModelBlocks.mudBrickAlcove).facing(EnumFacing.NORTH);
	public IBlockState MUD_BRICKS_ALCOVE_EAST = h(wod.blbackport.block.DungeonModelBlocks.mudBrickAlcove).facing(EnumFacing.EAST);
	public IBlockState MUD_BRICKS_ALCOVE_SOUTH = h(wod.blbackport.block.DungeonModelBlocks.mudBrickAlcove).facing(EnumFacing.SOUTH);
	public IBlockState MUD_BRICKS_ALCOVE_WEST = h(wod.blbackport.block.DungeonModelBlocks.mudBrickAlcove).facing(EnumFacing.WEST);

	public IBlockState MUD_BRICKS_CLIMBABLE_NORTH = h(wod.blbackport.block.DungeonModelBlocks.mudBricksClimbable).facing(EnumFacing.NORTH);
	public IBlockState MUD_BRICKS_CLIMBABLE_EAST = h(wod.blbackport.block.DungeonModelBlocks.mudBricksClimbable).facing(EnumFacing.EAST);
	public IBlockState MUD_BRICKS_CLIMBABLE_SOUTH = h(wod.blbackport.block.DungeonModelBlocks.mudBricksClimbable).facing(EnumFacing.SOUTH);
	public IBlockState MUD_BRICKS_CLIMBABLE_WEST = h(wod.blbackport.block.DungeonModelBlocks.mudBricksClimbable).facing(EnumFacing.WEST);

	public IBlockState MUD_FLOWER_POT_CANDLE_LIT = k(wod.blbackport.block.DungeonModelBlocks.flowerPotCandle, 1, IBlockState.Kind.POT_CANDLE);
	public IBlockState MUD_FLOWER_POT_CANDLE_UNLIT = k(wod.blbackport.block.DungeonModelBlocks.flowerPotCandle, 0, IBlockState.Kind.POT_CANDLE);

	public IBlockState MUD_BRICK_WALL = s(thebetweenlands.blocks.BLBlockRegistry.mudBrickWall);
	public IBlockState ITEM_SHELF = k(thebetweenlands.blocks.BLBlockRegistry.itemShelf, 2, IBlockState.Kind.FACING6);
	public IBlockState WOODEN_SUPPORT_BEAM_ROTTEN_1 = h(wod.blbackport.block.DungeonModelBlocks.supportBeam1);
	public IBlockState WOODEN_SUPPORT_BEAM_ROTTEN_2 = h(wod.blbackport.block.DungeonModelBlocks.supportBeam2);
	public IBlockState WOODEN_SUPPORT_BEAM_ROTTEN_3 = h(wod.blbackport.block.DungeonModelBlocks.supportBeam2);

	public IBlockState LOG_ROTTEN_BARK = s(thebetweenlands.blocks.BLBlockRegistry.rottenWeedwoodBark);
	public IBlockState LOG_ROTTEN_BARK_CARVED_1 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 0);
	public IBlockState LOG_ROTTEN_BARK_CARVED_2 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 1);
	public IBlockState LOG_ROTTEN_BARK_CARVED_3 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 2);
	public IBlockState LOG_ROTTEN_BARK_CARVED_4 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 3);
	public IBlockState LOG_ROTTEN_BARK_CARVED_5 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 4);
	public IBlockState LOG_ROTTEN_BARK_CARVED_6 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 5);
	public IBlockState LOG_ROTTEN_BARK_CARVED_7 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 6);
	public IBlockState LOG_ROTTEN_BARK_CARVED_8 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 7);
	public IBlockState LOG_ROTTEN_BARK_CARVED_9 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 8);
	public IBlockState LOG_ROTTEN_BARK_CARVED_10 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 9);
	public IBlockState LOG_ROTTEN_BARK_CARVED_11 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 10);
	public IBlockState LOG_ROTTEN_BARK_CARVED_12 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 11);
	public IBlockState LOG_ROTTEN_BARK_CARVED_13 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 12);
	public IBlockState LOG_ROTTEN_BARK_CARVED_14 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 13);
	public IBlockState LOG_ROTTEN_BARK_CARVED_15 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 14);
	public IBlockState LOG_ROTTEN_BARK_CARVED_16 = s(wod.blbackport.content.MudDungeonBlocks.rottenBarkCarved, 15);

	public IBlockState ROTTEN_PLANKS = s(wod.blbackport.content.BackportWoods.rotten.planks);
	public IBlockState ROTTEN_PLANK_SLAB_UPPER = sl(wod.blbackport.content.BackportWoods.rotten.slab).half(true);
	public IBlockState ROTTEN_PLANK_SLAB_LOWER = sl(wod.blbackport.content.BackportWoods.rotten.slab);
	//Tower
	public IBlockState BETWEENSTONE = s(thebetweenlands.blocks.BLBlockRegistry.betweenstone);
	
	public IBlockState SMOOTH_BETWEENSTONE = s(thebetweenlands.blocks.BLBlockRegistry.smoothBetweenstone);
	public IBlockState SMOOTH_BETWEENSTONE_STAIRS = st(thebetweenlands.blocks.BLBlockRegistry.smoothBetweenstoneStairs);
	public IBlockState SMOOTH_BETWEENSTONE_SLAB_UPPER = sl(thebetweenlands.blocks.BLBlockRegistry.smoothBetweenstoneSlab).half(true);
	public IBlockState SMOOTH_BETWEENSTONE_SLAB_LOWER = sl(thebetweenlands.blocks.BLBlockRegistry.smoothBetweenstoneSlab);
	
	public IBlockState BETWEENSTONE_BRICKS = s(thebetweenlands.blocks.BLBlockRegistry.betweenstoneBricks);
	public IBlockState BETWEENSTONE_BRICK_STAIRS = st(thebetweenlands.blocks.BLBlockRegistry.betweenstoneBrickStairs);
	public IBlockState BETWEENSTONE_BRICK_SLAB_UPPER = sl(thebetweenlands.blocks.BLBlockRegistry.betweenstoneBrickSlab).half(true);
	public IBlockState BETWEENSTONE_BRICK_SLAB_LOWER = sl(thebetweenlands.blocks.BLBlockRegistry.betweenstoneBrickSlab);
	public IBlockState BETWEENSTONE_PILLAR = s(thebetweenlands.blocks.BLBlockRegistry.betweenstonePillar);
	public IBlockState BETWEENSTONE_TILES = s(thebetweenlands.blocks.BLBlockRegistry.betweenstoneTiles);

	public IBlockState SMOOTH_PITSTONE = s(thebetweenlands.blocks.BLBlockRegistry.smoothPitstone);
	public IBlockState SMOOTH_PITSTONE_STAIRS = st(thebetweenlands.blocks.BLBlockRegistry.smoothPitstoneStairs);
	public IBlockState SMOOTH_PITSTONE_SLAB_UPPER = sl(thebetweenlands.blocks.BLBlockRegistry.smoothPitstoneSlab).half(true);
	public IBlockState SMOOTH_PITSTONE_SLAB_LOWER = sl(thebetweenlands.blocks.BLBlockRegistry.smoothPitstoneSlab);

	public IBlockState PITSTONE_BRICKS = s(thebetweenlands.blocks.BLBlockRegistry.pitstoneBricks);
	public IBlockState PITSTONE_BRICK_STAIRS = st(thebetweenlands.blocks.BLBlockRegistry.pitstoneBrickStairs);
	public IBlockState PITSTONE_BRICK_SLAB_UPPER = sl(thebetweenlands.blocks.BLBlockRegistry.pitstoneBrickSlab).half(true);
	public IBlockState PITSTONE_BRICK_SLAB_LOWER = sl(thebetweenlands.blocks.BLBlockRegistry.pitstoneBrickSlab);
	public IBlockState PITSTONE_PILLAR = s(thebetweenlands.blocks.BLBlockRegistry.pitstonePillar);
	public IBlockState PITSTONE_TILES = s(thebetweenlands.blocks.BLBlockRegistry.pitstoneTiles);

	public IBlockState PITSTONE_CHISELED = s(thebetweenlands.blocks.BLBlockRegistry.chiseledPitstone);
	public IBlockState SCABYST_PITSTONE_DOTTED = s(wod.blbackport.content.BackportStone.scabystPitstoneDotted);
	public IBlockState SCABYST_PITSTONE_HORIZONTAL = s(wod.blbackport.content.BackportStone.scabystPitstoneHorizontal);
	public IBlockState ENERGY_BARRIER_MUD = s(wod.blbackport.block.BeamBlocks.barrier);
	public IBlockState DIAGONAL_ENERGY_BARRIER = IBlockState.AIR; // not ported, unused by the generator
	public IBlockState MUD_TOWER_BEAM_ORIGIN = s(wod.blbackport.block.BeamBlocks.origin);
	public IBlockState MUD_TOWER_BEAM_RELAY = k(wod.blbackport.block.BeamBlocks.relay, 0, IBlockState.Kind.FACING6); // 1.12 default facing DOWN
	public IBlockState MUD_TOWER_BEAM_TUBE = k(wod.blbackport.block.BeamBlocks.tube, 1, IBlockState.Kind.FACING6); // default UP
	public IBlockState MUD_TOWER_BEAM_LENS_SUPPORTS = k(wod.blbackport.block.BeamBlocks.lensSupports, 1, IBlockState.Kind.FACING6);
	public IBlockState BRAZIER_TOP = s(wod.blbackport.block.DungeonModelBlocks.brazier, 1);
	public IBlockState BRAZIER_BOTTOM = s(wod.blbackport.block.DungeonModelBlocks.brazier, 0);
	public IBlockState COMPACTED_MUD_MIRAGE = s(wod.blbackport.content.MudDungeonBlocks.compactedMudMirage);
	public IBlockState COMPACTED_MUD_SLAB = sl(wod.blbackport.content.MudDungeonBlocks.compactedMudSlab);
	public IBlockState GROUND_ITEM = IBlockState.AIR;
	public IBlockState DECAY_PIT_CONTROL = s(wod.blbackport.block.DecayPitBlocks.control);
	public IBlockState DECAY_PIT_HANGING_CHAIN = s(wod.blbackport.block.DecayPitBlocks.hangingChain);
	public IBlockState DECAY_PIT_GROUND_CHAIN = k(wod.blbackport.block.DecayPitBlocks.groundChain, 2, IBlockState.Kind.HORIZONTAL); // S0 W1 N2 E3, default north

	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre
	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK_R_1 = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre
	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK_R_2 = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre
	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK_DIAGONAL = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre
	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK_L_1 = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre
	public IBlockState DECAY_PIT_INVISIBLE_FLOOR_BLOCK_L_2 = s(wod.blbackport.block.DecayPitBlocks.invisibleFloor); // collision from the pit centre

	public final Map<IBlockState, Boolean> STRUCTURE_BLOCKS = new HashMap<IBlockState, Boolean>();

	private final WorldGenSludgeWormDungeon dungeon;
	
	public SludgeWormMazeBlockHelper(WorldGenSludgeWormDungeon dungeon) {
		initStuctureBlockMap();
		this.dungeon = dungeon;
	}

	public IBlockState getMudBricksForLevel(Random rand, int level, int layer) {
		switch (level) {
		case 0:
			if(layer == 1)
				return MUD_BRICKS;
			if(layer == 2)
				return MUD_BRICKS_CARVED;
			if(layer == 3)
				return MUD_BRICKS_CARVED_EDGE;
		case 1:
			if(layer == 1)
				return rand.nextBoolean() ? MUD_BRICKS : MUD_BRICKS_DECAY_1;
			if(layer == 2)
				return MUD_BRICKS_CARVED;
			if(layer == 3)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_EDGE : MUD_BRICKS_CARVED_EDGE_DECAY_1;
		case 2:
			if(layer == 1)
				return rand.nextBoolean() ? MUD_BRICKS_DECAY_1 : MUD_BRICKS_DECAY_2;
			if(layer == 2)
				return MUD_BRICKS_CARVED;
			if(layer == 3)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_EDGE_DECAY_1 : MUD_BRICKS_CARVED_EDGE_DECAY_2;
		case 3:
			if(layer == 1)
				return rand.nextBoolean() ? MUD_BRICKS_DECAY_2 : MUD_BRICKS_DECAY_3;
			if(layer == 2)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED : MUD_BRICKS_CARVED_DECAY_1;
			if(layer == 3)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_EDGE_DECAY_2 : MUD_BRICKS_CARVED_EDGE_DECAY_3;
		case 4:
			if(layer == 1)
				return rand.nextBoolean() ? MUD_BRICKS_DECAY_3 : MUD_BRICKS_DECAY_4;
			if(layer == 2)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_DECAY_1 : MUD_BRICKS_CARVED_DECAY_2;
			if(layer == 3)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_EDGE_DECAY_3 :MUD_BRICKS_CARVED_EDGE_DECAY_4;
		case 5:
			if(layer == 1)
				return MUD_BRICKS_DECAY_4;
			if(layer == 2)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_DECAY_1 : rand.nextBoolean() ? MUD_BRICKS_CARVED_DECAY_2 : MUD_BRICKS_CARVED_DECAY_3;
			if(layer == 3)
				return MUD_BRICKS_CARVED_EDGE_DECAY_4;
		case 6:
			if(layer == 1)
				return MUD_BRICKS_DECAY_4;
			if(layer == 2)
				return rand.nextBoolean() ? MUD_BRICKS_CARVED_DECAY_2 : rand.nextBoolean() ? MUD_BRICKS_CARVED_DECAY_3 : MUD_BRICKS_CARVED_DECAY_4;
			if(layer == 3)
				return MUD_BRICKS_CARVED_EDGE_DECAY_4;
		case 7:
			if(layer == 1)
				return MUD_BRICKS_DECAY_4;
			if(layer == 2)
				return MUD_BRICKS_CARVED_DECAY_4;
			if(layer == 3)
				return MUD_BRICKS_CARVED_EDGE_DECAY_4;
		}
		return MUD_BRICKS;
	}

	public IBlockState getMudSlabsForLevel(Random rand, int level, EnumBlockHalfBL half) {
		IBlockState state = MUD_BRICK_SLAB;
		switch (level) {
		case 0:
			state = MUD_BRICK_SLAB;
			break;
		case 1:
			state = rand.nextBoolean() ? MUD_BRICK_SLAB : MUD_BRICK_SLAB_DECAY_1;
			break;
		case 2:
			state = MUD_BRICK_SLAB_DECAY_1;
			break;
		case 3:
			state = rand.nextBoolean() ? MUD_BRICK_SLAB_DECAY_1 : MUD_BRICK_SLAB_DECAY_2;
			break;
		case 4:
			state =  MUD_BRICK_SLAB_DECAY_2;
			break;
		case 5:
			state = rand.nextBoolean() ? MUD_BRICK_SLAB_DECAY_2 : MUD_BRICK_SLAB_DECAY_3;
			break;
		case 6:
		case 7:
			state = MUD_BRICK_SLAB_DECAY_3;
			break;
		}
		return state.half(half);
	}

	public IBlockState getPillarsForLevel(Random rand, int level, int layer) {
		switch (level) {
		case 0:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP;
		case 1:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_1;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_1;
		case 2:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_2;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_2;
		case 3:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_3;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR_DECAY_1;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_3;
		case 4:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_4;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR_DECAY_2;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_4;
		case 5:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_FULL;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR_DECAY_3;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_4;
		case 6:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_FULL;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR_DECAY_4;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_FULL;
		case 7:
			if(layer == 1)
				return WORM_DUNGEON_PILLAR_DECAY_FULL;
			if(layer == 2)
				return WORM_DUNGEON_PILLAR_DECAY_4;
			if(layer == 3)
				return WORM_DUNGEON_PILLAR_TOP_DECAY_FULL;
		}
		return WORM_DUNGEON_PILLAR;
	}

	public IBlockState getTilesForLevel(Random rand, int level) {
		int type = rand.nextInt(8);
		switch (level) {
		case 0:
			if(type == 0)
				return MUD_TILES_CRACKED;
			else
				return MUD_TILES;
		case 1:
			if(type == 0 || type == 1)
				return MUD_TILES_CRACKED;
			if(type == 2)
				return MUD_TILES_DECAY;
			else
				return MUD_TILES;
		case 2:
			if(type == 0 || type == 1)
				return MUD_TILES_DECAY;
			if(type == 2)
				return MUD_TILES_CRACKED_DECAY;
			else
				return MUD_TILES;
		case 3:
			if(type == 0 || type == 1)
				return MUD_TILES_DECAY;
			if(type == 2 || type == 3)
				return MUD_TILES_CRACKED_DECAY;
			if(type == 4)
				return MUD_TILES_CRACKED;
			else
				return MUD_TILES;
		case 4:
			if(type == 0 || type == 1 || type == 2)
				return MUD_TILES_DECAY;
			if(type == 3 || type == 4)
				return MUD_TILES_CRACKED;
			if(type == 5)
				return MUD_TILES_CRACKED_DECAY;
			else
				return MUD_TILES;
		case 5:
			if(type == 0 || type == 1 || type == 2)
				return MUD_TILES_DECAY;
			if(type == 3 || type == 4)
				return MUD_TILES_CRACKED_DECAY;
			if(type == 5)
				return MUD_TILES_CRACKED;
			else
				return MUD_TILES;
		case 6:
			if(type == 0 || type == 1)
				return MUD_TILES_CRACKED_DECAY;
			if(type == 3)
				return MUD_TILES_CRACKED;
			else
				return MUD_TILES_DECAY;
		case 7:
			return MUD_BRICKS;
		}
		return MUD_BRICKS;
	}

	public IBlockState getStairsForLevel(Random rand, int level, EnumFacing facing, EnumHalf half) {
		IBlockState state = MUD_BRICK_STAIRS;
		int type = rand.nextInt(3);
		switch (level) {
		case 0:
			state = MUD_BRICK_STAIRS;
			break;
		case 1:
			if(type == 0 || type == 1)
				state = MUD_BRICK_STAIRS;
			if(type == 2)
				state = MUD_BRICK_STAIRS_DECAY_1;
			break;
		case 2:
			if(type == 0)
				state = MUD_BRICK_STAIRS;
			if(type == 1)
				state = MUD_BRICK_STAIRS_DECAY_1;
			if(type == 2)
				state = MUD_BRICK_STAIRS_DECAY_2;
			break;
		case 3:
			if(type == 0 || type == 1)
				state = MUD_BRICK_STAIRS_DECAY_1;
			if(type == 2)
				state = MUD_BRICK_STAIRS_DECAY_2;
			break;
		case 4:
			if(type == 0)
				state = MUD_BRICK_STAIRS_DECAY_1;
			if(type == 1)
				state = MUD_BRICK_STAIRS_DECAY_2;
			if(type == 2)
				state = MUD_BRICK_STAIRS_DECAY_3;
			break;
		case 5:
			if(type == 0 || type == 1)
				state = MUD_BRICK_STAIRS_DECAY_2;
			if(type == 2)
				state = MUD_BRICK_STAIRS_DECAY_3;
			break;
		case 6:
		case 7:
			state = MUD_BRICK_STAIRS_DECAY_3;
			break;
		}
		return state.facing(facing).half(half);
	}

	public IBlockState getRandomBeam(EnumFacing facing, Random rand, int level, int count, boolean randomiseLine) {
		IBlockState state = LOG_ROTTEN_BARK_CARVED_1;
		if(randomiseLine)
			count = rand.nextInt(6); // overrides fixed ends and middles with a random choice for multi-placed blocks

		if (count == 1 || count == 3) {
			int endType = rand.nextInt(6);
			switch (endType) {
			case 0:
				state = LOG_ROTTEN_BARK_CARVED_11;
				break;
			case 1:
				state = LOG_ROTTEN_BARK_CARVED_12;
				break;
			case 2:
				state = LOG_ROTTEN_BARK_CARVED_13;
				break;
			case 3:
				state = LOG_ROTTEN_BARK_CARVED_14;
				break;
			case 4:
				state = LOG_ROTTEN_BARK_CARVED_15;
				break;
			case 5:
				state = LOG_ROTTEN_BARK_CARVED_16;
				break;
			}
		} else {
			int midType = rand.nextInt(10);
			switch (midType) {
			case 0:
				state = LOG_ROTTEN_BARK_CARVED_1;
				break;
			case 1:
				state = LOG_ROTTEN_BARK_CARVED_2;
				break;
			case 2:
				state = LOG_ROTTEN_BARK_CARVED_3;
				break;
			case 3:
				state = LOG_ROTTEN_BARK_CARVED_4;
				break;
			case 4:
				state = LOG_ROTTEN_BARK_CARVED_5;
				break;
			case 5:
				state = LOG_ROTTEN_BARK_CARVED_6;
				break;
			case 6:
				state = LOG_ROTTEN_BARK_CARVED_7;
				break;
			case 7:
				state = LOG_ROTTEN_BARK_CARVED_8;
				break;
			case 8:
				state = LOG_ROTTEN_BARK_CARVED_9;
				break;
			case 9:
				state = LOG_ROTTEN_BARK_CARVED_10;
				break;
			}
		}
		return state.facing(facing);
	}

	public IBlockState getRandomSupportBeam(EnumFacing facing, boolean isTop, Random rand) {
		IBlockState state = WOODEN_SUPPORT_BEAM_ROTTEN_1;
		int type = rand.nextInt(3);
		if(type == 0)
			state = WOODEN_SUPPORT_BEAM_ROTTEN_1;
		if(type == 1)
			state = WOODEN_SUPPORT_BEAM_ROTTEN_2;
		if(type == 2)
			state = WOODEN_SUPPORT_BEAM_ROTTEN_3;
		return state.facing(facing).top(isTop);
	}

	public IBlockState getRandomLitCandle(Random rand) {
		//return rand.nextBoolean() ? MUD_FLOWER_POT_CANDLE_UNLIT : MUD_FLOWER_POT_CANDLE_LIT;
		return MUD_FLOWER_POT_CANDLE_UNLIT; // lighting updates kill atm
	}

	public IBlockState getRandomMushroom(Random rand) {
		int type = rand.nextInt(30);
		if (type < 10)
			return FLAT_HEAD_MUSHROOM;
		else if (type < 20)
			return BLACK_HAT_MUSHROOM;
		else
			return ROTBULB;
	}

	public IBlockState getRandomFloorPlant(Random rand) {
		return rand.nextBoolean() ? TALL_SLUDGECREEP : PALE_GRASS;
	}

	public IBlockState getRandomHangingPlant(Random rand) {
		return rand.nextBoolean() ? CRYPTWEED : STRING_ROOTS;
	}

	public IBlockState getRandomEdgePlant(Random rand, EnumFacing facing) {
		int type = rand.nextInt(3); //expand for more types
		switch (type) {
		case 0:
			return EDGE_SHROOM.facing(facing);
		case 1:
			return EDGE_MOSS.facing(facing);
		case 2:
			return EDGE_LEAF.facing(facing);
		}
		return EDGE_SHROOM.facing(facing);
	}

	public IBlockState getMudTilesWater(Random rand) {
		int randDirection = rand.nextInt(4);
		IBlockState state = MUD_TILES_WATER;
		switch (randDirection) {
		case 0:
			state = MUD_TILES_WATER.facing(EnumFacing.NORTH);
			break;
		case 1:
			state = MUD_TILES_WATER.facing(EnumFacing.SOUTH);
			break;
		case 2:
			state = MUD_TILES_WATER.facing(EnumFacing.WEST);
			break;
		case 3:
			state = MUD_TILES_WATER.facing(EnumFacing.EAST);
			break;
		}
		return state;
	}

	public void setRandomRoot(World world, BlockPos pos, Random rand) {
			if (!isSolidStructureBlock(W.get(world, pos)) && W.get(world, pos.down()).getBlock() == wod.blbackport.content.MudDungeonBlocks.mudTiles) {
				int rnd = rand.nextInt(32);
				if (rnd < 8) {
					this.dungeon.setBlockAndNotifyAdequately(world, pos, ROOT);
				} else if (rnd < 16) {
					this.dungeon.setBlockAndNotifyAdequately(world, pos, ROOT);
					if (W.isAir(world, pos.up(1)))
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(1), ROOT);
				} else if (rnd < 24) {
					this.dungeon.setBlockAndNotifyAdequately(world, pos, ROOT);
					if (W.isAir(world, pos.up(1)) && W.isAir(world, pos.up(2))) {
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(1), ROOT);
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(2), ROOT);
					}
				} else {
					this.dungeon.setBlockAndNotifyAdequately(world, pos, ROOT);
					if (W.isAir(world, pos.up(1)) && W.isAir(world, pos.up(2)) && W.isAir(world, pos.up(3))) {
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(1), ROOT);
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(2), ROOT);
						this.dungeon.setBlockAndNotifyAdequately(world, pos.up(3), ROOT);
					}
				}
			}
	}

	public IBlockState getRandomLootUrn(Random rand, EnumFacing facing) {
		int type = rand.nextInt(3);
		switch (type) {
		case 0:
			return LOOT_URN_1.facing(facing);
		case 1:
			return LOOT_URN_2.facing(facing);
		case 2:
			return LOOT_URN_3.facing(facing);
		}
		return LOOT_URN_1.facing(facing);
	}

	public void setGreatSword(World world, Random rand, BlockPos pos) {
		// 1.12: the ancient greatsword on a ground item block; not ported (removed at the author request in 0.83)
	}
	
	/** 1.12 lays the battle axe on the floor of the Barrishee lair; here (the author asked, 0.82) it goes into the lair chest next to it. */
	public void setBattleAxe(World world, Random rand, BlockPos pos) {
		net.minecraft.item.ItemStack axe = new net.minecraft.item.ItemStack(wod.blbackport.WoDBetweenlandsBackport.ancientBattleAxe);
		for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 1; dy++) {
			net.minecraft.tileentity.TileEntity te = world.getTileEntity(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
			if (!(te instanceof net.minecraft.inventory.IInventory)) continue;
			net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) te;
			java.util.List<Integer> free = new java.util.ArrayList<Integer>();
			for (int i = 0; i < inv.getSizeInventory(); i++) if (inv.getStackInSlot(i) == null) free.add(i);
			if (free.isEmpty()) continue;
			inv.setInventorySlotContents(free.get(rand.nextInt(free.size())), axe);
			cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Worm Dungeon: %s in the chest at %d %d %d", axe.getDisplayName(), pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
			return;
		}
		groundItem(world, pos, axe);
	}

	/** 1.12 puts these on a ground item block (TileEntityGroundItem); here an item lying there that never despawns. */
	private void groundItem(World world, BlockPos pos, net.minecraft.item.ItemStack stack) {
		net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(world, pos.getX() + 0.5D, pos.getY() + 0.1D, pos.getZ() + 0.5D, stack);
		item.motionX = item.motionY = item.motionZ = 0;
		item.age = -32768; // age: never despawns
		world.spawnEntityInWorld(item);
		cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Worm Dungeon: %s at %s", stack.getDisplayName(), pos);
	}

	public void placeArmourStandLoot(World world, BlockPos pos, EnumFacing facing, Random rand) {
		// 1.12: armour stand with ancient armour (no armour stands in 1.7.10); here the reward block of the config
		IBlockState reward = cryptReward();
		this.dungeon.setBlockAndNotifyAdequately(world, pos, reward);
		cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Worm Dungeon crypt reward %s at %s", reward, pos);
		// stage 8 (author): a small weedwood chest with the Predator Bow (only the bow) on the reward block
		if (wod.blbackport.WoDBetweenlandsBackport.predatorBow != null) {
			BlockPos c = pos.up();
			int meta = facing == EnumFacing.NORTH ? 2 : facing == EnumFacing.SOUTH ? 3 : facing == EnumFacing.WEST ? 4 : 5;
			world.setBlock(c.getX(), c.getY(), c.getZ(), thebetweenlands.blocks.BLBlockRegistry.weedwoodChest, meta, 2);
			net.minecraft.tileentity.TileEntity te = world.getTileEntity(c.getX(), c.getY(), c.getZ());
			if (te instanceof net.minecraft.inventory.IInventory) {
				((net.minecraft.inventory.IInventory) te).setInventorySlotContents(13, new net.minecraft.item.ItemStack(wod.blbackport.WoDBetweenlandsBackport.predatorBow));
				cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Sludge Worm Dungeon: Predator Bow in the chest at %s", c);
			} else {
				groundItem(world, c, new net.minecraft.item.ItemStack(wod.blbackport.WoDBetweenlandsBackport.predatorBow));
			}
		}
	}

	/** Config "Sludge Worm Dungeon Crypt Reward Block" ("modid:name" or "modid:name:meta"), else the valonite block. */
	private static String rewardKey;
	private static IBlockState rewardState;

	public static IBlockState cryptReward() {
		String s = wod.blbackport.world.BackportDecorator.cryptRewardBlock;
		if (rewardState != null && (s == null ? "" : s).equals(rewardKey)) return rewardState;
		rewardKey = s == null ? "" : s;
		return rewardState = resolveReward(s);
	}

	private static IBlockState resolveReward(String s) {
		if (s != null && !s.isEmpty()) {
			int meta = 0;
			String name = s;
			int c = s.lastIndexOf(':');
			if (c > 0 && s.indexOf(':') != c) {
				try { meta = Integer.parseInt(s.substring(c + 1)); name = s.substring(0, c); } catch (NumberFormatException e) { }
			}
			Object b = Block.blockRegistry.getObject(name); // blockRegistry.getObject
			if (b instanceof Block && b != net.minecraft.init.Blocks.air) return IBlockState.of((Block) b, meta);
			cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Crypt reward block %s not found, using the valonite block", s);
		}
		return IBlockState.of(thebetweenlands.blocks.BLBlockRegistry.valoniteBlock);
	}

	/// TOWER STUFF

	// TODO improve for more types
	public IBlockState getStairsForTowerLevel(Random rand, int level, EnumFacing facing, EnumHalf half, boolean bricks) {
		IBlockState state = SMOOTH_PITSTONE_STAIRS;
		if(bricks)
			state = PITSTONE_BRICK_STAIRS;
		return state.facing(facing).half(half);
	}
	
	public IBlockState getEnergyBarrier(boolean flipped) {
		return DIAGONAL_ENERGY_BARRIER.flipped(flipped);
	}

	public boolean isSolidStructureBlock(IBlockState state) {
		return STRUCTURE_BLOCKS.get(state) != null;
	}

	private void initStuctureBlockMap() {
		if (STRUCTURE_BLOCKS.isEmpty()) {
			STRUCTURE_BLOCKS.put(COMPACTED_MUD, true);
			STRUCTURE_BLOCKS.put(ROTTEN_BARK, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_SLAB, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_SLAB_DECAY_1, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_SLAB_DECAY_2, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_SLAB_DECAY_3, true);
			STRUCTURE_BLOCKS.put(COMPACTED_MUD, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_DECAY_1, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_DECAY_2, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_DECAY_3, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_DECAY_4, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_DECAY_1, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_DECAY_2, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_DECAY_3, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_DECAY_4, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_EDGE, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_EDGE_DECAY_1, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_EDGE_DECAY_2, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_EDGE_DECAY_3, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CARVED_EDGE_DECAY_4, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_STAIRS, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_STAIRS_DECAY_1, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_STAIRS_DECAY_2, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_STAIRS_DECAY_3, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP_DECAY_1, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP_DECAY_2, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP_DECAY_3, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP_DECAY_4, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_TOP_DECAY_FULL, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_DECAY_1, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_DECAY_2, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_DECAY_3, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_DECAY_4, true);
			STRUCTURE_BLOCKS.put(WORM_DUNGEON_PILLAR_DECAY_FULL, true);
			STRUCTURE_BLOCKS.put(MUD_TILES, true);
			STRUCTURE_BLOCKS.put(MUD_TILES_DECAY, true);
			STRUCTURE_BLOCKS.put(MUD_TILES_CRACKED, true);
			STRUCTURE_BLOCKS.put(MUD_TILES_CRACKED_DECAY, true);
			STRUCTURE_BLOCKS.put(ROOT, true);
			STRUCTURE_BLOCKS.put(DUNGEON_DOOR_COMBINATION_EAST, true);
			STRUCTURE_BLOCKS.put(DUNGEON_DOOR_COMBINATION_WEST, true);
			STRUCTURE_BLOCKS.put(DUNGEON_DOOR_EAST, true);
			STRUCTURE_BLOCKS.put(DUNGEON_DOOR_WEST, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_ALCOVE_NORTH, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_ALCOVE_EAST, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_ALCOVE_SOUTH, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_ALCOVE_WEST, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CLIMBABLE_NORTH, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CLIMBABLE_EAST, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CLIMBABLE_SOUTH, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_CLIMBABLE_WEST, true);
			STRUCTURE_BLOCKS.put(MUD_FLOWER_POT_CANDLE_LIT, true);
			STRUCTURE_BLOCKS.put(MUD_FLOWER_POT_CANDLE_UNLIT, true);
			STRUCTURE_BLOCKS.put(LOOT_URN_1, true);
			STRUCTURE_BLOCKS.put(LOOT_URN_2, true);
			STRUCTURE_BLOCKS.put(LOOT_URN_3, true);
			STRUCTURE_BLOCKS.put(MUD_BRICK_WALL, true);
			STRUCTURE_BLOCKS.put(ITEM_SHELF, true);
			STRUCTURE_BLOCKS.put(WOODEN_SUPPORT_BEAM_ROTTEN_1, true);
			STRUCTURE_BLOCKS.put(WOODEN_SUPPORT_BEAM_ROTTEN_2, true);
			STRUCTURE_BLOCKS.put(WOODEN_SUPPORT_BEAM_ROTTEN_3, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_1, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_2, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_3, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_4, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_5, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_6, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_7, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_8, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_9, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_10, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_11, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_12, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_13, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_14, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_15, true);
			STRUCTURE_BLOCKS.put(LOG_ROTTEN_BARK_CARVED_16, true);
			STRUCTURE_BLOCKS.put(CHEST, true);
			STRUCTURE_BLOCKS.put(MUD_BRICKS_SPIKE_TRAP, true);
			STRUCTURE_BLOCKS.put(MUD_TILES_SPIKE_TRAP, true);
		}
	}


}