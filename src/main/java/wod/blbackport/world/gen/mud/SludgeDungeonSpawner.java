package wod.blbackport.world.gen.mud;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.WorldProviderBetweenlands;

/**
 * Mob spawning inside the Sludge Worm Dungeon maze (1.12 LocationSludgeWormDungeon mazeMobSpawner, a BoxMobSpawner over
 * the maze x/z 0..29, y structure - 43 .. structure). Every 4 ticks, for every dungeon that is not defeated: only floors
 * with a player inside the dungeon spawn (floor = (structureY - 1 - y) / 6), at most 80 living things in the maze. Each
 * entry belongs to one floor and has the 1.12 weight, group size, spawn check radius (no other entity of the type that
 * close) and interval. "Wall" entries spawn inside a full block of the wall (the entity checks it can live there), the
 * others on a solid floor with room for the entity. Not closer than 6 blocks to a player. Hostile entries only off
 * peaceful, all only with doMobSpawning.
 * <p>
 * Floor 1 (index 0): Moving Spawner Hole (wall, weight 90, group 1, radius 8, every 5 s). Floor 2: Shambler (50, 1..3,
 * radius 14, every 10 s). Floor 3: Wall Lamprey (wall, 100, 1, radius 8, every 2 s) and Tiny Worm Egg Sac (100, 1, radius 8,
 * every 8 s). Floor 4: Triggered Sludge Wall Jet (100, 1, radius 10, every 2 s). Floor 5: Wall Living Root (wall, 100, 1,
 * radius 8, every 2 s) and Splodeshroom (100, 1, radius 8, every 2 s). Floor 6: Crypt Crawler (50, 1..3, radius 12, every
 * 12 s). The crypt walkways (two boxes along the -x and -z sides of the maze, structure - 43 .. - 24) spawn Crypt Crawlers
 * (100, 1..2, radius 8, every 10 s, at most 12 there) while a player is anywhere in the dungeon.
 */
public class SludgeDungeonSpawner {

    public static boolean enabled = true;

    public static void loadConfig(Configuration config) {
        enabled = config.getBoolean("Sludge Worm Dungeon Mobs", "spawning", true,
                "Spawn the Sludge Worm Dungeon maze mobs by floor, as 1.12 (spawner holes letting out sludge worms on floor 1, Shamblers on floor 2, more floors with later parts).");
    }

    public interface Factory {
        EntityLiving create(World world);
    }

    public static final class Entry {
        final int floor, weight, minGroup, maxGroup, interval;
        final double checkRadius;
        final boolean wall;
        final Class<? extends EntityLiving> type;
        final Factory factory;

        public Entry(int floor, Class<? extends EntityLiving> type, Factory factory, int weight, boolean wall, int minGroup, int maxGroup, double checkRadius, int interval) {
            this.floor = floor;
            this.type = type;
            this.factory = factory;
            this.weight = weight;
            this.wall = wall;
            this.minGroup = minGroup;
            this.maxGroup = maxGroup;
            this.checkRadius = checkRadius;
            this.interval = interval;
        }
    }

    public static final List<Entry> ENTRIES = new ArrayList<Entry>();

