package wod.blbackport.world;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.util.MathHelper;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import thebetweenlands.world.biomes.base.BiomeGenBaseBetweenlands;
import thebetweenlands.world.biomes.spawning.MobSpawnHandler;
import thebetweenlands.world.biomes.spawning.spawners.CaveSpawnEntry;
import wod.blbackport.entity.EntityBoulderSprite;
import wod.blbackport.entity.EntityEmberlingShaman;
import wod.blbackport.entity.ISpawnLogged;

/**
 * Natural spawns through the Betweenlands 1.7.10 spawner (MobSpawnHandler + BLSpawnEntry lists of every
 * BiomeGenBaseBetweenlands), not through vanilla biome lists, so JustAnotherSpawner does not manage them.
 * CaveSpawnEntry: weight 0 at y >= 70, below that baseWeight / (2 * y/70 + 1), i.e. more common deeper down.
 * For comparison, cave weights in Swamplands: Swamp Hag 140, Chiromaw 40, Angler 35, Wight 18, Giant Toad 8.
 * Emberling Shaman: same cave entry as the Wight (weight 18, check radius 64, no interval). Not in 1.12 natural
 * spawning (only the beam puzzle of the Sludge Worm dungeon), added here for caves.
 * Boulder Sprite: as in 1.12, BetweenstoneCaveSpawnEntry weight 60, check radius 16, hostile, in every Betweenlands
 * biome (1.12 lists it in all of them); only in the betweenstone layer (y 35..69). 1.12 also limits the check to
 * 8 blocks vertically (setSpawnCheckRangeY), the 1.7.10 spawner has no such setting.
 */
public final class BLSpawns {

    private static int shamanWeight = 18;
    private static double shamanCheckRadius = 64.0D;
    private static int shamanInterval = 0;
    private static int spriteWeight = 60;
    private static double spriteCheckRadius = 16.0D;
    private static int bubblerInterval = 300;
    private static int stalkerInterval = 3000, stalkerRadius = 48, coracleInterval = 6000, coracleRadius = 128;
    private static int bubblerWeight = 150, rootSpriteWeight = 70, anadiaWeight = 60, olmWeight = 30, caveFishWeight = 30, urchinWeight = 30, rockSnotWeight = 30, jellyfishWeight = 30, caveJellyfishWeight = 25, greeblingWeight = 20, coracleWeight = 5, shamblerWeight = 30;
    /** Stalker weights per biome as 3.9.6: Swamplands 20, Coarse Islands (and Raised Isles) 15, Deep Waters 12, Marsh 10, Patchy Islands 13, Sludge Plains 13. */
    private static boolean stalkers = true;
    private static int stalkerExtraHeight = 10;
    private static boolean swarms = true;
    private static int smollSludgeWeight = 48, wildEmberlingWeight = 20, chiromawRiderWeight = 20, wildEmberlingCaveWeight = 8;
    private static float stalkerExtraWeight = 0.5F;

    private BLSpawns() {
    }

    public static boolean fixSpawnArea = true;
    public static boolean chunkGenWorldLimit = false;
    public static boolean bloodSkySpawns = true;
    public static double critterWeightMult = 1.5D, critterIntervalMult = 0.5D;

