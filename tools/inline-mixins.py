"""WoD step 1: the late mixins of WoDBetweenlandsBackport 0.150 into the Betweenlands sources, as direct code changes.
Each edit asserts that its anchor exists exactly once. Run once: python -I tools/inline-mixins.py
"""
import os

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'main', 'java', 'thebetweenlands') + os.sep
done = []


def edit(path, pairs):
    p = R + path
    s = open(p, encoding='utf-8').read()
    for a, b in pairs:
        n = s.count(a)
        assert n == 1, (path, n, a[:80])
        s = s.replace(a, b)
    open(p, 'w', encoding='utf-8', newline='').write(s)
    done.append(path)


T = 'wod.blbackport.compat.BLTweaks'
S = 'wod.blbackport.compat.BetweenlandsShaderTweaks'

# MixinBLFireflyLight
edit('entities/mobs/EntityFirefly.java', [(
    'world.setLightValue(EnumSkyBlock.Block, x, y, z, 15);',
    'world.setLightValue(EnumSkyBlock.Block, x, y, z, ' + T + '.fireflyLight); // WoD: config, was 15')])

# MixinBLLightingUtil
edit('utils/LightingUtil.java', [(
    '\tpublic void setLighting(int lighting) {\n',
    '\tpublic void setLighting(int lighting) {\n\t\tlighting = ' + S + '.fullbright(lighting); // WoD: capped under a shaderpack\n')])

# MixinBLThunderstormRegistry
edit('world/events/EnvironmentEventRegistry.java', [(
    '\t\tregister(SPOOPY);\n\t}',
    '\t\tregister(SPOOPY);\n\t\tregister(new wod.blbackport.world.EventThunderstorm(this)); // WoD: 1.12 thunderstorm\n\t}')])

# MixinBLWorldDataName
edit('world/storage/world/BetweenlandsWorldData.java', [(
    'super(ModInfo.ID + ":worldData");',
    'super(ModInfo.ID + "_worldData"); // WoD: no colon, it is the file name (Hodgepodge threaded saving on Windows)')])

# MixinBLGenLayerClearings
edit('world/genlayer/GenLayerBetweenlands.java', [(
    '    public static GenLayer[] initializeAllBiomeGenerators(long seed, WorldType worldType) {\n',
    '    /** WoD: the chain with the 3.9.6 clearing branches (wod.blbackport.world.layer.ClearingLayers). */\n'
    '    public static GenLayer[] initializeAllBiomeGenerators(long seed, WorldType worldType) {\n'
    '        return wod.blbackport.world.layer.ClearingLayers.build(seed, worldType);\n'
    '    }\n\n'
    '    /** The original 1.7.10 chain (ClearingLayers rebuilds it with the same layers and seeds). */\n'
    '    public static GenLayer[] initializeAllBiomeGeneratorsOriginal(long seed, WorldType worldType) {\n')])

# MixinBLWaterWeedsHeight (only the kelp height can get a non-positive bound: floating island ponds above the layer height)
edit('world/biomes/decorators/DecorationHelper.java', [(
    'for(int yo = 1; yo < this.rand.nextInt(WorldProviderBetweenlands.LAYER_HEIGHT - by + 1); yo++) {',
    'for(int yo = 1; yo < (WorldProviderBetweenlands.LAYER_HEIGHT - by + 1 > 0 ? this.rand.nextInt(WorldProviderBetweenlands.LAYER_HEIGHT - by + 1) : 0); yo++) { // WoD: no kelp above the layer height')])

# MixinBLRottenTreeIvy
edit('world/feature/trees/WorldGenSmallWeedWoodTree.java', [(
    '\tprivate void addVines(World world, Random rand, int x, int y, int z, int meta) {\n',
    '\tprivate void addVines(World world, Random rand, int x, int y, int z, int meta) {\n'
    '\t\tif (!wod.blbackport.world.BackportDecorator.rottenTreeIvy) return; // WoD: ivy only on half of the 1.12 rotten trees\n')])

# MixinBLGenericOreOpaque
edit('blocks/ores/BlockGenericOre.java', [(
    '\tpublic boolean isOpaqueCube() {\n\t\treturn false;\n\t}',
    '\tpublic boolean isOpaqueCube() {\n\t\treturn true; // WoD: full cube with opaque textures (was false: ores seen through the ground)\n\t}')])

# MixinBLPeatSmoulder + MixinBLMireWalking$PeatSilt (peat)
edit('blocks/terrain/BlockPeat.java', [(
    '\tpublic void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {\n',
    '\t/** WoD (1.12): fire on peat that goes out leaves it smouldering. */\n'
    '\t@Override\n'
    '\tpublic void onNeighborBlockChange(World w, int x, int y, int z, net.minecraft.block.Block changed) {\n'
    '\t\tif (w.isRemote || wod.blbackport.block.BlockPeatSmouldering.smouldering == null || changed == null) return;\n'
    '\t\tif (changed.getMaterial() == net.minecraft.block.material.Material.fire && w.getBlock(x, y + 1, z).getMaterial() != net.minecraft.block.material.Material.fire) {\n'
    '\t\t\tw.setBlock(x, y, z, wod.blbackport.block.BlockPeatSmouldering.smouldering);\n'
    '\t\t}\n'
    '\t}\n\n'
    '\tpublic void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {\n'
    '\t\tif (wod.blbackport.item.ItemMireWalkingRing.wornRing(entity) != null) return; // WoD: Ring of Mire Walking\n')])

