package wod.blbackport;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import wod.blbackport.client.particle.ParticleEntitySwirl;
import wod.blbackport.client.particle.ParticleSprites;
import wod.blbackport.client.render.RenderBoulderSprite;
import wod.blbackport.client.render.RenderEmberlingShaman;
import wod.blbackport.client.render.RenderNothing;
import wod.blbackport.compat.BetweenlandsShaderCleanup;
import wod.blbackport.compat.BetweenlandsShaderTweaks;
import wod.blbackport.entity.EntityBoulderSprite;
import wod.blbackport.entity.EntityEmberlingShaman;
import wod.blbackport.entity.EntityFlameJet;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(Configuration config) {
        MinecraftForge.EVENT_BUS.register(new ParticleSprites());
        MinecraftForge.EVENT_BUS.register(new wod.blbackport.client.SoundNameFix()); // wod.20
        int renderId = RenderingRegistry.getNextAvailableRenderId();
        wod.blbackport.block.BlockPebblePile.renderId = renderId;
        wod.blbackport.block.BlockLootUrn.renderId = renderId;
        wod.blbackport.block.BlockSimulacrum.renderId = renderId;
        wod.blbackport.block.DungeonModelBlocks.renderId = renderId;
        wod.blbackport.block.ColoredDecor.canvasRenderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new wod.blbackport.block.ColoredDecor.CanvasPanel.Renderer());
        wod.blbackport.block.BlockMudBricksClimbable.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new wod.blbackport.block.BlockMudBricksClimbable.Renderer());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BlockSpikeTrap.Tile.class, new wod.blbackport.client.render.RenderSpikeTrap());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.OfferingTable.Tile.class, new wod.blbackport.client.render.RenderOfferingTable()); // 0.133
        RenderingRegistry.registerBlockHandler(new wod.blbackport.client.render.BakedBlockRenderer(renderId));
        int leavesId = RenderingRegistry.getNextAvailableRenderId();
        wod.blbackport.block.BlockSpiritTreeLeaves.renderId = leavesId;
        RenderingRegistry.registerBlockHandler(new wod.blbackport.client.render.SpiritLeavesRenderer(leavesId));
        BetweenlandsShaderTweaks.init(config);
        wod.blbackport.client.BLFogTweaks.loadConfig(config); // 0.140
        wod.blbackport.client.BLRain.loadConfig(config); // 0.142
        BetweenlandsShaderCleanup.init();
    }

    @Override
    public void init() {
        wod.blbackport.block.MudLootPots.registerClient(); // blocks are registered after proxy.preInit
        wod.blbackport.client.render.RenderDungeonDoorRunes doorRenderer = new wod.blbackport.client.render.RenderDungeonDoorRunes();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BlockDungeonDoorRunes.Tile.class, doorRenderer);
        wod.blbackport.client.render.RenderBeams beams = new wod.blbackport.client.render.RenderBeams();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BeamBlocks.TileOrigin.class, beams);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.Barrels.Tile.class, new wod.blbackport.block.Barrels.Renderer());
        wod.blbackport.block.WindChime.Renderer chime = new wod.blbackport.block.WindChime.Renderer();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.WindChime.Tile.class, chime);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(wod.blbackport.block.WindChime.windChime), chime);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.Puffshroom.Tile.class, new wod.blbackport.block.Puffshroom.Renderer());
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.Waystone.Tile.class, new wod.blbackport.block.Waystone.Renderer());
        wod.blbackport.client.render.RenderMothHouse mothHouse = new wod.blbackport.client.render.RenderMothHouse();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BlockMothHouse.Tile.class, mothHouse);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(wod.blbackport.content.Silk.mothHouse), mothHouse);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BeamBlocks.TileRelay.class, beams);
        wod.blbackport.client.render.RenderDecayPit decayPit = new wod.blbackport.client.render.RenderDecayPit();
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.DecayPitBlocks.TileControl.class, decayPit);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.DecayPitBlocks.TileHangingChain.class, decayPit);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.DecayPitBlocks.TileGroundChain.class, decayPit);
        cpw.mods.fml.client.registry.ClientRegistry.bindTileEntitySpecialRenderer(wod.blbackport.block.BlockDungeonDoorCombination.Tile.class, doorRenderer);
        for (net.minecraft.block.Block b : new net.minecraft.block.Block[]{wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunes, wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesMimic, wod.blbackport.block.DungeonModelBlocks.dungeonDoorRunesCrawler})
            net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(net.minecraft.item.Item.getItemFromBlock(b), doorRenderer);
        RenderingRegistry.registerEntityRenderingHandler(EntityEmberlingShaman.class, new RenderEmberlingShaman());
        // without its own renderer an EntityLiving would get the white box of RenderEntity
        RenderingRegistry.registerEntityRenderingHandler(EntityFlameJet.class, new RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.block.Puffshroom.SporeJet.class, new RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(EntityBoulderSprite.class, new RenderBoulderSprite());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityRootSprite.class, new wod.blbackport.client.render.RenderRootSprite());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityBubblerCrab.class, new wod.blbackport.client.render.RenderBubblerCrab());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityBubblerCrabBubble.class, new wod.blbackport.client.render.RenderBubblerCrabBubble());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityAnadia.class, new wod.blbackport.client.render.RenderAnadia());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityOlm.class, new wod.blbackport.client.render.RenderOlm());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityCaveFish.class, new wod.blbackport.client.render.RenderCaveFish());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityFreshwaterUrchin.class, new wod.blbackport.client.render.RenderFreshwaterUrchin());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityRockSnot.class, new wod.blbackport.client.render.RenderRockSnot());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityRockSnotTendril.class, new wod.blbackport.client.render.RenderRockSnotTendril());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityJellyfishCave.class, new wod.blbackport.client.render.RenderJellyfish(true));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityJellyfish.class, new wod.blbackport.client.render.RenderJellyfish(false));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityGlowingGoop.class, new wod.blbackport.client.render.RenderGlowingGoop());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityGreebling.class, new wod.blbackport.client.render.RenderGreebling());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityGreeblingCoracle.class, new wod.blbackport.client.render.RenderGreeblingCoracle());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityShambler.class, new wod.blbackport.client.render.RenderShambler());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityMovingSpawnerHole.class, new wod.blbackport.client.render.RenderWallHole.SpawnerHole());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntitySludgeWorm.class, new wod.blbackport.client.render.RenderSludgeWorm());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityTinySludgeWorm.class, new wod.blbackport.client.render.RenderSludgeWorm.Tiny());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityTinyWormEggSac.class, new wod.blbackport.client.render.RenderTinyWormEggSac());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityWallLamprey.class, new wod.blbackport.client.render.RenderWallLamprey());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntitySludgeWallJet.class, new wod.blbackport.client.render.RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet.class, new wod.blbackport.client.render.RenderTriggeredSludgeWallJet());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityWallLivingRoot.class, new wod.blbackport.client.render.RenderWallLivingRoot());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntitySplodeshroom.class, new wod.blbackport.client.render.RenderSplodeshroom());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityCryptCrawler.class, new wod.blbackport.client.render.RenderCryptCrawler());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityTriggeredFallingBlock.class, new wod.blbackport.client.render.RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityCCGroundSpawner.class, new wod.blbackport.client.render.RenderCCGroundSpawner());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityWormGroundSpawner.class, new wod.blbackport.client.render.RenderCCGroundSpawner()); // 0.141
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityMovingWall.class, new wod.blbackport.client.render.RenderMovingWall());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityAshSprite.class, new wod.blbackport.client.render.RenderAshSprite());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityBarrishee.class, new wod.blbackport.client.render.RenderBarrishee());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityDecayPitTarget.class, new wod.blbackport.client.render.RenderDecayPitTarget());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntitySludgeJet.class, new wod.blbackport.client.render.RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntityLargeSludgeWorm.class, new wod.blbackport.client.render.RenderLargeSludgeWorm());
        // stage 7: boss music (spirit tree, Barrishee, Sludge Menace) is played by the Betweenlands music ticker (IEntityMusic), not SpiritTreeMusic
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.dungeon.EntitySludgeMenace.class, new wod.blbackport.client.render.RenderSludgeMenace());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityStalker.class, new wod.blbackport.client.render.RenderStalker());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntitySwarm.class, new wod.blbackport.client.render.RenderSwarm());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntitySmollSludge.class, new wod.blbackport.client.render.RenderSmollSludge());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityEmberlingWild.class, new wod.blbackport.client.render.RenderEmberlingWild());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawGreeblingRider.class, new wod.blbackport.client.render.RenderChiromawGreeblingRider());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityBetweenstonePebble.class, new net.minecraft.client.renderer.entity.RenderSnowball(WoDBetweenlandsBackport.betweenstonePebble));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityGreeblingVolarpadFloater.class, new wod.blbackport.client.render.RenderGreeblingVolarpadFloater());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawMatriarch.class, new wod.blbackport.client.render.RenderChiromawMatriarch());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawBarb.class, new wod.blbackport.client.render.RenderChiromawBarb());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawDroppings.class, new wod.blbackport.client.render.RenderChiromawDroppings());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawEgg.class, new wod.blbackport.client.render.RenderChiromawEgg());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawHatchling.class, new wod.blbackport.client.render.RenderChiromawHatchling()); // 0.112
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityChiromawTame.class, new wod.blbackport.client.render.RenderChiromawTame());
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.client.ChiromawJumpClient());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.draeton.EntityDraeton.class, new wod.blbackport.client.render.RenderDraeton()); // 0.116
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(wod.blbackport.content.DraetonItems.draeton, new wod.blbackport.client.render.RenderDraeton.ItemRenderer());
        wod.blbackport.client.render.RenderDraeton.UpgradeItemRenderer upgradeRenderer = new wod.blbackport.client.render.RenderDraeton.UpgradeItemRenderer(); // 0.124
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(wod.blbackport.content.DraetonItems.upgradeAnchor, upgradeRenderer);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(wod.blbackport.content.DraetonItems.upgradeFurnace, upgradeRenderer);
        net.minecraftforge.client.MinecraftForgeClient.registerItemRenderer(wod.blbackport.content.DraetonItems.upgradeCrafting, upgradeRenderer);
        wod.blbackport.client.DraetonClient draetonClient = new wod.blbackport.client.DraetonClient();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(draetonClient);
        MinecraftForge.EVENT_BUS.register(draetonClient); // 0.119: FOV
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntitySpiritTreeFaceLarge.class, new wod.blbackport.client.render.RenderSpiritTreeFace(true));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntityTamedSpiritTreeFace.class, new wod.blbackport.client.render.RenderSpiritTreeFace(false));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.content.ItemFrames.Frame.class, new wod.blbackport.client.render.RenderBLItemFrame());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntitySpiritTreeFaceMask.class, new wod.blbackport.client.render.RenderSpiritTreeFaceMask());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntitySpiritTreeFaceSmall.class, new wod.blbackport.client.render.RenderSpiritTreeFace(false));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntitySapSpit.class, new net.minecraft.client.renderer.entity.RenderSnowball(WoDBetweenlandsBackport.sapSpit));
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.block.Simulacrum.FalseXPOrb.class, new net.minecraft.client.renderer.entity.RenderXPOrb()); // 0.127
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.block.Simulacrum.Resurrection.class, new wod.blbackport.client.render.RenderNothing());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityThem.class, new wod.blbackport.client.render.RenderThem()); // 0.128
        wod.blbackport.client.ThemEffects themEffects = new wod.blbackport.client.ThemEffects();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(themEffects);
        MinecraftForge.EVENT_BUS.register(themEffects);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.client.SimulacrumHum()); // 0.132
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.client.BLAmbientSounds()); // 0.137
        wod.blbackport.client.LightningArcs arcs = new wod.blbackport.client.LightningArcs(); // 0.143
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(arcs);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(arcs);
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityBLLightningBolt.class, new wod.blbackport.client.render.RenderNothing());
        wod.blbackport.client.BLRain blRain = new wod.blbackport.client.BLRain(); // 0.142
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(blRain);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(blRain);
        wod.blbackport.client.BLFogTweaks fogTweaks = new wod.blbackport.client.BLFogTweaks(); // 0.140
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(fogTweaks);
        MinecraftForge.EVENT_BUS.register(fogTweaks);
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.EntityEmberlingTame.class, new wod.blbackport.client.render.RenderEmberlingTame()); // 0.137
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntitySpikeWave.class, new wod.blbackport.client.render.RenderSpikeWave());
        RenderingRegistry.registerEntityRenderingHandler(wod.blbackport.entity.spirit.EntityRootGrabber.class, new wod.blbackport.client.render.RenderRootGrabber());
        wod.blbackport.client.particle.SwarmParticles.Handler swarmFx = new wod.blbackport.client.particle.SwarmParticles.Handler();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(swarmFx);
        MinecraftForge.EVENT_BUS.register(swarmFx);
        wod.blbackport.client.SwarmOverlay swarmOverlay = new wod.blbackport.client.SwarmOverlay();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(swarmOverlay);
        MinecraftForge.EVENT_BUS.register(swarmOverlay);
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(new wod.blbackport.client.GreeblingMusic());
        wod.blbackport.client.particle.SonicScreamFX.Handler screech = new wod.blbackport.client.particle.SonicScreamFX.Handler();
        cpw.mods.fml.common.FMLCommonHandler.instance().bus().register(screech);
        MinecraftForge.EVENT_BUS.register(screech);
        if (cpw.mods.fml.common.Loader.isModLoaded("battlegear2")) wod.blbackport.shield.BLShieldsClient.register();
        wod.blbackport.client.model.BlockModels.init(); // bake before the chunk builder threads ask for them
    }

    @Override
    public boolean isLocalPlayer(net.minecraft.entity.player.EntityPlayer player) {
        return player == Minecraft.getMinecraft().thePlayer;
    }

    @Override
    public void updateSwarmClient(wod.blbackport.entity.EntitySwarm swarm) {
        wod.blbackport.client.particle.SwarmParticles.update(swarm);
    }

    @Override
    public void playGreeblingFall(final wod.blbackport.entity.EntityGreeblingVolarpadFloater floater) {
        // 1.12 GreeblingFallSound: plays at the floater while it floats, once
        Minecraft.getMinecraft().getSoundHandler().playSound(new net.minecraft.client.audio.MovingSound(
                new net.minecraft.util.ResourceLocation(WoDBetweenlandsBackport.MODID, "greebling.fall")) {
            {
                this.volume = 1.0F;
                this.xPosF = (float) floater.posX;
                this.yPosF = (float) floater.posY;
                this.zPosF = (float) floater.posZ;
            }

            @Override
            public void update() {
                if (floater.isDead || !floater.isFloating()) {
                    this.donePlaying = true;
                    return;
                }
                this.xPosF = (float) floater.posX;
                this.yPosF = (float) floater.posY;
                this.zPosF = (float) floater.posZ;
            }
        });
    }

    @Override
    public void spawnDroppingsDrips(wod.blbackport.entity.EntityChiromawDroppings e) {
        wod.blbackport.client.particle.ChiromawDroppingsFX.drips(e);
    }

    @Override
    public void spawnDroppingsCloud(wod.blbackport.entity.EntityChiromawDroppings e) {
        wod.blbackport.client.particle.ChiromawDroppingsFX.cloud(e);
    }

    @Override
    public void spawnSonicScream(net.minecraft.entity.EntityLivingBase stalker, int screechingTicks) {
        wod.blbackport.client.particle.SonicScreamFX.spawnScreech(stalker, screechingTicks);
    }

    @Override
    public void spawnEmberSwirl(Entity entity, float scale) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.particleSetting == 2) return; // particles: minimal
        ParticleEntitySwirl p = new ParticleEntitySwirl(entity.worldObj, entity.posX, entity.posY,
                entity.posZ, 400, scale, 0.0F, entity, ParticleSprites.emberSwirl);
        mc.effectRenderer.addEffect(p);
    }
}