    public static void loadConfig(Configuration config) {
        String c = "spawning";
        fixSpawnArea = config.getBoolean("Fix Spawn Area", c, true,
                "The Betweenlands spawner of 1.7.10 spawns mobs only in two strips of chunks on the +X and +Z sides of the player "
                        + "(a bug in its rim test). true = every chunk within 4 of the player but the 3x3 around him, like 1.12. With 72 "
                        + "chunks instead of 32 the per-area cap grows by the same factor, so the Betweenlands config "
                        + "\"Max. entities per loaded area\" is set to 45 (was 100): the cap stays about 100.");
        chunkGenWorldLimit = config.getBoolean("Chunk Generation Spawns Respect World Limit", c, false,
                "The Betweenlands spawns mobs into every new chunk (64 runs) and did not check \"Max. entities per world\" "
                        + "(Betweenlands config) there, so flying over new land filled the loaded area with thousands of mobs. "
                        + "true = no mobs are spawned into new chunks while the world already has that many living entities.");
        critterWeightMult = config.get(c, "Critter Weight Multiplier", 1.5D,
                "Multiplies the spawn weight of the small Betweenlands animals (Dragonfly, Mire Snail, Silt Crab, Frog, Gecko). 1 = as in the mod.",
                0.0D, 10.0D).getDouble(1.5D);
        critterIntervalMult = config.get(c, "Critter Interval Multiplier", 0.5D,
                "Multiplies their spawning interval (ticks between two spawns of a biome entry). 1 = as in the mod.", 0.0D, 10.0D).getDouble(0.5D);
        shamanWeight = config.get(c, "Emberling Shaman Cave Weight", 18,
                "Weight of the Emberling Shaman in the Betweenlands cave spawner (0 = off). Other cave mobs: Swamp Hag 140, "
                        + "Chiromaw 40, Angler 35, Wight 18, Giant Toad 8.", 0, 1000).getInt(18);
        shamanCheckRadius = config.get(c, "Emberling Shaman Check Radius", 64.0D,
                "No new Emberling Shaman if another one is closer than this (blocks).", 0.0D, 256.0D).getDouble(64.0D);
        shamanInterval = config.get(c, "Emberling Shaman Spawning Interval", 0,
                "Minimum ticks between two Emberling Shaman spawns of the same biome entry (Betweenlands spawner timer).",
                0, 72000).getInt(0);
        spriteWeight = config.get(c, "Boulder Sprite Cave Weight", 60,
                "Weight of the Boulder Sprite in the Betweenlands cave spawner, constant in the betweenstone layer (y 35..69), "
                        + "0 = off. 1.12 value: 60.", 0, 1000).getInt(60);
        spriteCheckRadius = config.get(c, "Boulder Sprite Check Radius", 16.0D,
                "No new Boulder Sprite if another one is closer than this (blocks). 1.12 value: 16.", 0.0D, 256.0D).getDouble(16.0D);
        bloodSkySpawns = config.getBoolean("Blood Sky Spawns 1.12", c, true,
                "The Blood Sky spawns as in 1.12: surface spawns (1.7.10: anywhere) of Fireflies (weight 280, groups of 1..4, check radius 16; "
                        + "1.7.10: 150, radius 32), Swamp Hags (250, movement speed 0.32; 1.7.10: 175) and Peat Mummies (65, radius 20, speed +0.075).");
        loadSurfaceConfig(config, c);
    }

