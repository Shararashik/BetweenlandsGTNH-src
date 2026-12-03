package thebetweenlands.wod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.common.config.Configuration;

/**
 * WoD: vanilla 1.7.10 queues a chunk for unloading only when a player leaves it (PlayerManager) or the whole world
 * unloads. A chunk that world generation loaded on the side (a cascade: a feature of one chunk reading blocks of a
 * neighbour that was not generated yet) is never watched by a player, so it is never queued and stays loaded, with the
 * mobs spawned in it during its population, until the world is closed. In the Betweenlands this kept thousands of mobs
 * ticking along the flight path (spark 2026-11-27: 3351 entities in 1109 chunks, TPS 1.8).
 *
 * Every {@code interval} ticks, in the listed dimensions, a loaded chunk is queued for the normal unload
 * (ChunkProviderServer.unloadChunksIfNotNearSpawn, as when a player walks away) if, in two checks in a row:
 * no player watches it (PlayerManager), no mod keeps it (Forge chunk tickets), and it is farther than the view distance
 * + 2 chunks from every player of that world. Chunks a player can see are never touched.
 */
public final class OrphanChunkUnloader {
	public static final OrphanChunkUnloader INSTANCE = new OrphanChunkUnloader();

	private static final Set<Integer> dimensions = new HashSet<Integer>();
	/** "betweenlands" in the list: the Betweenlands dimension, whatever ID its config gives it (read on every check). */
	private static boolean betweenlands = false;
	private static int interval = 600;
	private static boolean log = true;

	private final Map<World, Set<Long>> lastOrphans = new WeakHashMap<World, Set<Long>>();
	private final Map<World, Set<Long>> lastQueued = new WeakHashMap<World, Set<Long>>();

	private OrphanChunkUnloader() {}

	public static boolean init(Configuration config) {
		String[] dims = config.getStringList("Unload Orphan Chunks Dimensions", "general", new String[] { "betweenlands" },
				"Dimensions where chunks loaded only by world generation (cascades) and never watched by a player are unloaded as if a player had left them. "
						+ "Chunks in the view distance of a player and chunks kept by mods (Forge chunk tickets) are never touched. "
						+ "Dimension IDs or the word betweenlands (the Betweenlands dimension, whatever ID the Betweenlands config gives it). Empty = off.");
		dimensions.clear();
		betweenlands = false;
		for (String d : dims) {
			if (d.trim().equalsIgnoreCase("betweenlands")) {
				betweenlands = true;
				continue;
			}
			try {
				dimensions.add(Integer.parseInt(d.trim()));
			} catch (NumberFormatException e) {
				FMLLog.warning("[Betweenlands] Unload Orphan Chunks Dimensions: not a number: %s", d);
			}
		}
		interval = config.getInt("Orphan Chunk Check Interval", "general", 600, 20, 72000,
				"Ticks between two checks; a chunk must be orphaned in two checks in a row to be unloaded.");
		log = config.getBoolean("Log Orphan Chunk Unloading", "general", true, "Write the number of unloaded orphan chunks to the log.");
		return betweenlands || !dimensions.isEmpty();
	}

	private static int countEntities(Chunk c) {
		int n = 0;
		for (Object l : c.entityLists) n += ((java.util.List<?>) l).size();
		return n;
	}

	@SubscribeEvent
	public void onWorldTick(TickEvent.WorldTickEvent event) {
		if (event.phase != TickEvent.Phase.END || event.world.isRemote || !(event.world instanceof WorldServer)) return;
		WorldServer world = (WorldServer) event.world;
		int dim = world.provider.dimensionId;
		if (!(dimensions.contains(dim) || betweenlands && dim == thebetweenlands.utils.confighandler.ConfigHandler.DIMENSION_ID)
				|| world.getTotalWorldTime() % interval != 0) return;

		ChunkProviderServer provider = world.theChunkProviderServer;
		int keep = MinecraftServer.getServer().getConfigurationManager().getViewDistance() + 2;
		List<int[]> players = new ArrayList<int[]>();
		for (Object o : world.playerEntities) {
			EntityPlayer p = (EntityPlayer) o;
			players.add(new int[] { ((int) Math.floor(p.posX)) >> 4, ((int) Math.floor(p.posZ)) >> 4 });
		}
		Set<ChunkCoordIntPair> persistent = world.getPersistentChunks().keySet();
		Set<Long> previous = this.lastOrphans.get(world);
		Set<Long> now = new HashSet<Long>();
		Set<Long> queuedNow = new HashSet<Long>();
		Set<Long> queuedBefore = this.lastQueued.get(world);
		int stillLoaded = 0;
		StringBuilder sample = new StringBuilder();
		int queued = 0;
		for (Object o : new ArrayList<Object>(provider.loadedChunks)) {
			Chunk c = (Chunk) o;
			int x = c.xPosition, z = c.zPosition;
			if (world.getPlayerManager().func_152621_a(x, z)) continue; // a player watches it
			if (persistent.contains(new ChunkCoordIntPair(x, z))) continue; // kept by a mod
			boolean near = false;
			for (int[] p : players) {
				if (Math.abs(p[0] - x) <= keep && Math.abs(p[1] - z) <= keep) {
					near = true;
					break;
				}
			}
			if (near) continue;
			long key = ChunkCoordIntPair.chunkXZ2Int(x, z);
			now.add(key);
			if (queuedBefore != null && queuedBefore.contains(key)) {
				stillLoaded++; // queued last time and still here
				if (stillLoaded <= 5) {
					int d = Integer.MAX_VALUE;
					for (int[] p : players) d = Math.min(d, Math.max(Math.abs(p[0] - x), Math.abs(p[1] - z)));
					sample.append(' ').append(x).append(',').append(z).append(" (").append(d).append(" from a player, ").append(c.entityLists == null ? 0 : countEntities(c)).append(" entities)");
				}
			}
			if (previous != null && previous.contains(key)) {
				provider.unloadChunksIfNotNearSpawn(x, z);
				queuedNow.add(key);
				queued++;
			}
		}
		this.lastOrphans.put(world, now);
		this.lastQueued.put(world, queuedNow);
		if (log && queued > 0) {
			FMLLog.info("[Betweenlands] Orphan chunks queued for unloading in dimension %d: %d (loaded %d, view distance %d, entities %d); queued last time and still loaded: %d%s",
					world.provider.dimensionId, queued, provider.loadedChunks.size(), keep - 2, world.loadedEntityList.size(), stillLoaded, sample);
		}
	}
}
