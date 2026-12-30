package wod.blbackport;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.entity.EntityBoulderSprite;
import wod.blbackport.entity.EntityEmberlingShaman;
import wod.blbackport.entity.EntityFlameJet;
import net.minecraft.block.Block;
import wod.blbackport.block.BlockLootUrn;
import wod.blbackport.block.BlockPebblePile;
import wod.blbackport.block.BlockPebblePileWater;
import wod.blbackport.item.ItemBetweenstonePebble;
import wod.blbackport.item.ItemBlockLootUrn;
import wod.blbackport.item.ItemSpawnEggBL;
import wod.blbackport.tile.TileEntityLootUrn;
import wod.blbackport.world.PebbleGenerator;
import wod.blbackport.world.UrnConfig;
import wod.blbackport.world.BLSpawns;

/**
 * Backport of content from The Betweenlands 3.9.6 (1.12.2) on top of The Betweenlands 1.0.6-alpha (1.7.10), plus the
 * Betweenlands shader compatibility (moved from WoDCompat 1.55). Config: config/thebetweenlands/wodblbackport.cfg.
 */
@Mod(modid = WoDBetweenlandsBackport.MODID, name = "WoD Betweenlands Backport", version = "0.150",
        dependencies = "required-after:thebetweenlands;after:battlegear2;after:backhand")
public class WoDBetweenlandsBackport {

    public static final String MODID = "wodblbackport";

    @Mod.Instance(MODID)
    public static WoDBetweenlandsBackport instance;

    @SidedProxy(clientSide = "wod.blbackport.ClientProxy", serverSide = "wod.blbackport.CommonProxy")
    public static CommonProxy proxy;

