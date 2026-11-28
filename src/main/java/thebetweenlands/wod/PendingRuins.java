package thebetweenlands.wod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.config.Configuration;
import thebetweenlands.world.feature.structure.WorldGenSmallRuins;

/**
 * WoD: deferred small ruins. WorldGenSmallRuins walks 41 random steps of up to 8 blocks from its start and checks a
 * ruin at every step, which loaded and generated chunks up to 8 chunks away (about 1000 cascades per flight). Now a
 * cluster whose area (start +- RADIUS blocks) is not loaded and populated yet is stored here (start and a seed) and
 * built on a later world tick, as soon as that area is loaded and populated. The ruins are made by the same code;
 * only the moment changes (in the Betweenlands fog a cluster usually appears before it can be seen). Steps of the walk
 * that still leave the area are skipped when their chunks are not ready (rare). Saved with the world.
 */
public final class PendingRuins extends WorldSavedData {
	private static final String NAME = "thebetweenlands_wod_pending_ruins";
	public static final int RADIUS = 64;
	/** Blocks around a ruin origin its checks and build may touch. */
	public static final int FOOTPRINT = 16;

	public static boolean enabled = false; // WoD (wod.15): off, 7548 clusters waited and 326 were built in a flight (area never fully ready)
	/** True while a deferred cluster is being built: WorldGenSmallRuins must not defer it again. */
	public static boolean building;

	private final List<long[]> entries = new ArrayList<long[]>(); // x, y, z, seed

	public PendingRuins(String name) {
		super(name);
	}

	public static void init(Configuration config) {
		enabled = config.getBoolean("Defer Small Ruins", "worldgen", false,
				"Build a cluster of Betweenlands small ruins only when the area around it (" + RADIUS + " blocks) is loaded and populated, instead of loading and generating "
						+ "the chunks its random walk reaches (cascading world generation). The ruins are the same, they may appear a little later.");
	}

	public static PendingRuins get(World world) {
		PendingRuins data = (PendingRuins) world.perWorldStorage.loadData(PendingRuins.class, NAME);
		if (data == null) {
			data = new PendingRuins(NAME);
			world.perWorldStorage.setData(NAME, data);
		}
		return data;
	}

	/** Loaded and populated chunks cover x - r .. x + r, z - r .. z + r. */
	public static boolean ready(World world, int x, int z, int r) {
		for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) {
			for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
				if (!world.getChunkProvider().chunkExists(cx, cz)) return false;
				Chunk c = world.getChunkFromChunkCoords(cx, cz);
				if (!c.isTerrainPopulated) return false;
			}
		}
		return true;
	}

	/** Called by WorldGenSmallRuins at population: true if the cluster was stored for later. */
	public static boolean defer(World world, Random random, int x, int y, int z) {
		if (!enabled || building || ready(world, x, z, RADIUS)) return false;
		PendingRuins data = get(world);
		data.entries.add(new long[] { x, y, z, random.nextLong() });
		data.markDirty();
		return true;
	}

	/** A step of the walk may be checked only where its chunks are loaded and populated (deferred builds only). */
	public static boolean stepAllowed(World world, int x, int z) {
		return !enabled || !building || ready(world, x, z, FOOTPRINT);
	}

	public static final class Ticker {
		private static final WorldGenSmallRuins GEN = new WorldGenSmallRuins();

		@SubscribeEvent
		public void onWorldTick(TickEvent.WorldTickEvent event) {
			if (event.phase != TickEvent.Phase.END || event.world.isRemote || !enabled || event.world.getTotalWorldTime() % 20 != 0) return;
			World world = event.world;
			if (!(world.provider instanceof thebetweenlands.world.WorldProviderBetweenlands)) return;
			PendingRuins data = get(world);
			if (data.entries.isEmpty()) return;
			int built = 0;
			for (Iterator<long[]> it = data.entries.iterator(); it.hasNext() && built < 2; ) {
				long[] e = it.next();
				int x = (int) e[0], y = (int) e[1], z = (int) e[2];
				if (!ready(world, x, z, RADIUS)) continue;
				it.remove();
				data.markDirty();
				built++;
				building = true;
				try {
					GEN.generate(world, new Random(e[3]), x, y, z);
					FMLLog.fine("[Betweenlands] Deferred small ruins cluster built around %d %d %d", x, y, z);
				} catch (RuntimeException ex) {
					FMLLog.warning("[Betweenlands] Deferred small ruins at %d %d %d failed: %s", x, y, z, ex);
				} finally {
					building = false;
				}
			}
		}
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		this.entries.clear();
		NBTTagList list = nbt.getTagList("Entries", 10);
		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound t = list.getCompoundTagAt(i);
			this.entries.add(new long[] { t.getInteger("X"), t.getInteger("Y"), t.getInteger("Z"), t.getLong("Seed") });
		}
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		NBTTagList list = new NBTTagList();
		for (long[] e : this.entries) {
			NBTTagCompound t = new NBTTagCompound();
			t.setInteger("X", (int) e[0]);
			t.setInteger("Y", (int) e[1]);
			t.setInteger("Z", (int) e[2]);
			t.setLong("Seed", e[3]);
			list.appendTag(t);
		}
		nbt.setTag("Entries", list);
	}
}
