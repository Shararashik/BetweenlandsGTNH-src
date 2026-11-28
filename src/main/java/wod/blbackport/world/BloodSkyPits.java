package wod.blbackport.world;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.entity.dungeon.EntityCCGroundSpawner;

/**
 * 0.139: Crypt Crawler pits during the Blood Sky (1.12: ConditionalSpawnEntry with the blood sky predicate around a
 * WallSpawnEntry of EntityCCGroundSpawner, weight 120, check radius 32, hostile, in every biome). The 1.7.10 BL spawner
 * takes only living entities, so the pits have their own spawner: once a second, for every survival player in the
 * Betweenlands while the Blood Sky lasts (not on peaceful, doMobSpawning), with chance 1/Chance (6) a try of up to 16 spots
 * 12..32 blocks away; the spot takes the 1.12 getCanSpawnHere (ground at or above the cave start, no liquid in the 3 x 3,
 * the center and at least 6 of 9 blocks mixed ground, air above all 9; here air or replaceable plants: 0.139 with air only
 * found almost no spot in the grassy swamps) plus: a failed try is logged with the reasons; no other pit within 32 blocks, at most Max
 * pits within 48 of the player, no tile entities or unbreakable blocks in the 3 x 3 x 2 that is saved, not inside a
 * Sludge Worm Dungeon. The pit digs itself in, gives up to 5 crawlers and closes when the Blood Sky ends.
 * 0.141: the same for Heavy Rain with the worm pit (1.12 EntityWormGroundSpawner, same 1.12 spawn entry: weight 120, check
 * radius 32, all biomes), its own chance and limit.
 */
public class BloodSkyPits {