    private static void loadSurfaceConfig(Configuration config, String c) {
        bubblerWeight = config.get(c, "Bubbler Crab Weight", 150,
                "Weight of the Bubbler Crab in the Swamplands surface spawner, only on silt, mud and coarse swamp dirt (0 = off; 1.12 only on silt). 1.12: 50, group 2-8, "
                        + "check radius 32, interval 1000 ticks; raised to 150 (author: too few crabs).", 0, 1000).getInt(150);
        bubblerInterval = config.get(c, "Bubbler Crab Spawning Interval", 300,
                "Minimum ticks between two Bubbler Crab group spawns of one biome entry. 1.12: 1000; 300 (author: too few crabs).",
                0, 72000).getInt(300);
        rootSpriteWeight = config.get(c, "Root Sprite Weight", 70,
                "Weight of the Root Sprite in the Coarse Islands surface spawner, only on giant roots (0 = off). 1.12: 70, "
                        + "group 1-3, check radius 32, interval 200 ticks.", 0, 1000).getInt(70);
        anadiaWeight = config.get(c, "Anadia Weight", 60,
                "Weight of the Anadia (fish) in swamp water of Coarse Islands, Deep Waters and Patchy Islands (0 = off). "
                        + "1.12: 60, group 1-5.", 0, 1000).getInt(60);
        olmWeight = config.get(c, "Olm Cave Weight", 30,
                "Weight of the Olm in the cave spawner, in deep cave swamp water (y <= 20), every Betweenlands biome (0 = off). "
                        + "1.12: 30, group 3-5 (Deep Waters 2-4).", 0, 1000).getInt(30);
        caveFishWeight = config.get(c, "Cave Fish Cave Weight", 30,
                "Weight of the Cave Fish (schools with a glowing leader) in the cave spawner, deep cave swamp water (y <= 20), "
                        + "every Betweenlands biome (0 = off). 1.12: 30, group 1-3. The 1.7.10 Blind Cave Fish stays.", 0, 1000).getInt(30);
        urchinWeight = config.get(c, "Freshwater Urchin Weight", 30,
                "Weight of the Freshwater Urchin on water floors (swamp water over dirt, mud or peat) of every Betweenlands biome but Marsh and "
                        + "Sludge Plains (0 = off). 1.12: 30, group 1-3, Deep Waters only.",
                0, 1000).getInt(30);
        rockSnotWeight = config.get(c, "Rock Snot Weight", 20,
                "Weight of the Rock Snot on the floor of Deep Waters (in swamp water over grass, dirt, mud, silt or cragrock; 0 = off). "
                        + "1.12: 20, hostile, single.", 0, 1000).getInt(20);
        greeblingWeight = config.get(c, "Greebling Weight", 20,
                "Weight of the Greebling (sits on a ledge and plays music) in Swamplands, Coarse Islands, Marsh, Patchy Islands "
                        + "(0 = off). 1.12: 20, group 1-3, check radius 64, interval 24000 (also Raised Isles, not in 1.7.10).", 0, 1000).getInt(20);
        coracleWeight = config.get(c, "Greebling Coracle Weight", 5,
                "Weight of the Greebling Coracle on the water of Deep Waters (0 = off). 1.12: 5, single, interval 2000.", 0, 1000).getInt(5);
        shamblerWeight = config.get(c, "Shambler Weight", 30,
                "Weight of the Shambler (hostile, catches with its tongue) on the surface of Swamplands and Patchy Islands (0 = off). 1.12: 30.", 0, 1000).getInt(30);
        stalkers = config.get(c, "Stalkers", true,
                "Stalkers in the pitstone caves (below y 34) of all Betweenlands biomes, 3.9.6 weights: Swamplands 20, Coarse Islands 15, Deep Waters 12, "
                        + "Marsh 10, Patchy Islands 13, Sludge Plains 13; check radius 64, interval 6000.").getBoolean(true);
        // WoD (merge step 2): were hard-coded (3.9.6 values 6000 / 64; coracle 2000, no radius)
        stalkerInterval = config.get(c, "Stalker Spawning Interval", 3000,
                "Ticks between Stalker spawns per area (3.9.6: 6000).", 1, 72000).getInt(3000);
        stalkerRadius = config.get(c, "Stalker Check Radius", 48,
                "No new Stalker within this many blocks of another (3.9.6: 64).", 1, 256).getInt(48);
        coracleInterval = config.get(c, "Greebling Coracle Spawning Interval", 6000,
                "Ticks between Greebling Coracle spawns per area (1.12: 2000).", 1, 72000).getInt(6000);
        coracleRadius = config.get(c, "Greebling Coracle Check Radius", 128,
                "No new Greebling Coracle within this many blocks of another (1.12: none).", 1, 256).getInt(128);
        stalkerExtraHeight = config.get(c, "Stalker Betweenstone Height", 10,
                "Stalkers also spawn this many blocks above the pitstone layer (betweenstone caves, y 34 up to 34 + this; 0 = pitstone only as in 3.9.6).", 0, 36).getInt(10);
        stalkerExtraWeight = (float) config.get(c, "Stalker Betweenstone Weight Factor", 0.5D,
                "Stalker weight in that betweenstone band, relative to the pitstone weight of the biome.", 0.0D, 1.0D).getDouble(0.5D);
        swarms = config.get(c, "Swarms", true,
                "Swarms (Infestation) in the caves (below y 70) of all Betweenlands biomes, constant 3.9.6 weights: Swamplands 65, Coarse Islands 60, Deep Waters 60, "
                        + "Marsh 60, Patchy Islands 50, Sludge Plains 65; check radius 32.").getBoolean(true);
        smollSludgeWeight = config.get(c, "Smol Sludge Weight", 48,
                "Weight of the Smol Sludge on the surface of Sludge Plains (0 = off). 3.9.6: 48, group 1-3, group radius 4.", 0, 1000).getInt(48);
        wildEmberlingWeight = config.get(c, "Wild Emberling Weight", 20,
                "Weight of the Wild Emberling on the surface of Patchy Islands (0 = off). 3.9.6: 20, single, check radius 32, only on top of Hearthgrove logs (dropped in 0.42).", 0, 1000).getInt(20);
        wildEmberlingCaveWeight = config.get(c, "Wild Emberling Cave Weight", 8,
                "0.138 (author, not in 3.9.6): weight of the Wild Emberling in the caves (below y 70) of all Betweenlands biomes, single, check radius 48, interval 2400 (0 = off).", 0, 1000).getInt(8);
        chiromawRiderWeight = config.get(c, "Chiromaw Greebling Rider Weight", 20,
                "Weight of the Chiromaw Greebling Rider in the sky (from y 110) of all Betweenlands biomes (0 = off). 3.9.6: 20, group 1-3, check radius 64, interval 600.", 0, 1000).getInt(20);
        jellyfishWeight = config.get(c, "Jellyfish Weight", 30,
                "Weight of the Jellyfish in the swamp water of Deep Waters (0 = off). 1.12: 30, group 1-3.", 0, 1000).getInt(30);
        caveJellyfishWeight = config.get(c, "Cave Jellyfish Weight", 25,
                "Weight of the Cave Jellyfish in cave swamp water under Deep Waters (0 = off). 1.12: 25, group 1-3, check radius 32.", 0, 1000).getInt(25);
    }

