package wod.blbackport.world.gen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * The spirit trees of a world (1.12 LocationSpiritTree in the BL world storage): trunk position, bounds (1.12: the trunk
 * block grown by 32 / 16 / 32, shifted up 6), the anchor positions for the large face (trunk) and the small faces (branches
 * and the big roots), the wisp spots of the two stone circles (with a wisp generated or not) and whether the faces
 * have been spawned (faces come in a later submod version; trees generated before can then get them).
 * File data/wodblbackport_spirit_trees.dat of the Betweenlands dimension.
 */
public class SpiritTrees extends WorldSavedData {

    public static final String NAME = "wodblbackport_spirit_trees";
    public final List<Tree> trees = new ArrayList<Tree>();

    public static class Tree {
        public int x, y, z;
        public long seed;
        public boolean facesSpawned, defeated;
        public final List<int[]> largeFaces = new ArrayList<int[]>(), smallFaces = new ArrayList<int[]>();
        public final List<int[]> wispsGenerated = new ArrayList<int[]>(), wispsNotGenerated = new ArrayList<int[]>();
        /** Wisps the large face has locked during the fight (1.12 location guard on them): they cannot be broken. */
        public final java.util.Set<Long> lockedWisps = new java.util.HashSet<Long>();

        public boolean isLocked(int[] p) {
            return this.lockedWisps.contains(key(p));
        }

        public boolean contains(int px, int py, int pz) {
            return px >= this.x - 32 && px <= this.x + 33 && pz >= this.z - 32 && pz <= this.z + 33 && py >= this.y - 10 && py <= this.y + 23;
        }
    }

    public SpiritTrees(String name) {
        super(name);
    }

    public static SpiritTrees get(World world) {
        SpiritTrees data = (SpiritTrees) world.perWorldStorage.loadData(SpiritTrees.class, NAME);
        if (data == null) {
            data = new SpiritTrees(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    public static long key(int[] p) {
        return ((long) p[0] & 0x3FFFFFFL) << 38 | ((long) p[1] & 0xFFFL) << 26 | ((long) p[2] & 0x3FFFFFFL);
    }

    public Tree treeAt(int x, int y, int z) {
        for (Tree t : this.trees) if (t.contains(x, y, z)) return t;
        return null;
    }

    private static NBTTagList writeList(List<int[]> l) {
        NBTTagList list = new NBTTagList();
        for (int[] p : l) list.appendTag(new NBTTagIntArray(p));
        return list;
    }

    private static void readList(NBTTagCompound nbt, String key, List<int[]> l) {
        NBTTagList list = nbt.getTagList(key, 11);
        for (int i = 0; i < list.tagCount(); i++) {
            int[] a = list.func_150306_c(i);
            if (a.length == 3) l.add(a);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.trees.clear();
        NBTTagList list = nbt.getTagList("Trees", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Tree t = new Tree();
            t.x = c.getInteger("X");
            t.y = c.getInteger("Y");
            t.z = c.getInteger("Z");
            t.seed = c.getLong("Seed");
            t.facesSpawned = c.getBoolean("FacesSpawned");
            t.defeated = c.getBoolean("Defeated");
            readList(c, "LargeFaces", t.largeFaces);
            readList(c, "SmallFaces", t.smallFaces);
            readList(c, "WispsGenerated", t.wispsGenerated);
            readList(c, "WispsNotGenerated", t.wispsNotGenerated);
            List<int[]> locked = new ArrayList<int[]>();
            readList(c, "LockedWisps", locked);
            for (int[] p : locked) t.lockedWisps.add(key(p));
            this.trees.add(t);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Tree t : this.trees) {
            NBTTagCompound c = new NBTTagCompound();
            c.setInteger("X", t.x);
            c.setInteger("Y", t.y);
            c.setInteger("Z", t.z);
            c.setLong("Seed", t.seed);
            c.setBoolean("FacesSpawned", t.facesSpawned);
            c.setBoolean("Defeated", t.defeated);
            c.setTag("LargeFaces", writeList(t.largeFaces));
            c.setTag("SmallFaces", writeList(t.smallFaces));
            c.setTag("WispsGenerated", writeList(t.wispsGenerated));
            c.setTag("WispsNotGenerated", writeList(t.wispsNotGenerated));
            List<int[]> locked = new ArrayList<int[]>();
            for (int[] p : t.wispsGenerated) if (t.isLocked(p)) locked.add(p);
            for (int[] p : t.wispsNotGenerated) if (t.isLocked(p)) locked.add(p);
            c.setTag("LockedWisps", writeList(locked));
            list.appendTag(c);
        }
        nbt.setTag("Trees", list);
    }
}