    public static Configuration config;
    public static Item sludgeWormEggSac;
    public static Item undyingEmber;
    public static Item ringOfMireWalking, recordDeepWaterTheme, predatorBow;
    public static Item shamblerTongue, octineNugget, syrmoriteNugget, cremains, runeDoorKey, ancientBattleAxe, simpleSlingshot, chiromawBarb, chirobarbErupter;
    public static Block nestingBlockSticks, nestingBlockBones;
    public static Block compactedMud;
    public static Block spiritTreeLog, spiritTreeLeavesTop, spiritTreeLeavesMiddle, spiritTreeLeavesBottom, spreadingRottenLog;
    public static Item spiritFruit, sapSpit, spiritTreeFaceLargeMask, spiritTreeFaceSmallMask, spiritTreeFaceSmallMaskAnimated;
    public static Block spiritTreeSapling;
    public static ItemSpawnEggBL spawnEgg;
    public static Item betweenstonePebble;
    public static Block pebblePile, pebblePileWater, lootUrn;
    public static Block barnacle, barnacleLate;
    public static Item barnacleLarvae, barnacleFlesh, barnacleFleshCooked, nibblestick;
    public static Block nibbletwigLog, nibbletwigLeaves, nibbletwigSapling;
    public static Block hearthgroveLog, hearthgroveLeaves, hearthgroveSapling;
    public static Block giantRoot;
    public static Block lyestone;
    public static Block coarseSwampDirt;
    public static Block rootPod;
    public static Item anadiaMeatRaw, anadiaMeatCooked;
    public static Item olmEggRaw, olmEggCooked, olmletteMixture, olmlette, snot;
    public static Item urchinSpike, snotPod, rockSnotPearl, pearledPear;
    public static Block pearlBlock;
    public static Block simulacrumDeepman, simulacrumLakeCavern, simulacrumRootman;
    public static Block glowingGoopBlock;
    public static Item glowingGoop;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        // WoD: config/thebetweenlands/wodblbackport.cfg, next to the Betweenlands config; an old config/wodblbackport.cfg is moved there
        java.io.File cfgFile = new java.io.File(event.getModConfigurationDirectory(), "thebetweenlands/wodblbackport.cfg");
        java.io.File oldCfg = event.getSuggestedConfigurationFile();
        if (!cfgFile.exists() && oldCfg.exists()) {
            cfgFile.getParentFile().mkdirs();
            if (oldCfg.renameTo(cfgFile)) cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Moved %s to %s", oldCfg, cfgFile);
            else cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Could not move %s to %s", oldCfg, cfgFile);
        }
        config = new Configuration(cfgFile);
        BLSpawns.loadConfig(config);
        wod.blbackport.compat.BLTweaks.init(config);
        PebbleGenerator.loadConfig(config);
        UrnConfig.loadConfig(config);
        wod.blbackport.world.ForeignSpawnCleanup.loadConfig(config);
        wod.blbackport.world.BackportDecorator.loadConfig(config);
        wod.blbackport.world.gen.GiantRoots.loadConfig(config);
        wod.blbackport.world.BiomeRaisedIsles.loadConfig(config);
        wod.blbackport.world.BiomeClearings.loadConfig(config);
        wod.blbackport.world.CaveDecor.loadConfig(config);
        wod.blbackport.world.gen.mud.SludgeDungeonSpawner.loadConfig(config);
        wod.blbackport.world.BloodSkyPits.loadConfig(config); // 0.139
        wod.blbackport.world.EventWeather.loadConfig(config); // 0.141
        wod.blbackport.world.EventThunderstorm.loadConfig(config); // 0.143
        wod.blbackport.world.gen.CoarseSwampDirt.loadConfig(config);
        wod.blbackport.content.Silk.loadConfig(config);
        wod.blbackport.block.Waystone.loadConfig(config);
        wod.blbackport.compat.MfqmMireRing.init(config); // 0.128: moved from WoDCompat
        wod.blbackport.block.Simulacrum.outsideBetweenlands = config.getBoolean("Simulacra Outside Betweenlands", "general", false,
                "Simulacrum statues (with their offering table and fuel) also work outside the Betweenlands. false = only in the Betweenlands.");
        wod.blbackport.entity.EntityThem.warpInterval = config.getInt("Them Warp Interval", "general", 200, 0, 72000,
                "Simulacrum effect 'Them': ticks a player spends near the figures for one temporary Thaumcraft warp (only with Thaumcraft; 0 = no warp).");
        wod.blbackport.entity.EntityThem.decayInterval = config.getInt("Them Decay Heal Interval", "general", 200, 0, 72000,
                "Simulacrum effect 'Them': ticks near the figures for 2 points of Betweenlands decay healed, as a Sap Ball (0 = off).");
        wod.blbackport.entity.EntityThem.chargeCrystals = config.getBoolean("Them Charge Life Crystals", "general", true,
                "Simulacrum effect 'Them': Betweenlands life crystals in the inventory regain one point of wear per second while the figures are near.");
        if (config.hasKey("client", "Them Screen Wobble")) config.getCategory("client").remove("Them Screen Wobble"); // 0.129: shader now
        float themDistortion = config.getFloat("Them Screen Distortion", "client", 0.6F, 0.0F, 1.0F,
                "Simulacrum effect 'Them': strength of the screen distortion (a post shader like the DimDoors monolith gaze, without the red) when a figure is next to you; 1 = as strong as the monolith, 0 = off.");
        if (event.getSide().isClient()) wod.blbackport.client.ThemEffects.maxStrength = themDistortion; // WoD: client class, not on a dedicated server
        if (config.hasKey("client", "Draeton Burner Light")) config.getCategory("client").remove("Draeton Burner Light"); // 0.125: removed
        wod.blbackport.entity.draeton.EntityDraeton.betweenlandsOnly = config.getBoolean("Draeton Betweenlands Only", "general", true,
                "The Draeton flies only in the Betweenlands (the burner doesn't light and the pullers don't pull anywhere else). false = it flies in every dimension.");
        // WoD (merge step 2): the BL fixes of WoDCompat moved into the mod
        thebetweenlands.wod.DruidCircles.init(config);
        // WoD (merge step 3): cascades and chunks they leave loaded
        thebetweenlands.wod.PendingRuins.init(config);
        thebetweenlands.wod.CragrockTowers.init(config);
        thebetweenlands.wod.WightFortresses.init(config);
        thebetweenlands.wod.DeferredFeatures.init(config);
        if (thebetweenlands.wod.DeferredFeatures.enabled) cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new thebetweenlands.wod.DeferredFeatures.Ticker());
        if (thebetweenlands.wod.PendingRuins.enabled) cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new thebetweenlands.wod.PendingRuins.Ticker());
        thebetweenlands.world.feature.gen.WorldGenMinableBetweenlands.skipUnloaded = config.getBoolean("Ore Veins Skip Unloaded Chunks", "worldgen", true,
                "Betweenlands ore veins do not place blocks in chunks that are not loaded (instead of loading and generating them: cascading world generation). "
                        + "A big vein (sulfur, swamp dirt, limestone) at the edge of the generated area may come out cut.");
        if (thebetweenlands.wod.OrphanChunkUnloader.init(config)) cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(thebetweenlands.wod.OrphanChunkUnloader.INSTANCE);
        if (event.getSide().isClient() && thebetweenlands.wod.BetweenlandsWaterGravity.shouldRegister(config.getBoolean("Betweenlands Water Gravity", "client", true,
                "Restore the gravity of the original Betweenlands water, which AquaAcrobatics lowers (only with AquaAcrobatics)."))) {
            cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new thebetweenlands.wod.BetweenlandsWaterGravity());
        }
        wod.blbackport.content.DraetonItems.sulfurFuel = config.getInt("Draeton Sulfur Fuel", "general", 1200, 1, 24000,
                "Draeton burner fuel per sulfur (BL, MineFantasy 2 or an ore name with sulfur). The burner burns 1 a tick plus 1 per leak, holds 24000.");

        undyingEmber = new Item().setUnlocalizedName(MODID + ".undyingEmber").setTextureName(MODID + ":undying_ember")
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(undyingEmber, "undyingEmber");
        // stage 5: Shambler loot (1.12: grappling hook and fishing spear material, both not in 1.7.10)
        shamblerTongue = new Item().setUnlocalizedName(MODID + ".shamblerTongue").setTextureName(MODID + ":shambler_tongue")
                .setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(shamblerTongue, "shamblerTongue");
        // stage 5: Wild Emberling loot (1.12 octine nugget, 9 <-> 1 octine ingot as 1.12)
        octineNugget = new Item().setUnlocalizedName(MODID + ".octineNugget").setTextureName(MODID + ":octine_nugget").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(octineNugget, "octineNugget");
        // stage 6: Crypt Crawler loot (1.12 syrmorite nugget, 9 <-> 1 syrmorite ingot as 1.12)
        syrmoriteNugget = new Item().setUnlocalizedName(MODID + ".syrmoriteNugget").setTextureName(MODID + ":syrmorite_nugget").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(syrmoriteNugget, "syrmoriteNugget");
        ringOfMireWalking = new wod.blbackport.item.ItemMireWalkingRing(); // 0.94: Sludge Menace loot
        GameRegistry.registerItem(ringOfMireWalking, "ringOfMireWalking");
        recordDeepWaterTheme = new wod.blbackport.item.ItemDeepWaterRecord(); // stage 7
        GameRegistry.registerItem(recordDeepWaterTheme, "recordDeepWaterTheme");
        predatorBow = new wod.blbackport.item.ItemPredatorBow(); // stage 8: crypt reward
        GameRegistry.registerItem(predatorBow, "predatorBow");
        wod.blbackport.item.ItemPredatorBow.Events predatorEvents = new wod.blbackport.item.ItemPredatorBow.Events();
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(predatorEvents);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(predatorEvents);
        // 0.112: BowDiagnostics no longer registered (cause found: EnderCore infinibow tweak, turned off in its config)
        // stage 6: Barrishee and Ash Sprite loot, ancient weapons of the Sludge Worm Dungeon
        cremains = new Item().setUnlocalizedName(MODID + ".cremains").setTextureName(MODID + ":cremains").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(cremains, "cremains");
        runeDoorKey = new Item().setUnlocalizedName(MODID + ".runeDoorKey").setTextureName(MODID + ":rune_door_key").setCreativeTab(BLCreativeTabs.items).setMaxStackSize(1);
        GameRegistry.registerItem(runeDoorKey, "runeDoorKey");
        boolean bg2 = cpw.mods.fml.common.Loader.isModLoaded("battlegear2");
        // 0.146: by reflection. A direct "bg2 ? new ...BG2() : new ..." made the verifier load the BG2 class (it implements the
        // Battlegear interfaces) while defining this class, and without Battlegear 2 the mod did not even construct.
        try {
            ancientBattleAxe = bg2 ? (net.minecraft.item.Item) Class.forName("wod.blbackport.item.ItemAncientBattleAxeBG2").newInstance()
                    : new wod.blbackport.item.ItemAncientBattleAxe();
        } catch (Exception e) {
            throw new RuntimeException("[WoDBLBackport] Ancient battle axe", e);
        }
        GameRegistry.registerItem(ancientBattleAxe, "ancientBattleAxe");
        GameRegistry.addShapelessRecipe(new net.minecraft.item.ItemStack(syrmoriteNugget, 9),
                thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.SYRMORITE_INGOT, 1));
        GameRegistry.addShapedRecipe(thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.SYRMORITE_INGOT, 1),
                "###", "###", "###", '#', syrmoriteNugget);
        // stage 5: slingshot (1.12 ItemSimpleSlingshot, shoots betweenstone pebbles); recipe 1.12: rope _ rope / _ stick _
        simpleSlingshot = new wod.blbackport.item.ItemSimpleSlingshot();
        GameRegistry.registerItem(simpleSlingshot, "simpleSlingshot");
        // stage 5: Chiromaw Matriarch loot and nest blocks
        chiromawBarb = new Item().setUnlocalizedName(MODID + ".chiromawBarb").setTextureName(MODID + ":chiromaw_barb").setCreativeTab(thebetweenlands.creativetabs.BLCreativeTabs.items);
        GameRegistry.registerItem(chiromawBarb, "chiromawBarb");
        chirobarbErupter = new wod.blbackport.item.ItemChirobarbErupter();
        GameRegistry.registerItem(chirobarbErupter, "chirobarbErupter");
        nestingBlockSticks = GameRegistry.registerBlock(new wod.blbackport.block.BlockNesting(false), "nestingBlockSticks");
        nestingBlockBones = GameRegistry.registerBlock(new wod.blbackport.block.BlockNesting(true), "nestingBlockBones");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.entity.EntityChiromawBarb.Events());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.entity.EntityChiromawBarb.HitLog());
        GameRegistry.addShapedRecipe(new net.minecraft.item.ItemStack(simpleSlingshot), "r r", " s ",
                'r', thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.SWAMP_REED_ROPE, 1),
                's', thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1));
        GameRegistry.addShapelessRecipe(new net.minecraft.item.ItemStack(octineNugget, 9),
                thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.OCTINE_INGOT, 1));
        GameRegistry.addShapedRecipe(thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.OCTINE_INGOT, 1),
                "###", "###", "###", '#', octineNugget);
        // fuel: 10000 ticks = 50 items (1.12 FuelHandler: 20000, halved at the author's request)
        GameRegistry.registerFuelHandler(new cpw.mods.fml.common.IFuelHandler() {
            @Override
            public int getBurnTime(net.minecraft.item.ItemStack fuel) {
                return fuel != null && fuel.getItem() == undyingEmber ? 10000 : 0;
            }
        });
        spawnEgg = new ItemSpawnEggBL();
        spawnEgg.setUnlocalizedName(MODID + ".spawnEgg").setTextureName("spawn_egg"); // vanilla spawn_egg + _overlay icons
        GameRegistry.registerItem(spawnEgg, "spawnEgg");

        // stage 1B: pebble piles (no item block: placed by the pebble), loot urns
        betweenstonePebble = new ItemBetweenstonePebble();
        GameRegistry.registerItem(betweenstonePebble, "betweenstonePebble");
        pebblePile = GameRegistry.registerBlock(new BlockPebblePile(), null, "betweenstonePebblePile");
        pebblePileWater = GameRegistry.registerBlock(new BlockPebblePileWater(), null, "betweenstonePebblePileWater");
        lootUrn = GameRegistry.registerBlock(new BlockLootUrn(), ItemBlockLootUrn.class, "lootUrn");
        GameRegistry.registerTileEntity(TileEntityLootUrn.class, MODID + ":lootUrn");
        GameRegistry.registerWorldGenerator(new PebbleGenerator(), 10);
        // author's recipe: 4 pebbles (2x2) -> Cragrock (genericStone meta 1)
        GameRegistry.addShapedRecipe(new net.minecraft.item.ItemStack(thebetweenlands.blocks.BLBlockRegistry.genericStone, 1, 1),
                "PP", "PP", 'P', betweenstonePebble);

        // stage 1B: barnacles (decor + food, grow on tarred Hearthgrove logs)
        barnacle = GameRegistry.registerBlock(new wod.blbackport.block.BlockBarnacle(false), null, "barnacle");
        barnacleLate = GameRegistry.registerBlock(new wod.blbackport.block.BlockBarnacle(true), null, "barnacleLate");
        barnacleLarvae = new wod.blbackport.item.ItemBarnacleLarvae();
        GameRegistry.registerItem(barnacleLarvae, "barnacleLarvae");
        barnacleFlesh = new net.minecraft.item.ItemFood(1, 0.2F, false).setUnlocalizedName(MODID + ".barnacleFlesh")
                .setTextureName(MODID + ":barnacle").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(barnacleFlesh, "barnacleFlesh");
        barnacleFleshCooked = new net.minecraft.item.ItemFood(2, 0.3F, false).setUnlocalizedName(MODID + ".barnacleFleshCooked")
                .setTextureName(MODID + ":barnacle_cooked").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(barnacleFleshCooked, "barnacleFleshCooked");
        GameRegistry.addSmelting(barnacleFlesh, new net.minecraft.item.ItemStack(barnacleFleshCooked), 0.35F);

        // stage 1B: Nibbletwig (Swamplands) and Hearthgrove (Patchy Islands) trees with planks and derived blocks
        nibbletwigLog = GameRegistry.registerBlock(new wod.blbackport.block.BlockNibbletwigLog(), wod.blbackport.item.ItemBlockBackportLog.class, "nibbletwigLog");
        nibbletwigSapling = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportSapling("nibbletwigSapling", "nibbletwig/sapling",
                new wod.blbackport.world.gen.WorldGenNibbletwigTree(true)), "nibbletwigSapling");
        nibbletwigLeaves = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportLeaves("nibbletwigLeaves", "nibbletwig/leaves")
                .setSapling(nibbletwigSapling), "nibbletwigLeaves");
        hearthgroveLog = GameRegistry.registerBlock(new wod.blbackport.block.BlockHearthgroveLog(), wod.blbackport.item.ItemBlockBackportLog.class, "hearthgroveLog");
        hearthgroveSapling = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportSapling("hearthgroveSapling", "hearthgrove/sapling",
                new wod.blbackport.world.gen.WorldGenHearthgroveTree(true)), "hearthgroveSapling");
        hearthgroveLeaves = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportLeaves("hearthgroveLeaves", "hearthgrove/leaves")
                .setSapling(hearthgroveSapling), "hearthgroveLeaves");
        wod.blbackport.content.BackportWoods.nibbletwig = wod.blbackport.content.BackportWoods.register("nibbletwig", nibbletwigLog, nibbletwigLeaves, nibbletwigSapling);
        wod.blbackport.content.BackportWoods.hearthgrove = wod.blbackport.content.BackportWoods.register("hearthgrove", hearthgroveLog, hearthgroveLeaves, hearthgroveSapling);
        wod.blbackport.content.BackportWoods.recipes(wod.blbackport.content.BackportWoods.nibbletwig, new int[]{0});
        wod.blbackport.content.BackportWoods.recipes(wod.blbackport.content.BackportWoods.hearthgrove, new int[]{0, 1});
        wod.blbackport.content.BackportWoods.hearthgroveExtras();
        // 1.12 rotten planks set from the 1.7.10 rotten Weedwood bark (log 1 -> 4 planks, the rest as for any planks)
        wod.blbackport.content.BackportWoods.rotten = wod.blbackport.content.BackportWoods.register("rotten",
                thebetweenlands.blocks.BLBlockRegistry.rottenWeedwoodBark, null, null);
        GameRegistry.addShapedRecipe(new net.minecraft.item.ItemStack(wod.blbackport.content.BackportWoods.rotten.planks, 4), "#", '#',
                new net.minecraft.item.ItemStack(thebetweenlands.blocks.BLBlockRegistry.rottenWeedwoodBark, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        wod.blbackport.content.BackportWoods.derivedRecipes(wod.blbackport.content.BackportWoods.rotten);
        // 1.12 cave decor: Lyestone (moss and lichen are the 1.7.10 wallPlants)
        lyestone = GameRegistry.registerBlock(new wod.blbackport.block.BlockLyestone(), "lyestone");
        // 1.12 giant roots (Coarse Islands, chunk generation) and the giant root planks set
        giantRoot = GameRegistry.registerBlock(new wod.blbackport.block.BlockGiantRoot(), "giantRoot");
        net.minecraft.init.Blocks.fire.setFireInfo(giantRoot, 5, 5);
        wod.blbackport.content.BackportWoods.giantRoot = wod.blbackport.content.BackportWoods.register("giantRoot", giantRoot, null, null);
        GameRegistry.addShapedRecipe(new net.minecraft.item.ItemStack(wod.blbackport.content.BackportWoods.giantRoot.planks, 4), "#", '#', giantRoot);
        wod.blbackport.content.BackportWoods.derivedRecipes(wod.blbackport.content.BackportWoods.giantRoot);
        wod.blbackport.content.BackportWoods.oreDict(wod.blbackport.content.BackportWoods.nibbletwig);
        wod.blbackport.content.BackportWoods.oreDict(wod.blbackport.content.BackportWoods.hearthgrove);
        nibblestick = new wod.blbackport.item.ItemNibblestick();
        GameRegistry.registerItem(nibblestick, "nibblestick");
        GameRegistry.addShapedRecipe(new net.minecraft.item.ItemStack(nibblestick, 4), "#", "#", '#',
                new net.minecraft.item.ItemStack(nibbletwigLog, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        GameRegistry.registerWorldGenerator(new wod.blbackport.world.BackportDecorator(), 11);
        // end of stage 1B: 1.12 Coarse Swamp Dirt (Swamplands filler and patches, chunk generation)
        coarseSwampDirt = GameRegistry.registerBlock(new wod.blbackport.block.BlockCoarseSwampDirt(), "coarseSwampDirt");
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.content.CoarseDirtHoe());
        // stage 1C: craft-only building blocks
        wod.blbackport.content.BackportStone.register();
        wod.blbackport.content.CragrockVariants.register(); // stage 4B: cracked and mossy cragrock bricks and tiles
        // stage 4C: simulacra (decoration only)
        simulacrumDeepman = GameRegistry.registerBlock(new wod.blbackport.block.BlockSimulacrum("simulacrumDeepman", "deepman", 0,
                net.minecraft.block.material.Material.rock, Block.soundTypeStone, "pickaxe"), wod.blbackport.block.BlockSimulacrum.ItemSimulacrum.class, "simulacrumDeepman");
        simulacrumLakeCavern = GameRegistry.registerBlock(new wod.blbackport.block.BlockSimulacrum("simulacrumLakeCavern", "lake_cavern", 1,
                net.minecraft.block.material.Material.rock, Block.soundTypeStone, "pickaxe"), wod.blbackport.block.BlockSimulacrum.ItemSimulacrum.class, "simulacrumLakeCavern");
        simulacrumRootman = GameRegistry.registerBlock(new wod.blbackport.block.BlockSimulacrum("simulacrumRootman", "rootman", 2,
                net.minecraft.block.material.Material.wood, Block.soundTypeWood, "axe"), wod.blbackport.block.BlockSimulacrum.ItemSimulacrum.class, "simulacrumRootman");
        // stage 2B: Anadia food, remains, fish oil, treated woods
        anadiaMeatRaw = new net.minecraft.item.ItemFood(2, 0.2F, false).setUnlocalizedName(MODID + ".anadiaMeatRaw")
                .setTextureName(MODID + ":anadia_meat_raw").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(anadiaMeatRaw, "anadiaMeatRaw");
        anadiaMeatCooked = new net.minecraft.item.ItemFood(4, 0.4F, false).setUnlocalizedName(MODID + ".anadiaMeatCooked")
                .setTextureName(MODID + ":anadia_meat_cooked").setCreativeTab(BLCreativeTabs.items);
        GameRegistry.registerItem(anadiaMeatCooked, "anadiaMeatCooked");
        GameRegistry.addSmelting(anadiaMeatRaw, new net.minecraft.item.ItemStack(anadiaMeatCooked), 0.35F);
        wod.blbackport.content.TreatedWoods.register();
        // stage 2C: Olm food, snot
        wod.blbackport.content.OlmFood.register();
        // stage 2D (part 1): Freshwater Urchin and Rock Snot items, pearls
        wod.blbackport.content.SnotItems.register();
        // stage 2D (part 2): glowing goop of the jellyfish
        glowingGoopBlock = new wod.blbackport.block.BlockGlowingGoop();
        GameRegistry.registerBlock(glowingGoopBlock, wod.blbackport.item.ItemGlowingGoop.class, "glowingGoop");
        glowingGoop = Item.getItemFromBlock(glowingGoopBlock); // getItemFromBlock
        GameRegistry.addShapelessRecipe(new net.minecraft.item.ItemStack(glowingGoopBlock, 4),
                thebetweenlands.items.misc.ItemGeneric.createStack(thebetweenlands.items.misc.ItemGeneric.EnumItemGeneric.SLUDGE_BALL, 1),
                thebetweenlands.items.herblore.ItemGenericCrushed.createStack(
                        thebetweenlands.items.herblore.ItemGenericCrushed.EnumItemGenericCrushed.GROUND_BULB_CAPPED_MUSHROOM));

        int id = 0;
        EntityRegistry.registerModEntity(EntityEmberlingShaman.class, "emberlingShaman", id++, this, 64, 3, true);
        EntityRegistry.registerModEntity(EntityFlameJet.class, "flameJet", id++, this, 64, 1, true);
        EntityRegistry.registerModEntity(EntityBoulderSprite.class, "boulderSprite", id++, this, 64, 3, true);
        // stage 2A
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityRootSprite.class, "rootSprite", id++, this, 64, 3, true);
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityBubblerCrab.class, "bubblerCrab", id++, this, 64, 3, true);
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityBubblerCrabBubble.class, "bubblerCrabBubble", id++, this, 64, 1, true);
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityAnadia.class, "anadia", id++, this, 64, 3, true); // id 6
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityOlm.class, "olm", id++, this, 64, 3, true); // id 7
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityCaveFish.class, "caveFish", id++, this, 64, 3, true); // id 8
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityFreshwaterUrchin.class, "freshwaterUrchin", id++, this, 64, 3, true); // id 9
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityRockSnot.class, "rockSnot", id++, this, 64, 3, true); // id 10
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityRockSnotTendril.class, "rockSnotTendril", id++, this, 64, 1, true); // id 11
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityJellyfish.class, "jellyfish", id++, this, 64, 3, true); // id 12
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityJellyfishCave.class, "jellyfishCave", id++, this, 64, 3, true); // id 13
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityGlowingGoop.class, "glowingGoop", id++, this, 64, 10, true); // id 14
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityGreebling.class, "greebling", id++, this, 64, 3, true); // id 15
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityGreeblingCoracle.class, "greeblingCoracle", id++, this, 80, 3, true); // id 16
        if (wod.blbackport.shield.BLShields.available()) {
            wod.blbackport.shield.BLShields.register(this, id); // id 17: lurker skin raft
        }
        id++;
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityShambler.class, "shambler", id++, this, 64, 3, true); // id 18
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityStalker.class, "stalker", id++, this, 64, 3, true); // id 19
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntitySwarm.class, "swarm", id++, this, 64, 3, true); // id 20
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntitySmollSludge.class, "smollSludge", id++, this, 64, 3, true); // id 21
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityEmberlingWild.class, "wildEmberling", id++, this, 64, 3, true); // id 22
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityChiromawGreeblingRider.class, "chiromawGreeblingRider", id++, this, 80, 3, true); // id 23
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityBetweenstonePebble.class, "betweenstonePebble", id++, this, 64, 5, true); // id 24
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityGreeblingVolarpadFloater.class, "greeblingVolarpadFloater", id++, this, 64, 5, true); // id 25
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityChiromawMatriarch.class, "chiromawMatriarch", id++, this, 128, 3, true); // id 26
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityChiromawBarb.class, "chiromawBarb", id++, this, 64, 20, true); // id 27
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityChiromawDroppings.class, "chiromawDroppings", id++, this, 64, 5, true); // id 28
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityChiromawEgg.class, "chiromawEgg", id++, this, 64, 20, false); // id 29
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge.class, "spiritTreeFaceLarge", id++, this, 96, 3, true); // id 30
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmall.class, "spiritTreeFaceSmall", id++, this, 80, 3, true); // id 31
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntitySapSpit.class, "sapSpit", id++, this, 64, 10, true); // id 32
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntitySpikeWave.class, "spikeWave", id++, this, 64, 20, false); // id 33
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntityRootGrabber.class, "rootGrabber", id++, this, 64, 20, false); // id 34
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntitySpiritTreeFaceMask.class, "spiritTreeFaceMask", id++, this, 160, Integer.MAX_VALUE, false); // id 35
        EntityRegistry.registerModEntity(wod.blbackport.entity.spirit.EntityTamedSpiritTreeFace.class, "tamedSpiritTreeFace", id++, this, 80, 3, true); // id 36
        // stage 6, Sludge Worm Dungeon part 5: maze mobs
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityMovingSpawnerHole.class, "movingSpawnerHole", id++, this, 64, 3, true); // id 37
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntitySludgeWorm.class, "sludgeWorm", id++, this, 64, 3, true); // id 38
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityTinySludgeWorm.class, "tinySludgeWorm", id++, this, 64, 3, true); // id 39
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityTinyWormEggSac.class, "tinyWormEggSac", id++, this, 64, 20, false); // id 40
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityWallLamprey.class, "wallLamprey", id++, this, 64, 3, true); // id 41
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntitySludgeWallJet.class, "sludgeWallJet", id++, this, 64, 10, true); // id 42
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet.class, "triggeredSludgeWallJet", id++, this, 64, 3, true); // id 43
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityWallLivingRoot.class, "wallLivingRoot", id++, this, 64, 3, true); // id 44
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntitySplodeshroom.class, "splodeshroom", id++, this, 64, 3, true); // id 45
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityCryptCrawler.class, "cryptCrawler", id++, this, 64, 3, true); // id 46
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock.class, "triggeredFallingBlock", id++, this, 64, 20, false); // id 47
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityCCGroundSpawner.class, "ccGroundSpawner", id++, this, 64, 20, false); // id 48
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityMovingWall.class, "movingWall", id++, this, 64, 1, true); // id 49
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityAshSprite.class, "ashSprite", id++, this, 64, 3, true); // id 50
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityBarrishee.class, "barrishee", id++, this, 80, 3, true); // id 51
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityDecayPitTarget.class, "decayPitTarget", id++, this, 128, 3, false); // id 52
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntitySludgeJet.class, "sludgeJet", id++, this, 64, 20, false); // id 53
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityLargeSludgeWorm.class, "largeSludgeWorm", id++, this, 64, 3, true); // id 54
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntitySludgeMenace.class, "sludgeMenace", id++, this, 128, 2, true); // id 55
        EntityRegistry.registerModEntity(wod.blbackport.content.ItemFrames.Frame.class, "itemFrame", id++, this, 160, Integer.MAX_VALUE, false); // id 56
        EntityRegistry.registerModEntity(wod.blbackport.block.Puffshroom.SporeJet.class, "sporeJet", id++, this, 64, 20, false); // id 57
        wod.blbackport.content.ChiromawPets.register(id++, id++); // 0.112: hatchling id 58, tame chiromaw id 59
        wod.blbackport.content.DraetonItems.register(id++, id++, id++, id++); // 0.116: Draeton 60, chiromaw puller 61, firefly puller 62; 0.120: dragonfly puller 63
        wod.blbackport.block.Simulacrum.registerEntities(id++, id++); // 0.127: false experience orb 64, resurrection 65
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityThem.class, "them", id++, this, 80, 3, true); // 0.128: id 66
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityEmberlingTame.class, "emberlingTame", id++, this, 64, 3, true); // 0.137: id 67
        EntityRegistry.registerModEntity(wod.blbackport.entity.dungeon.EntityWormGroundSpawner.class, "wormGroundSpawner", id++, this, 64, 20, false); // 0.141: id 68
        EntityRegistry.registerModEntity(wod.blbackport.entity.EntityBLLightningBolt.class, "blLightningBolt", id++, this, 256, 20, false); // 0.143: id 69
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.entity.EntityEmberlingTame.Taming());
        wod.blbackport.network.BLBNetwork.init();
        sludgeWormEggSac = new wod.blbackport.item.ItemSludgeWormEggSac();
        GameRegistry.registerItem(sludgeWormEggSac, "sludgeWormEggSac");
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.world.gen.mud.SludgeDungeonSpawner());
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.world.BloodSkyPits()); // 0.139
        wod.blbackport.world.EventWeather eventWeather = new wod.blbackport.world.EventWeather(); // 0.141
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(eventWeather);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(eventWeather);
        wod.blbackport.world.gen.SpiritTreeEvents spiritTreeEvents = new wod.blbackport.world.gen.SpiritTreeEvents();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(spiritTreeEvents);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(spiritTreeEvents);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.world.gen.mud.SludgeDungeons.Events()); // dungeon guard
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new wod.blbackport.block.ClimbableBricksEvents()); // climbing the rung bricks
        wod.blbackport.entity.EntityChiromawGreeblingRider.MATRIARCH = wod.blbackport.entity.EntityChiromawMatriarch.class;
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.entity.SwarmedState()); // swarmed players, both sides
        rootPod = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportSapling("rootPod", "root_pod",
                new wod.blbackport.world.gen.WorldGenRootPodRoots()), "rootPod");
        // egg meta = mod entity id
        ItemSpawnEggBL.register(0, EntityEmberlingShaman.class, "emberlingShaman", 10763054, 3740177);
        ItemSpawnEggBL.register(2, EntityBoulderSprite.class, "boulderSprite", 7968377, 8884785);
        ItemSpawnEggBL.register(3, wod.blbackport.entity.EntityRootSprite.class, "rootSprite", 6116157, 9409835);
        ItemSpawnEggBL.register(4, wod.blbackport.entity.EntityBubblerCrab.class, "bubblerCrab", 14210507, 13068588);
        ItemSpawnEggBL.register(6, wod.blbackport.entity.EntityAnadia.class, "anadia", 6120250, 11877679);
        ItemSpawnEggBL.register(7, wod.blbackport.entity.EntityOlm.class, "olm", 15259832, 15178619);
        ItemSpawnEggBL.register(8, wod.blbackport.entity.EntityCaveFish.class, "caveFish", 16744448, 15132390);
        ItemSpawnEggBL.register(9, wod.blbackport.entity.EntityFreshwaterUrchin.class, "freshwaterUrchin", 6368814, 1259071);
        ItemSpawnEggBL.register(10, wod.blbackport.entity.EntityRockSnot.class, "rockSnot", 12892123, 2949120);
        ItemSpawnEggBL.register(12, wod.blbackport.entity.EntityJellyfish.class, "jellyfish", 16772069, 16732267);
        ItemSpawnEggBL.register(13, wod.blbackport.entity.EntityJellyfishCave.class, "jellyfishCave", 14745590, 8191999);
        ItemSpawnEggBL.register(15, wod.blbackport.entity.EntityGreebling.class, "greebling", 8172202, 12808812);
        ItemSpawnEggBL.register(16, wod.blbackport.entity.EntityGreeblingCoracle.class, "greeblingCoracle", 8172202, 12808812);
        ItemSpawnEggBL.register(18, wod.blbackport.entity.EntityShambler.class, "shambler", 7697781, 11050068);
        ItemSpawnEggBL.register(19, wod.blbackport.entity.EntityStalker.class, "stalker", 3355443, 12961221);
        ItemSpawnEggBL.register(20, wod.blbackport.entity.EntitySwarm.class, "swarm", 4864044, 9474192);
        ItemSpawnEggBL.register(21, wod.blbackport.entity.EntitySmollSludge.class, "smollSludge", 3355443, 6052956);
        ItemSpawnEggBL.register(22, wod.blbackport.entity.EntityEmberlingWild.class, "wildEmberling", 10763054, 16753920);
        ItemSpawnEggBL.register(23, wod.blbackport.entity.EntityChiromawGreeblingRider.class, "chiromawGreeblingRider", 3881787, 8172202);
        ItemSpawnEggBL.register(26, wod.blbackport.entity.EntityChiromawMatriarch.class, "chiromawMatriarch", 3881787, 10893058);
        ItemSpawnEggBL.register(30, wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge.class, "spiritTreeFaceLarge", 4011812, 13434624);
        ItemSpawnEggBL.register(31, wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmall.class, "spiritTreeFaceSmall", 4011812, 10066329);
        ItemSpawnEggBL.register(37, wod.blbackport.entity.dungeon.EntityMovingSpawnerHole.class, "movingSpawnerHole", 3156001, 6837827);
        ItemSpawnEggBL.register(38, wod.blbackport.entity.dungeon.EntitySludgeWorm.class, "sludgeWorm", 6895646, 3549971);
        ItemSpawnEggBL.register(39, wod.blbackport.entity.dungeon.EntityTinySludgeWorm.class, "tinySludgeWorm", 6895646, 9864012);
        ItemSpawnEggBL.register(40, wod.blbackport.entity.dungeon.EntityTinyWormEggSac.class, "tinyWormEggSac", 3160139, 9864012);
        ItemSpawnEggBL.register(41, wod.blbackport.entity.dungeon.EntityWallLamprey.class, "wallLamprey", 5263440, 10506797);
        ItemSpawnEggBL.register(43, wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet.class, "triggeredSludgeWallJet", 5263440, 16754483);
        ItemSpawnEggBL.register(44, wod.blbackport.entity.dungeon.EntityWallLivingRoot.class, "wallLivingRoot", 5848874, 3285533);
        ItemSpawnEggBL.register(45, wod.blbackport.entity.dungeon.EntitySplodeshroom.class, "splodeshroom", 8442031, 13421704);
        ItemSpawnEggBL.register(46, wod.blbackport.entity.dungeon.EntityCryptCrawler.class, "cryptCrawler", 3878953, 8418662);
        ItemSpawnEggBL.register(50, wod.blbackport.entity.dungeon.EntityAshSprite.class, "ashSprite", 6052956, 15102498);
        ItemSpawnEggBL.register(51, wod.blbackport.entity.dungeon.EntityBarrishee.class, "barrishee", 4471595, 13341503);
        ItemSpawnEggBL.register(54, wod.blbackport.entity.dungeon.EntityLargeSludgeWorm.class, "largeSludgeWorm", 5848874, 8218697);
        ItemSpawnEggBL.register(55, wod.blbackport.entity.dungeon.EntitySludgeMenace.class, "sludgeMenace", 4207660, 8217139);

        proxy.preInit(config);
        wod.blbackport.world.BiomeRaisedIsles.register(); // stage 4A
        compactedMud = GameRegistry.registerBlock(new wod.blbackport.block.BlockCompactedMud(), "compactedMud"); // stage 6: Sludge Plains Clearing top
        wod.blbackport.content.MudDungeonBlocks.register(); // stage 6: Sludge Worm Dungeon blocks (part 2a)
        wod.blbackport.block.DungeonModelBlocks.register(); // part 2b-1: candles, support beams, brazier
        wod.blbackport.block.BeamBlocks.register(); // part 4: light tower puzzle
        wod.blbackport.block.DecayPitBlocks.register(); // part 7: decay pit
        wod.blbackport.content.DungeonHerbs.register(); // 0.95: herbs of the dungeon plants
        wod.blbackport.content.Silk.register(); // 0.99: silk grubs, moth house, silk mask, infested bushes
        wod.blbackport.content.Dyes.register(); // 0.102: dyes and coloured decor
        wod.blbackport.block.ColoredDecor.register();
        wod.blbackport.block.Barrels.register(); // 0.103: lattices, barrels
        wod.blbackport.content.ItemFrames.register();
        wod.blbackport.block.WindChime.register(); // 0.104: wind chime
        wod.blbackport.block.Censer.register(); // 0.105: censer
        wod.blbackport.block.Puffshroom.register(); // 0.106: puffshroom, smouldering peat
        wod.blbackport.block.BlockPeatSmouldering.register();
        wod.blbackport.block.Waystone.register(); // 0.107: menhirs and bone wayfinder
        wod.blbackport.block.Simulacrum.register(); // 0.127: simulacrum effects
        wod.blbackport.block.OfferingTable.register(); // 0.131: offering table (the statue's window)
        wod.blbackport.content.BLFoods.register(); // 0.101: snail eggs, mire scramble, petal salad, sushi
        wod.blbackport.block.AmateBlocks.register(); // 0.100: amate paper lanterns and panes, silt glass lantern
        wod.blbackport.block.MudLootPots.register(); // part 2b-3: mud loot pots
        wod.blbackport.world.BiomeClearings.INSTANCE.register(); // stage 6: clearing sub-biomes
        // stage 6: Spirit Tree blocks
        spiritTreeLog = GameRegistry.registerBlock(new wod.blbackport.block.BlockSpiritTreeLog(), "spiritTreeLog");
        spiritTreeLeavesTop = GameRegistry.registerBlock(new wod.blbackport.block.BlockSpiritTreeLeaves(wod.blbackport.block.BlockSpiritTreeLeaves.TOP), "spiritTreeLeavesTop");
        spiritTreeLeavesMiddle = GameRegistry.registerBlock(new wod.blbackport.block.BlockSpiritTreeLeaves(wod.blbackport.block.BlockSpiritTreeLeaves.MIDDLE), "spiritTreeLeavesMiddle");
        spiritTreeLeavesBottom = GameRegistry.registerBlock(new wod.blbackport.block.BlockSpiritTreeLeaves(wod.blbackport.block.BlockSpiritTreeLeaves.BOTTOM), "spiritTreeLeavesBottom");
        spreadingRottenLog = GameRegistry.registerBlock(new wod.blbackport.block.BlockSpreadingRottenLog(), "spreadingRottenLog");
        spiritFruit = new wod.blbackport.item.ItemSpiritFruit();
        GameRegistry.registerItem(spiritFruit, "spiritFruit");
        sapSpit = new Item().setUnlocalizedName(MODID + ".sapSpit").setTextureName(MODID + ":sap_spit").setCreativeTab(thebetweenlands.creativetabs.BLCreativeTabs.items);
        GameRegistry.registerItem(sapSpit, "sapSpit");
        net.minecraftforge.oredict.OreDictionary.registerOre("logWood", spiritTreeLog);
        // stage 6: Spirit Tree loot (masks, sapling of the small spirit tree with a tamed face)
        spiritTreeFaceLargeMask = new wod.blbackport.item.ItemSpiritTreeFaceMask(true);
        GameRegistry.registerItem(spiritTreeFaceLargeMask, "spiritTreeFaceLargeMask");
        spiritTreeFaceSmallMask = new wod.blbackport.item.ItemSpiritTreeFaceMask(false);
        GameRegistry.registerItem(spiritTreeFaceSmallMask, "spiritTreeFaceSmallMask");
        spiritTreeFaceSmallMaskAnimated = new wod.blbackport.item.ItemSpiritTreeFaceMaskSmallAnimated();
        GameRegistry.registerItem(spiritTreeFaceSmallMaskAnimated, "spiritTreeFaceSmallMaskAnimated");
        thebetweenlands.recipes.misc.AnimatorRecipe.addRecipe(new thebetweenlands.recipes.misc.AnimatorRecipe(
                new ItemStack(spiritTreeFaceSmallMask), 24, 24, new ItemStack(spiritTreeFaceSmallMaskAnimated))); // 1.12: fuel 24, life 24
        spiritTreeSapling = GameRegistry.registerBlock(new wod.blbackport.block.BlockBackportSapling("spiritTreeSapling", "spirit_tree/sapling",
                new wod.blbackport.world.gen.WorldGenSmallSpiritTree()), wod.blbackport.item.ItemBlockRare.class, "spiritTreeSapling");
        net.minecraftforge.oredict.OreDictionary.registerOre("treeSapling", spiritTreeSapling);
        if (wod.blbackport.shield.BLShields.available()) wod.blbackport.shield.BLShields.addLateRecipes();
        wod.blbackport.content.DraetonItems.addRecipes(); // 0.116
        if (config.hasChanged()) config.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init();
        cpw.mods.fml.common.network.NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler()); // 0.109: censer window
        if (cpw.mods.fml.common.Loader.isModLoaded("Waila")) {
            cpw.mods.fml.common.event.FMLInterModComms.sendMessage("Waila", "register", "wod.blbackport.compat.WailaMothHouse.register");
        }
    }

    @Mod.EventHandler
    public void serverStarting(cpw.mods.fml.common.event.FMLServerStartingEvent event) {
        event.registerServerCommand(new wod.blbackport.world.gen.SpiritTreeEvents.Command());
        event.registerServerCommand(new wod.blbackport.world.LocateCommand());
        event.registerServerCommand(new wod.blbackport.content.ChiromawPets.Command()); // 0.113
        event.registerServerCommand(new wod.blbackport.world.gen.mud.SludgeDungeonCommand());
    }

    @Mod.EventHandler
    public void serverAboutToStart(cpw.mods.fml.common.event.FMLServerAboutToStartEvent event) {
        wod.blbackport.world.ForeignSpawnCleanup.run();
        wod.blbackport.world.BiomeRaisedIsles.checkStillRegistered();
        wod.blbackport.world.BiomeClearings.INSTANCE.checkStillRegistered();
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        wod.blbackport.content.DungeonHerbs.postInit(); // mortar recipes and aspects of the dungeon herbs
        wod.blbackport.content.Dyes.recipes();
        wod.blbackport.block.ColoredDecor.recipes();
        wod.blbackport.content.ItemFrames.recipes();
        wod.blbackport.entity.dungeon.EntityMovingWall.initUnbreakable();
        // BL's item tab sorts by Ordering.explicit(BLItemRegistry.ITEMS) and crashes on any item not in that list
        // (IncomparableValueException); the submod's items in that tab are appended to it
        // WoD: client only (getCreativeTab does not exist on a dedicated server; the list is used by the creative tab and texture stitching)
        if (event.getSide().isClient()) for (Object o : Item.itemRegistry) { // itemRegistry
            Item item = (Item) o;
            GameRegistry.UniqueIdentifier id = GameRegistry.findUniqueIdentifierFor(item);
            // corrodible items too: BL gives corrosion icons (CorrosionTextureStitchHandler) only to items in that list
            if (id != null && MODID.equals(id.modId) && (item.getCreativeTab() == BLCreativeTabs.items // getCreativeTab
                    || item instanceof thebetweenlands.items.ICorrodible)
                    && !thebetweenlands.items.BLItemRegistry.ITEMS.contains(item)) {
                thebetweenlands.items.BLItemRegistry.ITEMS.add(item);
            }
        }
        BLSpawns.addSpawns();
    }
}