    public static void addSpawns() {
        int biomes = 0;
        int critters = 0;
        int bloodSky = 0;
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) { // getBiomeGenArray
            if (!(biome instanceof BiomeGenBaseBetweenlands)) continue;
            if (BiomeClearings.isSwamplandsClearing(biome)) continue; // 3.9.6: no spawn entries of its own
            if (shamanWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new CaveSpawnEntry(EntityEmberlingShaman.class, (short) shamanWeight)
                        .setHostile(true).setGroupSize(1, 1).setSpawnCheckRadius(shamanCheckRadius).setSpawningInterval(shamanInterval));
            }
            if (spriteWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new BetweenstoneCaveSpawnEntry(EntityBoulderSprite.class, (short) spriteWeight)
                        .setHostile(true).setSpawnCheckRadius(spriteCheckRadius));
            }
            // stage 2A, 1.12 surface spawns (1.12 also has the Root Sprite in Raised Isles, a biome 1.7.10 has not)
            if (biome instanceof thebetweenlands.world.biomes.BiomeSwampLands && bubblerWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new SurfaceBlockSpawnEntry(wod.blbackport.entity.EntityBubblerCrab.class,
                        (short) bubblerWeight, thebetweenlands.blocks.BLBlockRegistry.silt, thebetweenlands.blocks.BLBlockRegistry.mud,
                        wod.blbackport.WoDBetweenlandsBackport.coarseSwampDirt).setHostile(true).setGroupSize(2, 8)
                        .setSpawnCheckRadius(32.0D).setSpawningInterval(bubblerInterval));
            }
            if (biome instanceof thebetweenlands.world.biomes.BiomeCoarseIslands && rootSpriteWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new SurfaceBlockSpawnEntry(wod.blbackport.entity.EntityRootSprite.class,
                        (short) rootSpriteWeight, wod.blbackport.WoDBetweenlandsBackport.giantRoot).setGroupSize(1, 3)
                        .setSpawnCheckRadius(32.0D).setSpawningInterval(200));
            }
            if ((biome instanceof thebetweenlands.world.biomes.BiomeCoarseIslands || biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters
                    || biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands) && anadiaWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new WaterSpawnEntry(wod.blbackport.entity.EntityAnadia.class,
                        (short) anadiaWeight).setGroupSize(1, 5));
            }
            if (olmWeight > 0) {
                boolean deep = biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters;
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new CaveWaterSpawnEntry(wod.blbackport.entity.EntityOlm.class,
                        (short) olmWeight).setGroupSize(deep ? 2 : 3, deep ? 4 : 5).setSpawnCheckRadius(32.0D));
            }
            if (caveFishWeight > 0) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new CaveWaterSpawnEntry(wod.blbackport.entity.EntityCaveFish.class,
                        (short) caveFishWeight).setGroupSize(1, 3).setSpawnCheckRadius(32.0D));
            }
            java.util.Set<net.minecraft.block.Block> urchinFloor = new java.util.HashSet<net.minecraft.block.Block>(java.util.Arrays.asList(
                    thebetweenlands.blocks.BLBlockRegistry.swampDirt, thebetweenlands.blocks.BLBlockRegistry.mud, thebetweenlands.blocks.BLBlockRegistry.peat,
                    thebetweenlands.blocks.BLBlockRegistry.sludgyDirt, wod.blbackport.WoDBetweenlandsBackport.coarseSwampDirt));
            // 1.12 has the urchin only in Deep Waters; the author wants it in every biome but Marsh and Sludge Plains
            if (urchinWeight > 0 && !(biome instanceof thebetweenlands.world.biomes.BiomeMarsh)
                    && !(biome instanceof thebetweenlands.world.biomes.BiomeSludgePlains)) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new WaterSpawnEntry(wod.blbackport.entity.EntityFreshwaterUrchin.class,
                        (short) urchinWeight, urchinFloor).setGroupSize(1, 3));
            }
            if (biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters) {
                java.util.Set<net.minecraft.block.Block> dirt = new java.util.HashSet<net.minecraft.block.Block>(java.util.Arrays.asList(
                        thebetweenlands.blocks.BLBlockRegistry.swampDirt, thebetweenlands.blocks.BLBlockRegistry.mud, thebetweenlands.blocks.BLBlockRegistry.peat,
                        thebetweenlands.blocks.BLBlockRegistry.sludgyDirt, wod.blbackport.WoDBetweenlandsBackport.coarseSwampDirt));
                java.util.Set<net.minecraft.block.Block> mixed = new java.util.HashSet<net.minecraft.block.Block>(dirt);
                mixed.addAll(java.util.Arrays.asList(thebetweenlands.blocks.BLBlockRegistry.swampGrass, thebetweenlands.blocks.BLBlockRegistry.deadGrass,
                        thebetweenlands.blocks.BLBlockRegistry.silt, thebetweenlands.blocks.BLBlockRegistry.genericStone));
                if (jellyfishWeight > 0) {
                    ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new WaterSpawnEntry(wod.blbackport.entity.EntityJellyfish.class,
                            (short) jellyfishWeight).setGroupSize(1, 3));
                }
                if (caveJellyfishWeight > 0) {
                    ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new CaveWaterSpawnEntry(wod.blbackport.entity.EntityJellyfishCave.class,
                            (short) caveJellyfishWeight).setGroupSize(1, 3).setSpawnCheckRadius(32.0D));
                }
                if (rockSnotWeight > 0) {
                    ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new WaterSpawnEntry(wod.blbackport.entity.EntityRockSnot.class,
                            (short) rockSnotWeight, mixed).setHostile(true).setGroupSize(1, 1));
                }
            }
            if (greeblingWeight > 0 && (biome instanceof thebetweenlands.world.biomes.BiomeSwampLands
                    || biome instanceof thebetweenlands.world.biomes.BiomeCoarseIslands || biome instanceof thebetweenlands.world.biomes.BiomeMarsh
                    || biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands)) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new GreeblingSpawnEntry((short) greeblingWeight).setGroupSize(1, 3)
                        .setSpawnCheckRadius(64.0D).setGroupSpawnRadius(4.0D).setSpawningInterval(24000));
            }
            if (coracleWeight > 0 && biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters) {
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry(
                        wod.blbackport.entity.EntityGreeblingCoracle.class, (short) coracleWeight).setCanSpawnOnWater(true).setGroupSize(1, 1)
                        .setSpawningInterval(coracleInterval).setSpawnCheckRadius(coracleRadius));
            }
            if (shamblerWeight > 0 && (biome instanceof thebetweenlands.world.biomes.BiomeSwampLands
                    || biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands)) { // stage 5, 1.12 SurfaceSpawnEntry(30), hostile
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry(
                        wod.blbackport.entity.EntityShambler.class, (short) shamblerWeight).setHostile(true));
            }
            int stalkerWeight = !stalkers ? 0 : biome instanceof thebetweenlands.world.biomes.BiomeSwampLands ? 20
                    : biome instanceof thebetweenlands.world.biomes.BiomeCoarseIslands ? 15 : biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters ? 12
                    : biome instanceof thebetweenlands.world.biomes.BiomeMarsh ? 10 : biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands ? 13
                    : biome instanceof thebetweenlands.world.biomes.BiomeSludgePlains ? 13 : 0;
            if (stalkerWeight > 0) { // stage 5, 3.9.6 PitstoneCaveSpawnEntry, constant weight, hostile
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new PitstoneCaveSpawnEntry(wod.blbackport.entity.EntityStalker.class, (short) stalkerWeight, stalkerExtraHeight, stalkerExtraWeight)
                        .setHostile(true).setSpawnCheckRadius(stalkerRadius).setSpawningInterval(stalkerInterval));
            }
            int swarmWeight = !swarms ? 0 : biome instanceof thebetweenlands.world.biomes.BiomeSwampLands ? 65
                    : biome instanceof thebetweenlands.world.biomes.BiomeCoarseIslands ? 60 : biome instanceof thebetweenlands.world.biomes.BiomeDeepWaters ? 60
                    : biome instanceof thebetweenlands.world.biomes.BiomeMarsh ? 60 : biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands ? 50
                    : biome instanceof thebetweenlands.world.biomes.BiomeSludgePlains ? 65 : 0;
            if (swarmWeight > 0) { // stage 5, 3.9.6 CaveSpawnEntry with constant weight, hostile
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new ConstantCaveSpawnEntry(wod.blbackport.entity.EntitySwarm.class, (short) swarmWeight)
                        .setHostile(true).setSpawnCheckRadius(32.0D));
            }
            if (smollSludgeWeight > 0 && biome instanceof thebetweenlands.world.biomes.BiomeSludgePlains) { // stage 5, 3.9.6 SurfaceSpawnEntry(48), hostile
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry(
                        wod.blbackport.entity.EntitySmollSludge.class, (short) smollSludgeWeight).setHostile(true).setGroupSize(1, 3).setGroupSpawnRadius(4.0D));
            }
            if (wildEmberlingWeight > 0 && biome instanceof thebetweenlands.world.biomes.BiomePatchyIslands) { // stage 5, 3.9.6 surface on Hearthgrove logs, hostile
                // 0.42: any surface (author: 3.9.6 binds it to the tops of Hearthgrove logs, it almost never spawned)
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new thebetweenlands.world.biomes.spawning.spawners.SurfaceSpawnEntry(wod.blbackport.entity.EntityEmberlingWild.class,
                        (short) wildEmberlingWeight).setHostile(true).setGroupSize(1, 1).setSpawnCheckRadius(32.0D));
            }
            if (wildEmberlingCaveWeight > 0) { // 0.138: a few in the caves of every biome
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new ConstantCaveSpawnEntry(wod.blbackport.entity.EntityEmberlingWild.class, (short) wildEmberlingCaveWeight)
                        .setHostile(true).setGroupSize(1, 1).setSpawnCheckRadius(48.0D).setSpawningInterval(2400));
            }
            if (chiromawRiderWeight > 0) { // stage 5, 3.9.6 SkySpawnEntry(20), all biomes
                ((BiomeGenBaseBetweenlands) biome).getSpawnEntries().add(new SkySpawnEntry(wod.blbackport.entity.EntityChiromawGreeblingRider.class, (short) chiromawRiderWeight)
                        .setSpawnCheckRadius(64.0D).setGroupSize(1, 3).setSpawningInterval(600).setHostile(true));
            }
            critters += boostCritters((BiomeGenBaseBetweenlands) biome);
            if (bloodSkySpawns) bloodSky += bloodSkyEntries((BiomeGenBaseBetweenlands) biome);
            biomes++;
        }
        MinecraftForge.EVENT_BUS.register(new SpawnLog());
        FMLLog.info("[WoDBLBackport] Blood Sky spawn entries replaced by the 1.12 ones: %d", bloodSky);
        FMLLog.info("[WoDBLBackport] Small animal spawn entries boosted: %d (weight x%.2f, interval x%.2f), spawn area fix: %s",
                critters, critterWeightMult, critterIntervalMult, fixSpawnArea);
        FMLLog.info("[WoDBLBackport] Spawns added to %d Betweenlands biomes: Emberling Shaman weight %d, Boulder Sprite weight %d, "
                + "Bubbler Crab weight %d, Root Sprite weight %d, Anadia weight %d, Olm weight %d, Cave Fish weight %d, Freshwater Urchin weight %d, "
                + "Rock Snot weight %d, Jellyfish weight %d, Cave Jellyfish weight %d, Greebling weight %d, Greebling Coracle weight %d, Shambler weight %d, Stalkers %s, Swarms %s, Smol Sludge weight %d, Wild Emberling weight %d, Chiromaw Greebling Rider weight %d", biomes, shamanWeight, spriteWeight, bubblerWeight,
                rootSpriteWeight, anadiaWeight, olmWeight, caveFishWeight, urchinWeight, rockSnotWeight, jellyfishWeight, caveJellyfishWeight, greeblingWeight, coracleWeight, shamblerWeight, stalkers, swarms, smollSludgeWeight, wildEmberlingWeight, chiromawRiderWeight);
    }

    private static final Class<?>[] CRITTERS = {thebetweenlands.entities.mobs.EntityDragonFly.class, thebetweenlands.entities.mobs.EntityMireSnail.class,
            thebetweenlands.entities.mobs.EntitySiltCrab.class, thebetweenlands.entities.mobs.EntityFrog.class, thebetweenlands.entities.mobs.EntityGecko.class};

    /** Small Betweenlands animals: weight x critterWeightMult, interval x critterIntervalMult (their entries are BL's own). */
    private static int boostCritters(BiomeGenBaseBetweenlands biome) {
        if (critterWeightMult == 1.0D && critterIntervalMult == 1.0D) return 0;
        int n = 0;
        try {
            for (Object o : biome.getSpawnEntries()) {
                MobSpawnHandler.BLSpawnEntry e = (MobSpawnHandler.BLSpawnEntry) o;
                Class<?> cls = e.entityType;
                boolean critter = false;
                for (Class<?> c : CRITTERS) critter |= c == cls;
                if (!critter) continue;
                short w = (short) Math.min(Short.MAX_VALUE, Math.round(e.getBaseWeight() * critterWeightMult));
                e.baseWeight = w;
                e.weight = w;
                e.setSpawningInterval((int) Math.round(e.getSpawningInterval() * critterIntervalMult));
                n++;
            }
        } catch (Exception ex) {
            FMLLog.warning("[WoDBLBackport] Could not boost the small animal spawns: %s", ex);
        }
        return n;
    }

    /**
     * 0.141: the Blood Sky entries of 1.7.10 (EventSpawnEntry "bloodSky": Firefly 150 radius 32, Swamp Hag 175, Peat Mummy 65
     * radius 20, spawning anywhere) are replaced by the 1.12 ones (surface, see EventSurfaceSpawnEntry).
     */
    private static int bloodSkyEntries(BiomeGenBaseBetweenlands biome) {
        int n = 0;
        try {
            boolean firefly = false, hag = false, mummy = false;
            for (java.util.Iterator<?> it = biome.getSpawnEntries().iterator(); it.hasNext(); ) {
                Object o = it.next();
                if (o.getClass() != thebetweenlands.world.biomes.spawning.spawners.EventSpawnEntry.class || !"bloodSky".equals(((thebetweenlands.world.biomes.spawning.spawners.EventSpawnEntry) o).eventName)) continue;
                Class<?> cls = ((MobSpawnHandler.BLSpawnEntry) o).entityType;
                if (cls == thebetweenlands.entities.mobs.EntityFirefly.class) firefly = true;
                else if (cls == thebetweenlands.entities.mobs.EntitySwampHag.class) hag = true;
                else if (cls == thebetweenlands.entities.mobs.EntityPeatMummy.class) mummy = true;
                else continue;
                it.remove();
            }
            @SuppressWarnings("unchecked") java.util.List<Object> list = (java.util.List<Object>) (java.util.List<?>) biome.getSpawnEntries();
            if (firefly) {
                list.add(new EventSurfaceSpawnEntry(thebetweenlands.entities.mobs.EntityFirefly.class, (short) 280, "bloodSky", 0.0D, false)
                        .setSpawnCheckRadius(16.0D).setGroupSize(1, 4));
                n++;
            }
            if (hag) {
                list.add(new EventSurfaceSpawnEntry(thebetweenlands.entities.mobs.EntitySwampHag.class, (short) 250, "bloodSky", 0.32D, false).setHostile(true));
                n++;
            }
            if (mummy) {
                list.add(new EventSurfaceSpawnEntry(thebetweenlands.entities.mobs.EntityPeatMummy.class, (short) 65, "bloodSky", 0.075D, true)
                        .setHostile(true).setSpawnCheckRadius(20.0D));
                n++;
            }
        } catch (Exception ex) {
            FMLLog.warning("[WoDBLBackport] Could not replace the Blood Sky spawns: %s", ex);
        }
        return n;
    }

    /** Logs every natural spawn of a backported mob on the server (not loaded from disk, not from an egg). */
    public static final class SpawnLog {
        @SubscribeEvent
        public void onJoin(EntityJoinWorldEvent event) {
            if (event.world.isRemote || !(event.entity instanceof ISpawnLogged)) return;
            if (!((ISpawnLogged) event.entity).takeNaturalSpawnLog()) return;
            Entity e = event.entity;
            int x = MathHelper.floor_double(e.posX), y = MathHelper.floor_double(e.posY), z = MathHelper.floor_double(e.posZ);
            BiomeGenBase biome = event.world.getBiomeGenForCoords(x, z); // getBiomeGenForCoords
            FMLLog.info("[WoDBLBackport] %s spawned naturally at %d %d %d (dim %d, biome %s)", EntityList.getEntityString(e), x, y, z, // getEntityString
                    event.world.provider.dimensionId, biome == null ? "?" : biome.biomeName);
        }
    }
}