    public static boolean enabled = true;
    public static int chance = 6;
    public static int maxNear = 2;
    public static boolean wormEnabled = true;
    public static int wormChance = 6;
    public static int wormMaxNear = 2;

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Blood Sky Crawler Pits", "spawning", true,
                "During the Blood Sky, Crypt Crawler pits dig into the ground near players (1.12), give up to 5 crawlers and close when it ends.");
        chance = config.getInt("Blood Sky Crawler Pit Chance", "spawning", 6, 1, 100000,
                "During the Blood Sky, every second each player has a 1 in N chance of a try to open a pit near him.");
        maxNear = config.getInt("Blood Sky Crawler Pits Near A Player", "spawning", 2, 1, 16,
                "At most this many Blood Sky pits within 48 blocks of a player.");
        wormEnabled = config.getBoolean("Heavy Rain Worm Pits", "spawning", true,
                "During Heavy Rain, sludge worm pits dig into the ground near players (1.12), give up to 8 sludge worms and close when it ends.");
        wormChance = config.getInt("Heavy Rain Worm Pit Chance", "spawning", 6, 1, 100000,
                "During Heavy Rain, every second each player has a 1 in N chance of a try to open a worm pit near him.");
        wormMaxNear = config.getInt("Heavy Rain Worm Pits Near A Player", "spawning", 2, 1, 16,
                "At most this many Heavy Rain worm pits within 48 blocks of a player.");
    }

    private final Random rand = new Random();

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (WorldServer w : DimensionManager.getWorlds()) {
            if (!(w.provider instanceof WorldProviderBetweenlands) || w.getTotalWorldTime() % 20 != 0) continue;
            if (w.difficultySetting == EnumDifficulty.PEACEFUL || !w.getGameRules().getGameRuleBooleanValue("doMobSpawning")) continue;
            if (enabled && wod.blbackport.block.Simulacrum.eventActive(w, "bloodSky")) this.tick(w, false);
            if (wormEnabled && wod.blbackport.block.Simulacrum.eventActive(w, "heavyRain")) this.tick(w, true);
        }
    }

    private void tick(WorldServer w, boolean worms) {
        Class<? extends EntityCCGroundSpawner> kind = worms ? wod.blbackport.entity.dungeon.EntityWormGroundSpawner.class : EntityCCGroundSpawner.class;
        {
            for (Object o : w.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (p.capabilities.isCreativeMode || this.rand.nextInt(worms ? wormChance : chance) != 0) continue;
                AxisAlignedBB near = p.boundingBox.expand(48.0D, 48.0D, 48.0D);
                int n = 0;
                for (Object e : w.getEntitiesWithinAABB(kind, near)) if (e.getClass() == kind && ((EntityCCGroundSpawner) e).isWorldSpawned()) n++;
                if (n >= (worms ? wormMaxNear : maxNear)) continue;
                int[] why = new int[8];
                boolean ok = false;
                for (int i = 0; i < 16 && !ok; i++) {
                    double a = this.rand.nextDouble() * Math.PI * 2.0D, d = 12.0D + this.rand.nextDouble() * 20.0D;
                    int x = MathHelper.floor_double(p.posX + Math.cos(a) * d), z = MathHelper.floor_double(p.posZ + Math.sin(a) * d);
                    int r = this.tryPit(w, x, z, worms);
                    if (r < 0) ok = true;
                    else why[r]++;
                }
                if (!ok) cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] " + (worms ? "Heavy Rain worm pit" : "Blood Sky crawler pit") + ": no spot near %s (unloaded %d, below caves %d, liquid %d, ground %d, blocked above %d, tile or unbreakable %d, pit near %d, dungeon %d)",
                        p.getCommandSenderName(), why[0], why[1], why[2], why[3], why[4], why[5], why[6], why[7]);
            }
        }
    }

    /** -1 = pit made, else the reason index. */
    private int tryPit(World w, int x, int z, boolean worms) {
        if (!w.getChunkProvider().chunkExists(x - 1 >> 4, z - 1 >> 4) || !w.getChunkProvider().chunkExists(x + 1 >> 4, z + 1 >> 4)) return 0; // chunkExists
        int y = w.getTopSolidOrLiquidBlock(x, z) - 1; // getTopSolidOrLiquidBlock: the ground block below
        if (w.getBlock(x, y, z) == thebetweenlands.blocks.BLBlockRegistry.puddle) y--; // 0.141: Heavy Rain puddles (material ground) lie on it
        if (y < WorldProviderBetweenlands.CAVE_START) return 1;
        int solid = 0;
        for (int ox = -1; ox <= 1; ox++) for (int oz = -1; oz <= 1; oz++) {
            Block b = w.getBlock(x + ox, y, z + oz);
            if (b.getMaterial().isLiquid()) return 2; // isLiquid
            if (BackportDecorator.isMixedGround(b)) solid++;
            else if (ox == 0 && oz == 0) return 3;
            Block above = w.getBlock(x + ox, y + 1, z + oz);
            if (!w.isAirBlock(x + ox, y + 1, z + oz) && above != thebetweenlands.blocks.BLBlockRegistry.puddle && (above.getMaterial().isSolid() || above.getMaterial().isLiquid()
                    || !above.isReplaceable(w, x + ox, y + 1, z + oz))) return 4; // air or plants (1.12: air only, but the 1.7.10 swamps are full of grass)
            for (int oy = -1; oy <= 1; oy++) {
                Block s = w.getBlock(x + ox, y - oy, z + oz);
                if (s.hasTileEntity(w.getBlockMetadata(x + ox, y - oy, z + oz)) || s.getBlockHardness(w, x + ox, y - oy, z + oz) < 0.0F) return 5;
            }
        }
        if (solid < 6) return 3;
        if (!w.getEntitiesWithinAABB(EntityCCGroundSpawner.class, AxisAlignedBB.getBoundingBox(x - 32, y - 32, z - 32, x + 33, y + 33, z + 33)).isEmpty()) return 6;
        if (wod.blbackport.world.gen.mud.SludgeDungeons.get(w).dungeonAt(x, y, z) != null) return 7;
        EntityCCGroundSpawner pit = worms ? new wod.blbackport.entity.dungeon.EntityWormGroundSpawner(w) : new EntityCCGroundSpawner(w);
        pit.digInto(x, y, z);
        w.spawnEntityInWorld(pit);
        cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] %s at %d %d %d", worms ? "Heavy Rain worm pit" : "Blood Sky crawler pit", x, y, z);
        return -1;
    }
}
