package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * The chiromaw matriarch nests of a world (1.12 LocationChiromawMatriarchNest in the BL world storage; here a plain
 * list in data/wodblbackport_chiromaw_nests.dat of the Betweenlands dimension): the nest centre (where the matriarch
 * lands), used by the matriarch to move between nests.
 */
public class ChiromawNests extends WorldSavedData {

    public static final String NAME = "wodblbackport_chiromaw_nests";
    private final List<int[]> nests = new ArrayList<int[]>();

    public ChiromawNests(String name) {
        super(name);
    }

    public static ChiromawNests get(World world) {
        ChiromawNests data = (ChiromawNests) world.perWorldStorage.loadData(ChiromawNests.class, NAME); // loadData
        if (data == null) {
            data = new ChiromawNests(NAME);
            world.perWorldStorage.setData(NAME, data); // setData
        }
        return data;
    }

    public List<int[]> nests() {
        return this.nests;
    }

    public void add(int x, int y, int z) {
        this.nests.add(new int[]{x, y, z});
        this.markDirty(); // markDirty
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) { // readFromNBT
        this.nests.clear();
        NBTTagList list = nbt.getTagList("Nests", 11); // int arrays
        for (int i = 0; i < list.tagCount(); i++) {
            int[] a = list.func_150306_c(i);
            if (a.length == 3) this.nests.add(a);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) { // writeToNBT
        NBTTagList list = new NBTTagList();
        for (int[] a : this.nests) list.appendTag(new net.minecraft.nbt.NBTTagIntArray(a));
        nbt.setTag("Nests", list);
    }
}
