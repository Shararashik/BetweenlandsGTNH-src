package thebetweenlands.wod;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.config.Configuration;

/**
 * WoD: minimum distance between cragrock towers. The Betweenlands places them in Coarse Islands (5 attempts in one of
 * five chunks) and checks only that the place is free, so two or three could stand next to each other. Every built
 * tower is stored (x, z; {@code data/thebetweenlands_wod_cragrock_towers.dat}) and an attempt closer than
 * {@link #minDistance} blocks to a stored one is skipped; the chance of every other attempt is unchanged. Towers built
 * before this are not stored.
 */
public final class CragrockTowers extends WorldSavedData {
	private static final String NAME = "thebetweenlands_wod_cragrock_towers";

	public static int minDistance = 96;

	private final List<int[]> towers = new ArrayList<int[]>();

	public CragrockTowers(String name) {
		super(name);
	}

	public static void init(Configuration config) {
		minDistance = config.getInt("Cragrock Tower Min Distance", "worldgen", 96, 0, 1024,
				"No new cragrock tower closer than this many blocks (horizontally) to another one built since this setting exists. 0 = as in the mod (no limit).");
	}

	private static CragrockTowers get(World world) {
		CragrockTowers data = (CragrockTowers) world.perWorldStorage.loadData(CragrockTowers.class, NAME);
		if(data == null) {
			data = new CragrockTowers(NAME);
			world.perWorldStorage.setData(NAME, data);
		}
		return data;
	}

	/** True if a tower may be tried at x, z. */
	public static boolean allowed(World world, int x, int z) {
		if(minDistance <= 0) return true;
		long d2 = (long) minDistance * minDistance;
		for(int[] t : get(world).towers) {
			long dx = t[0] - x, dz = t[1] - z;
			if(dx * dx + dz * dz < d2) return false;
		}
		return true;
	}

	public static void built(World world, int x, int z) {
		CragrockTowers data = get(world);
		data.towers.add(new int[] { x, z });
		data.markDirty();
		FMLLog.info("[Betweenlands] Cragrock tower at %d %d", x, z);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt) {
		this.towers.clear();
		int[] a = nbt.getIntArray("Towers");
		for(int i = 0; i + 1 < a.length; i += 2) this.towers.add(new int[] { a[i], a[i + 1] });
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt) {
		int[] a = new int[this.towers.size() * 2];
		for(int i = 0; i < this.towers.size(); i++) {
			a[i * 2] = this.towers.get(i)[0];
			a[i * 2 + 1] = this.towers.get(i)[1];
		}
		nbt.setIntArray("Towers", a);
	}
}