    static {
        ENTRIES.add(new Entry(0, wod.blbackport.entity.dungeon.EntityMovingSpawnerHole.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityMovingSpawnerHole(w); }
        }, 90, true, 1, 1, 8.0D, 5 * 20));
        ENTRIES.add(new Entry(1, wod.blbackport.entity.EntityShambler.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.EntityShambler(w); }
        }, 50, false, 1, 3, 14.0D, 10 * 20));
        ENTRIES.add(new Entry(2, wod.blbackport.entity.dungeon.EntityWallLamprey.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityWallLamprey(w); }
        }, 100, true, 1, 1, 8.0D, 2 * 20));
        ENTRIES.add(new Entry(2, wod.blbackport.entity.dungeon.EntityTinyWormEggSac.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityTinyWormEggSac(w); }
        }, 100, false, 1, 1, 8.0D, 8 * 20));
        ENTRIES.add(new Entry(3, wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityTriggeredSludgeWallJet(w); }
        }, 100, false, 1, 1, 10.0D, 2 * 20));
        ENTRIES.add(new Entry(4, wod.blbackport.entity.dungeon.EntityWallLivingRoot.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityWallLivingRoot(w); }
        }, 100, true, 1, 1, 8.0D, 2 * 20));
        ENTRIES.add(new Entry(4, wod.blbackport.entity.dungeon.EntitySplodeshroom.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntitySplodeshroom(w); }
        }, 100, false, 1, 1, 8.0D, 2 * 20));
        ENTRIES.add(new Entry(5, wod.blbackport.entity.dungeon.EntityCryptCrawler.class, new Factory() {
            @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityCryptCrawler(w); }
        }, 50, false, 1, 3, 12.0D, 12 * 20));
    }

    private static final Factory CRAWLER = new Factory() {
        @Override public EntityLiving create(World w) { return new wod.blbackport.entity.dungeon.EntityCryptCrawler(w); }
    };

    /** 1.12 walkwaysMobSpawner: Crypt Crawlers (100, 1..2, radius 8, every 10 s), at most 12 in the crypt walkways. */
    public static final Entry WALKWAYS = new Entry(-1, wod.blbackport.entity.dungeon.EntityCryptCrawler.class, CRAWLER, 100, false, 1, 2, 8.0D, 10 * 20);
    public static final int MAX_WALKWAY_ENTITIES = 12;

    /** The two crypt walkway boxes of 1.12 (along the -x and -z sides of the maze, y structure - 43 .. - 24). */
    private static AxisAlignedBB[] walkways(SludgeDungeons.Dungeon d) {
        return new AxisAlignedBB[]{
                AxisAlignedBB.getBoundingBox(d.x - 3, d.y - 43, d.z - 3, d.x, d.y - 24, d.z + 29),
                AxisAlignedBB.getBoundingBox(d.x, d.y - 43, d.z - 3, d.x + 29, d.y - 24, d.z)};
    }

    public static final int MAX_FLOORS = 7, MAX_ENTITIES = 80;

    /** Last spawn tick per dungeon and entry. */
    private final Map<String, Long> lastSpawn = new HashMap<String, Long>();

    public static int floorOf(SludgeDungeons.Dungeon d, int y) {
        int dy = d.y - 1 - y;
        return dy < 0 ? -1 : dy / (MAX_FLOORS - 1);
    }

    private static AxisAlignedBB maze(SludgeDungeons.Dungeon d) {
        return AxisAlignedBB.getBoundingBox(d.x, d.y - 8 * 5 - 3, d.z, d.x + 29, d.y, d.z + 29);
    }

    @SubscribeEvent
    public void onWorldTick(TickEvent.WorldTickEvent event) {
        if (!enabled || event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) return;
        World w = event.world;
        if (!(w.provider instanceof WorldProviderBetweenlands) || w.getTotalWorldTime() % 4 != 0) return;
        if (!w.getGameRules().getGameRuleBooleanValue("doMobSpawning") || w.difficultySetting == EnumDifficulty.PEACEFUL || w.playerEntities.isEmpty()) return;
        SludgeDungeons data = SludgeDungeons.get(w);
        for (SludgeDungeons.Dungeon d : data.dungeons) {
            if (!d.defeated) this.populate((WorldServer) w, d);
        }
    }

    private void populate(WorldServer w, SludgeDungeons.Dungeon d) {
        AxisAlignedBB box = maze(d);
        boolean[] occupied = new boolean[MAX_FLOORS];
        boolean any = false;
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            int px = MathHelper.floor_double(p.posX), py = MathHelper.floor_double(p.posY), pz = MathHelper.floor_double(p.posZ);
            if (!d.bounds.contains(px, py, pz)) continue;
            int f = floorOf(d, py);
            if (f >= 0 && f < MAX_FLOORS) {
                occupied[f] = true;
                any = true;
            }
        }
        boolean inside = any;
        if (!inside) {
            for (Object o : w.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (d.bounds.contains(MathHelper.floor_double(p.posX), MathHelper.floor_double(p.posY), MathHelper.floor_double(p.posZ))) inside = true;
            }
        }
        if (inside) this.populateWalkways(w, d);
        if (!any) return;
        int count = 0;
        for (Object o : w.getEntitiesWithinAABB(EntityLiving.class, box)) {
            if (!(o instanceof EntityFallingBlock)) count++;
        }
        if (count >= MAX_ENTITIES) return;
        Random rand = w.rand;
        long now = w.getTotalWorldTime();
        for (int i = 0; i < ENTRIES.size(); i++) {
            Entry e = ENTRIES.get(i);
            if (e.floor >= MAX_FLOORS || !occupied[e.floor]) continue;
            String key = d.x + "," + d.y + "," + d.z + "#" + i;
            Long last = this.lastSpawn.get(key);
            if (last != null && now - last < e.interval) continue;
            if (rand.nextInt(100) >= e.weight) continue; // weight as a chance per try (1.12 weights are out of the floor's total)
            if (this.trySpawn(w, d, e, rand)) this.lastSpawn.put(key, now);
        }
    }

    private void populateWalkways(WorldServer w, SludgeDungeons.Dungeon d) {
        AxisAlignedBB[] boxes = walkways(d);
        int count = 0;
        for (AxisAlignedBB b : boxes) count += w.getEntitiesWithinAABB(WALKWAYS.type, b).size();
        if (count >= MAX_WALKWAY_ENTITIES) return;
        String key = d.x + "," + d.y + "," + d.z + "#walkways";
        long now = w.getTotalWorldTime();
        Long last = this.lastSpawn.get(key);
        if (last != null && now - last < WALKWAYS.interval) return;
        Random rand = w.rand;
        if (rand.nextInt(100) >= WALKWAYS.weight) return;
        AxisAlignedBB b = boxes[rand.nextInt(boxes.length)];
        if (this.trySpawnIn(w, d, WALKWAYS, rand, (int) b.minX, (int) b.minY, (int) b.minZ,
                (int) (b.maxX - b.minX), (int) (b.maxY - b.minY), (int) (b.maxZ - b.minZ))) {
            this.lastSpawn.put(key, now);
        }
    }

    private boolean trySpawn(WorldServer w, SludgeDungeons.Dungeon d, Entry e, Random rand) {
        int top = d.y - 1 - e.floor * (MAX_FLOORS - 1), bottom = top - (MAX_FLOORS - 2);
        return this.trySpawnIn(w, d, e, rand, d.x, bottom, d.z, 29, top - bottom, 29);
    }

    /** Spawns a group of the entry at a random place in the box x0..x0+sx, y0..y0+sy, z0..z0+sz (inclusive). */
    private boolean trySpawnIn(WorldServer w, SludgeDungeons.Dungeon d, Entry e, Random rand, int x0, int y0, int z0, int sx, int sy, int sz) {
        for (int attempt = 0; attempt < 12; attempt++) {
            int x = x0 + rand.nextInt(sx + 1), y = y0 + rand.nextInt(sy + 1), z = z0 + rand.nextInt(sz + 1);
            if (w.getClosestPlayer(x + 0.5, y + 0.5, z + 0.5, 6.0D) != null) continue; // getClosestPlayer
            double r = e.checkRadius;
            if (!w.getEntitiesWithinAABB(e.type, AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r + 1, y + r + 1, z + r + 1)).isEmpty()) continue;
            Block b = w.getBlock(x, y, z);
            if (e.wall) {
                if (!b.isNormalCube()) continue; // isNormalCube
            } else {
                if (b.getMaterial().isSolid() || b.getMaterial().isLiquid()) continue; // solid or liquid
                Block below = w.getBlock(x, y - 1, z);
                if (!below.isSideSolid(w, x, y - 1, z, net.minecraftforge.common.util.ForgeDirection.UP)) continue;
            }
            int n = e.minGroup + (e.maxGroup > e.minGroup ? rand.nextInt(e.maxGroup - e.minGroup + 1) : 0);
            int spawned = 0;
            for (int g = 0; g < n * 4 && spawned < n; g++) {
                int gx = x, gy = y, gz = z;
                if (g > 0) {
                    gx += rand.nextInt(5) - 2;
                    gz += rand.nextInt(5) - 2;
                    if (e.floor >= 0 && floorOf(d, gy) != e.floor) continue;
                    Block gb = w.getBlock(gx, gy, gz);
                    if (e.wall ? !gb.isNormalCube() : (gb.getMaterial().isSolid() || gb.getMaterial().isLiquid()
                            || !w.getBlock(gx, gy - 1, gz).isSideSolid(w, gx, gy - 1, gz, net.minecraftforge.common.util.ForgeDirection.UP))) continue;
                }
                EntityLiving entity = e.factory.create(w);
                entity.setLocationAndAngles(gx + 0.5D, gy + (e.wall ? 0.05D : 0.0D), gz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                if (e.wall) {
                    if (!entity.getCanSpawnHere()) continue; // the wall entity can live in this block
                } else if (!w.getCollidingBoundingBoxes(entity, entity.boundingBox).isEmpty() || w.isAnyLiquid(entity.boundingBox)) {
                    continue; // collides or in liquid
                }
                entity.onSpawnWithEgg(null); // onSpawnWithEgg
                w.spawnEntityInWorld(entity);
                spawned++;
            }
            if (spawned > 0) return true;
        }
        return false;
    }
}
