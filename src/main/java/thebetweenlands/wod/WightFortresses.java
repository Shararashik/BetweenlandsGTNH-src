package thebetweenlands.wod;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.FMLLog;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.config.Configuration;

/**
 * WoD: minimum distance between wight fortresses, same idea as {@link CragrockTowers}. The Betweenlands tries one in
 * every Marsh chunk (and the backport adds extra attempts) and checks only that the place is free, so several could
 * stand within sight of each other. Every built fortress is stored (x, z of its corner;
 * {@code data/thebetweenlands_wod_wight_fortresses.dat}) and an attempt closer than {@link #minDistance} blocks to a
 * stored one is skipped. All fortresses have the same size, so corner to corner equals centre to centre. Fortresses
 * built before this are not stored.
 */
public final class WightFortresses extends WorldSavedData {
    private static final String NAME = "thebetweenlands_wod_wight_fortresses";

    public static int minDistance = 384;

    private final List<int[]> fortresses = new ArrayList<int[]>();

    public WightFortresses(String name) {
        super(name);
    }

    public static void init(Configuration config) {
        minDistance = config.getInt("Wight Fortress Min Distance", "worldgen", 384, 0, 8192,
            "No new wight fortress closer than this many blocks (horizontally, centre to centre) to another one built since this setting exists. "
                + "The default is out of sight at a render distance of 16 chunks. 0 = as in the mod (no limit).");
    }

    private static WightFortresses get(World world) {
        WightFortresses data = (WightFortresses) world.perWorldStorage.loadData(WightFortresses.class, NAME);
        if(data == null) {
            data = new WightFortresses(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    /** True if a fortress may be built at x, z. */
    public static boolean allowed(World world, int x, int z) {
        if(minDistance <= 0) return true;
        long d2 = (long) minDistance * minDistance;
        for(int[] f : get(world).fortresses) {
            long dx = f[0] - x, dz = f[1] - z;
            if(dx * dx + dz * dz < d2) return false;
        }
        return true;
    }

    public static void built(World world, int x, int z) {
        WightFortresses data = get(world);
        data.fortresses.add(new int[] { x, z });
        data.markDirty();
        FMLLog.info("[Betweenlands] Wight fortress at %d %d", x, z);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.fortresses.clear();
        int[] a = nbt.getIntArray("Fortresses");
        for(int i = 0; i + 1 < a.length; i += 2) this.fortresses.add(new int[] { a[i], a[i + 1] });
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        int[] a = new int[this.fortresses.size() * 2];
        for(int i = 0; i < this.fortresses.size(); i++) {
            a[i * 2] = this.fortresses.get(i)[0];
            a[i * 2 + 1] = this.fortresses.get(i)[1];
        }
        nbt.setIntArray("Fortresses", a);
    }
}
