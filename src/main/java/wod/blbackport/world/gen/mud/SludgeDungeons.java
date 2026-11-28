package wod.blbackport.world.gen.mud;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.event.world.ExplosionEvent;

/**
 * The Sludge Worm Dungeons of a world: what the 1.12 generator keeps in the BL world storage (LocationSludgeWormDungeon,
 * the named sub-locations and the location guard). Per dungeon: the structure position, the main bounds (1.12: x/z -3..29,
 * y -58..+30 around it), named boxes (maze, barrishee_lair, winding_walkways, crypt_tunnels, crypt, pit) for the later
 * parts (fog, spawns, loot), and the guard: one bit per block of the main bounds. A guarded block cannot be broken or
 * replaced by a player in survival and is not destroyed by explosions while the dungeon is not defeated (boss, part 8).
 * File data/wodblbackport_sludge_worm_dungeons.dat of the Betweenlands dimension.
 */
public class SludgeDungeons extends WorldSavedData {

    public static final String NAME = "wodblbackport_sludge_worm_dungeons";
    public final List<Dungeon> dungeons = new ArrayList<Dungeon>();

    public SludgeDungeons(String name) {
        super(name);
    }

    public static SludgeDungeons get(World world) {
        SludgeDungeons data = (SludgeDungeons) world.perWorldStorage.loadData(SludgeDungeons.class, NAME);
        if (data == null) {
            data = new SludgeDungeons(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    /** Axis-aligned box of whole blocks, corners in any order (like the 1.12 AxisAlignedBB constructor), inclusive. */
    public static final class Box {
        public final int minX, minY, minZ, maxX, maxY, maxZ;

        public Box(int x1, int y1, int z1, int x2, int y2, int z2) {
            this.minX = Math.min(x1, x2);
            this.minY = Math.min(y1, y2);
            this.minZ = Math.min(z1, z2);
            this.maxX = Math.max(x1, x2);
            this.maxY = Math.max(y1, y2);
            this.maxZ = Math.max(z1, z2);
        }

        public boolean contains(int x, int y, int z) {
            return x >= this.minX && x <= this.maxX && y >= this.minY && y <= this.maxY && z >= this.minZ && z <= this.maxZ;
        }

        public boolean intersects(Box o) {
            return o.maxX >= this.minX && o.minX <= this.maxX && o.maxY >= this.minY && o.minY <= this.maxY && o.maxZ >= this.minZ && o.minZ <= this.maxZ;
        }

        int[] toArray() { return new int[]{this.minX, this.minY, this.minZ, this.maxX, this.maxY, this.maxZ}; }

        static Box of(int[] a) { return new Box(a[0], a[1], a[2], a[3], a[4], a[5]); }
    }

    public static class Dungeon {
        public int x, y, z;
        public long seed;
        public boolean defeated;
        public Box bounds;
        public final Map<String, List<Box>> areas = new LinkedHashMap<String, List<Box>>();
        public BitSet guard = new BitSet();

        public Dungeon(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.bounds = mainBounds(x, y, z);
        }

        public void addArea(String name, Box... boxes) {
            List<Box> l = this.areas.get(name);
            if (l == null) this.areas.put(name, l = new ArrayList<Box>());
            for (Box b : boxes) l.add(b);
        }

        public boolean isInside(String area, int px, int py, int pz) {
            List<Box> l = this.areas.get(area);
            if (l != null) for (Box b : l) if (b.contains(px, py, pz)) return true;
            return false;
        }

        private int index(int px, int py, int pz) {
            if (!this.bounds.contains(px, py, pz)) return -1;
            int sx = this.bounds.maxX - this.bounds.minX + 1, sz = this.bounds.maxZ - this.bounds.minZ + 1;
            return ((py - this.bounds.minY) * sz + (pz - this.bounds.minZ)) * sx + (px - this.bounds.minX);
        }

        public void setGuarded(int px, int py, int pz, boolean guarded) {
            int i = this.index(px, py, pz);
            if (i >= 0) this.guard.set(i, guarded);
        }

        public boolean isGuarded(int px, int py, int pz) {
            int i = this.index(px, py, pz);
            return i >= 0 && !this.defeated && this.guard.get(i);
        }
    }

    /** 1.12: new AxisAlignedBB(x - 3, y + 30, z - 3, x + 29, y - 58, z + 29). */
    public static Box mainBounds(int x, int y, int z) {
        return new Box(x - 3, y + 30, z - 3, x + 29, y - 58, z + 29);
    }

    public Dungeon dungeonAt(int x, int y, int z) {
        for (Dungeon d : this.dungeons) if (d.bounds.contains(x, y, z)) return d;
        return null;
    }

    public boolean overlaps(Box box) {
        for (Dungeon d : this.dungeons) if (d.bounds.intersects(box)) return true;
        return false;
    }

    public boolean isGuarded(int x, int y, int z) {
        Dungeon d = this.dungeonAt(x, y, z);
        return d != null && d.isGuarded(x, y, z);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) { // readFromNBT
        this.dungeons.clear();
        NBTTagList list = nbt.getTagList("Dungeons", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Dungeon d = new Dungeon(c.getInteger("X"), c.getInteger("Y"), c.getInteger("Z"));
            d.seed = c.getLong("Seed");
            d.defeated = c.getBoolean("Defeated");
            d.guard = BitSet.valueOf(c.getByteArray("Guard"));
            NBTTagCompound areas = c.getCompoundTag("Areas");
            for (Object key : areas.func_150296_c()) {
                NBTTagList boxes = areas.getTagList((String) key, 11);
                List<Box> l = new ArrayList<Box>();
                for (int j = 0; j < boxes.tagCount(); j++) {
                    int[] a = boxes.func_150306_c(j);
                    if (a.length == 6) l.add(Box.of(a));
                }
                d.areas.put((String) key, l);
            }
            this.dungeons.add(d);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) { // writeToNBT
        NBTTagList list = new NBTTagList();
        for (Dungeon d : this.dungeons) {
            NBTTagCompound c = new NBTTagCompound();
            c.setInteger("X", d.x);
            c.setInteger("Y", d.y);
            c.setInteger("Z", d.z);
            c.setLong("Seed", d.seed);
            c.setBoolean("Defeated", d.defeated);
            c.setByteArray("Guard", d.guard.toByteArray());
            NBTTagCompound areas = new NBTTagCompound();
            for (Map.Entry<String, List<Box>> e : d.areas.entrySet()) {
                NBTTagList boxes = new NBTTagList();
                for (Box b : e.getValue()) boxes.appendTag(new NBTTagIntArray(b.toArray()));
                areas.setTag(e.getKey(), boxes);
            }
            c.setTag("Areas", areas);
            list.appendTag(c);
        }
        nbt.setTag("Dungeons", list);
    }

    /** The location guard: survival players cannot break or replace guarded blocks, explosions skip them. */
    public static class Events {

        /**
         * 0.92 (author): inside an undefeated dungeon only its own creatures appear (the submod's mobs and the leeches the
         * Sludge Menace spits); others joining the world there (BL 1.7.10 cave spawns such as wights, chiromaws, swamp hags,
         * sludges) are cancelled. Tamed animals with an owner and named mobs are left alone.
         */
        @SubscribeEvent
        public void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
            if (event.world.isRemote || !(event.entity instanceof net.minecraft.entity.EntityLiving)) return;
            net.minecraft.entity.EntityLiving e = (net.minecraft.entity.EntityLiving) event.entity;
            if (e.getClass().getName().startsWith("wod.blbackport.") || e instanceof thebetweenlands.entities.mobs.EntityLeech) return;
            if (e.hasCustomNameTag()) return; // hasCustomNameTag
            if (e instanceof net.minecraft.entity.IEntityOwnable && ((net.minecraft.entity.IEntityOwnable) e).func_152113_b() != null
                    && !((net.minecraft.entity.IEntityOwnable) e).func_152113_b().isEmpty()) return; // owner name
            int x = net.minecraft.util.MathHelper.floor_double(e.posX), y = net.minecraft.util.MathHelper.floor_double(e.posY), z = net.minecraft.util.MathHelper.floor_double(e.posZ);
            Dungeon d = get(event.world).dungeonAt(x, y, z);
            if (d != null && !d.defeated) event.setCanceled(true);
        }

        private static boolean guarded(World w, int x, int y, int z) {
            return !w.isRemote && get(w).isGuarded(x, y, z);
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onBreak(BlockEvent.BreakEvent event) {
            EntityPlayer p = event.getPlayer();
            if (p != null && p.capabilities.isCreativeMode) return;
            if (guarded(event.world, event.x, event.y, event.z)) event.setCanceled(true);
        }

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onPlace(BlockEvent.PlaceEvent event) {
            if (event.player != null && event.player.capabilities.isCreativeMode) return;
            if (guarded(event.world, event.x, event.y, event.z)) event.setCanceled(true);
        }

        @SubscribeEvent
        public void onExplosion(ExplosionEvent.Detonate event) {
            if (event.world.isRemote) return;
            SludgeDungeons data = get(event.world);
            if (data.dungeons.isEmpty()) return;
            for (Iterator<ChunkPosition> it = event.getAffectedBlocks().iterator(); it.hasNext(); ) {
                ChunkPosition c = it.next();
                if (data.isGuarded(c.chunkPosX, c.chunkPosY, c.chunkPosZ)) it.remove();
            }
        }
    }
}