# MixinBLMireWalking$PeatSilt (silt)
edit('blocks/terrain/BlockSilt.java', [(
    '    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {\n',
    '    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {\n'
    '        if (wod.blbackport.item.ItemMireWalkingRing.wornRing(entity) != null) return; // WoD: Ring of Mire Walking\n')])

# MixinBLMireWalking$Mud
edit('blocks/terrain/BlockMud.java', [(
    '\tpublic boolean canEntityWalkOnMud(Entity entity) {\n',
    '\tpublic boolean canEntityWalkOnMud(Entity entity) {\n'
    '\t\tif (wod.blbackport.item.ItemMireWalkingRing.wornRing(entity) != null) return true; // WoD: Ring of Mire Walking\n')])

# MixinBLFoodRotting
edit('event/player/OverworldItemEventHandler.java', [(
    '\tpublic boolean isRotting(ItemStack stack) {\n',
    '\tpublic boolean isRotting(ItemStack stack) {\n'
    '\t\tif (stack != null && stack.getItem() != null) { // WoD: food of the backport does not rot\n'
    '\t\t\tcpw.mods.fml.common.registry.GameRegistry.UniqueIdentifier id = cpw.mods.fml.common.registry.GameRegistry.findUniqueIdentifierFor(stack.getItem());\n'
    '\t\t\tif (id != null && wod.blbackport.WoDBetweenlandsBackport.MODID.equals(id.modId)) return false;\n'
    '\t\t}\n')])

# MixinBLChunkProviderGiantRoots
edit('world/ChunkProviderBetweenlands.java', [(
    '\t\tChunk chunk = new Chunk(this.worldObj, chunkBlocks, blockMeta, x, z);',
    '\t\t// WoD: 1.12 coarse swamp dirt, 3.9.6 floating islands (Raised Isles), 1.12 giant roots, in the block arrays\n'
    '\t\twod.blbackport.world.gen.CoarseSwampDirt.generate(this.worldObj, x, z, chunkBlocks, blockMeta);\n'
    '\t\twod.blbackport.world.gen.FloatingIslands.generate(this.worldObj, x, z, chunkBlocks, blockMeta);\n'
    '\t\twod.blbackport.world.gen.GiantRoots.generate(this.worldObj, x, z, chunkBlocks, blockMeta);\n'
    '\t\tChunk chunk = new Chunk(this.worldObj, chunkBlocks, blockMeta, x, z);')])

# MixinBLSwampDecorator
edit('world/biomes/decorators/BiomeDecoratorSwampLands.java', [
    ('helper.generateSwampPlant(75);', 'helper.generateSwampPlant(' + T + '.swampPlants); // WoD: was 75'),
    ('helper.generatePitcherPlant(20);', 'helper.generatePitcherPlant(' + T + '.pitcherPlants); // WoD: was 20'),
    ('helper.generateFlatHeadMushrooms(15);', 'helper.generateFlatHeadMushrooms(' + T + '.flatHeadMushrooms); // WoD: was 15'),
    ('helper.generateBlackHatMushrooms(15);', 'helper.generateBlackHatMushrooms(' + T + '.blackHatMushrooms); // WoD: was 15')])

# MixinBLWightDepth
edit('client/render/entity/RenderWight.java', [
    ('\t\tGL11.glColor4f(0, 0, 0, 0);\n\t}',
     '\t\tGL11.glColor4f(0, 0, 0, 0);\n\t\tif (' + S + '.shaderPackInUse()) GL11.glDepthMask(false); // WoD: fog of the pack behind the wight\n\t}'),
    ('\tprotected int shouldRenderPass(EntityLivingBase entityliving, int pass, float partialTickTime) {\n',
     '\tprotected int shouldRenderPass(EntityLivingBase entityliving, int pass, float partialTickTime) {\n'
     '\t\tint result = this.shouldRenderPassBL(entityliving, pass, partialTickTime);\n'
     '\t\t// WoD: the method starts with glDepthMask(true); under a shaderpack keep depth writes off while passes follow\n'
     '\t\tif (result >= 0 && ' + S + '.shaderPackInUse()) GL11.glDepthMask(false);\n'
     '\t\treturn result;\n'
     '\t}\n\n'
     '\tprivate int shouldRenderPassBL(EntityLivingBase entityliving, int pass, float partialTickTime) {\n')])

