package wod.blbackport.world;

import net.minecraftforge.common.config.Configuration;

public final class UrnConfig {

    public static boolean inMudRuins = true;

    private UrnConfig() {
    }

    public static void loadConfig(Configuration config) {
        inMudRuins = config.getBoolean("Loot Urns In Mud Ruins", "worldgen", true,
                "Sludge Plains mud brick ruins get 1.12 loot urns instead of 1.7.10 loot pots (same loot).");
    }

    /** Merged: was MixinBLMudStructuresUrns (WorldGenMudStructures.generateLoot calls this when inMudRuins). */
    public static void placeUrn(net.minecraft.world.World world, java.util.Random random, int x, int y, int z, int min, int max) {
        int meta = random.nextInt(3) << 2 | random.nextInt(4);
        world.setBlock(x, y, z, wod.blbackport.WoDBetweenlandsBackport.lootUrn, meta, 2);
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof wod.blbackport.tile.TileEntityLootUrn) {
            wod.blbackport.tile.TileEntityLootUrn urn = (wod.blbackport.tile.TileEntityLootUrn) te;
            thebetweenlands.world.loot.LootUtil.generateLoot(urn, random, thebetweenlands.world.loot.LootTables.COMMON_POT_LOOT, min, max);
            urn.markLootRolled();
            int stacks = 0;
            for (int i = 0; i < urn.getSizeInventory(); i++) if (urn.getStackInSlot(i) != null) stacks++;
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Loot urn at %d %d %d, %d stacks", x, y, z, stacks);
        } else {
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] Loot urn at %d %d %d has no tile entity: %s", x, y, z, te);
        }
    }
}