# MixinBLWorldRenderHandler
edit('event/render/WorldRenderHandler.java', [
    ('r * (i == 0 ? 3.5F : 1.0F),', 'r * (i == 0 ? ' + S + '.wispLight(3.5F) : 1.0F),'),
    ('g * (i == 0 ? 3.5F : 1.0F),', 'g * (i == 0 ? ' + S + '.wispLight(3.5F) : 1.0F),'),
    ('b * (i == 0 ? 3.5F : 1.0F)));', 'b * (i == 0 ? ' + S + '.wispLight(3.5F) : 1.0F)));'),
    ('16.0f / 255.0f * 60.0F + entity.worldObj.rand.nextFloat() * 0.4f,', S + '.fireflyGlow(16.0f / 255.0f * 60.0F) + entity.worldObj.rand.nextFloat() * 0.4f,'),
    ('12.0f / 255.0f * 60.0F + entity.worldObj.rand.nextFloat() * 0.1f,', S + '.fireflyGlow(12.0f / 255.0f * 60.0F) + entity.worldObj.rand.nextFloat() * 0.1f,'),
    ('8.0f / 255.0f * 60.0F));', S + '.fireflyGlow(8.0f / 255.0f * 60.0F)));')])

# MixinBLMudStructuresUrns
edit('world/feature/structure/WorldGenMudStructures.java', [(
    '    private void generateLoot(World world, Random random, int x, int y, int z, int min, int max) {\n',
    '    private void generateLoot(World world, Random random, int x, int y, int z, int min, int max) {\n'
    '        if (wod.blbackport.world.UrnConfig.inMudRuins) { // WoD: 1.12 loot urn instead of the pot\n'
    '            wod.blbackport.world.UrnConfig.placeUrn(world, random, x, y, z, min, max);\n'
    '            return;\n'
    '        }\n')])

# MixinBLMobSpawnHandler
edit('world/biomes/spawning/MobSpawnHandler.java', [(
    '\t\t\t\t\tboolean isOuterChunk = (Math.abs(cox - SPAWN_CHUNK_DISTANCE) < SPAWN_CHUNK_RIM) || (Math.abs(coz - SPAWN_CHUNK_DISTANCE) < SPAWN_CHUNK_RIM);',
    '\t\t\t\t\t// WoD: the original rim test only picked two sides of the area; 1.12 uses all but the 3x3 around the player\n'
    '\t\t\t\t\tboolean isOuterChunk = wod.blbackport.world.BLSpawns.fixSpawnArea ? Math.max(Math.abs(cox), Math.abs(coz)) >= SPAWN_CHUNK_RIM\n'
    '\t\t\t\t\t\t\t: (Math.abs(cox - SPAWN_CHUNK_DISTANCE) < SPAWN_CHUNK_RIM) || (Math.abs(coz - SPAWN_CHUNK_DISTANCE) < SPAWN_CHUNK_RIM);')])

# MixinBLSkyRenderer
edit('client/render/sky/BLSkyRenderer.java', [
    ('\t\t\tthis.clipPlaneBuffer.bind();\n',
     '\t\t\tint previousFramebuffer = GL11.glGetInteger(0x8CA6); // WoD: GL_FRAMEBUFFER_BINDING, the shaderpack may render into its own\n'
     '\t\t\tthis.clipPlaneBuffer.bind();\n'),
    ('\t\t\tMinecraft.getMinecraft().getFramebuffer().bindFramebuffer(true);\n\t\t\tGL11.glColor4f(1, 1, 1, 1);\n\t\t\tGL11.glEnable(GL11.GL_TEXTURE_2D);',
     '\t\t\t// WoD: back to the framebuffer that was bound (the main one without a shaderpack)\n'
     '\t\t\tnet.minecraft.client.renderer.OpenGlHelper.func_153171_g(0x8D40, previousFramebuffer);\n'
     '\t\t\tGL11.glViewport(0, 0, Minecraft.getMinecraft().getFramebuffer().framebufferWidth, Minecraft.getMinecraft().getFramebuffer().framebufferHeight);\n'
     '\t\t\tGL11.glColor4f(1, 1, 1, 1);\n\t\t\tGL11.glEnable(GL11.GL_TEXTURE_2D);')])

# MixinBLLogBarkVariants
edit('blocks/tree/BlockBLLog.java', [(
    'public class BlockBLLog extends BlockLog {\n',
    'public class BlockBLLog extends BlockLog {\n'
    '\t/** WoD (1.12): weedwood bark texture variants chosen by position. */\n'
    '\t@SideOnly(Side.CLIENT)\n'
    '\t@Override\n'
    '\tpublic IIcon getIcon(net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {\n'
    '\t\tint meta = world.getBlockMetadata(x, y, z);\n'
    '\t\treturn wod.blbackport.client.WeedwoodBarkVariants.icon(this.type, this.getIcon(side, meta), this.iconSide, world, x, y, z, side, meta);\n'
    '\t}\n\n')])

print('edited', len(done), 'files')
