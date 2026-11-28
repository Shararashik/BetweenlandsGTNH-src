package wod.blbackport.world.layer;

import net.minecraft.world.WorldType;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerFuzzyZoom;
import net.minecraft.world.gen.layer.GenLayerIsland;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import thebetweenlands.world.biomes.base.BLBiomeRegistry;
import thebetweenlands.world.genlayer.GenLayerBetweenlandsBiome;
import thebetweenlands.world.genlayer.GenLayerSubBiomes;
import wod.blbackport.world.BiomeClearings;

/**
 * The Betweenlands biome layers of 1.7.10 (GenLayerBetweenlands.initializeAllBiomeGenerators, rebuilt identically: the
 * same layers and seeds, so without clearings the layout does not change) with the 3.9.6 clearing sub-biomes mixed in
 * (3.9.6 GenLayerBetweenlands): Swamplands Clearing and Sludge Plains Clearing.
 * 3.9.6 chain (biome size 4): base, 2 zooms, [Swamplands clearing branch], 1 zoom, [Sludge Plains clearing branch], 3 zooms,
 * mix of the branches, Voronoi. The branches are taken 4 and 3 zooms before the final level, so a clearing has the 1.12
 * size in blocks whatever the 1.7.10 biome size (5 zooms, Large Biomes 7). 1.7.10: the branches start from the
 * corresponding zoom of the second zoom chain (seeds 2100 + i).
 * Swamplands clearing: cells of Swamplands whose 1-cell circle is all Swamplands (GenLayerSurrounded 102), thinned 10
 * times (range 3, 25 %), 4 incrementing zooms (only the origin cell keeps the id), a circle of radius 10 final cells
 * (40 blocks) around it. Sludge Plains clearing: 2-cell circle (351), thinned 20 times (range 4, 15 %), 1 incrementing
 * zoom, circle of radius 3, 2 plain zooms (radius about 48 blocks).
 */
public final class ClearingLayers {

    private ClearingLayers() {
    }

    public static GenLayer[] build(long seed, WorldType worldType) {
        int biomeSize = GenLayer.getModdedBiomeSize(worldType, (byte) (worldType == WorldType.LARGE_BIOMES ? 7 : 5)); // LARGE_BIOMES
        GenLayer layer = new GenLayerIsland(1L);
        layer = new GenLayerFuzzyZoom(2000L, layer);
        layer = new GenLayerBetweenlandsBiome(100L, layer);
        layer = GenLayerZoom.magnify(2000L, layer, 1); // magnify
        layer = new GenLayerSubBiomes(101L, layer);
        GenLayer[] zooms = new GenLayer[biomeSize + 1];
        zooms[0] = layer;
        for (int i = 1; i <= biomeSize; i++) zooms[i] = new GenLayerZoom(2100L + (i - 1), zooms[i - 1]); // = GenLayerZoom.magnify(2100, layer, biomeSize)
        GenLayer result = zooms[biomeSize];

        BiomeClearings c = BiomeClearings.INSTANCE;
        if (c.swamplandsClearing != null && BLBiomeRegistry.swampLands != null) {
            int id = c.swamplandsClearing.biomeID; // biomeID
            GenLayer b = new LayerSurrounded(102L, zooms[Math.max(0, biomeSize - 4)], BLBiomeRegistry.swampLands.biomeID, id, 1, 1.0F);
            b = new LayerMask(b, id, id);
            b = LayerThinMask.thin(105L, b, id, 3, 0.25F, 10);
            b = new LayerTileCache(b); // 0.126
            b = LayerZoomIncrement.magnify(2345L, b, true, Math.min(4, biomeSize));
            b = new LayerCircleMask(103L, b, id, 10);
            result = new LayerMixMask(result, b);
        }
        if (c.sludgePlainsClearing != null && BLBiomeRegistry.sludgePlains != null) {
            int id = c.sludgePlainsClearing.biomeID;
            int start = Math.max(0, biomeSize - 3);
            GenLayer b = new LayerSurrounded(351L, zooms[start], BLBiomeRegistry.sludgePlains.biomeID, id, 2, 1.0F);
            b = new LayerMask(b, id, id);
            b = LayerThinMask.thin(214L, b, id, 4, 0.15F, wod.blbackport.world.BiomeClearings.sludgeThinPasses); // 1.12: 20 passes
            b = new LayerTileCache(b); // 0.126
            int remaining = biomeSize - start; // 3
            b = LayerZoomIncrement.magnify(2345L, b, true, Math.min(1, remaining));
            b = new LayerCircleMask(103L, b, id, 3);
            b = LayerZoomIncrement.magnify(2542L, b, false, Math.max(0, remaining - 1));
            result = new LayerMixMask(result, b);
        }
        GenLayerVoronoiZoom voronoi = new GenLayerVoronoiZoom(10L, result);
        voronoi.initWorldGenSeed(seed); // initWorldGenSeed
        return new GenLayer[]{null, voronoi, null};
    }

    /** 3.9.6 GenLayerSurrounded: a cell of the surrounding biome whose circle (checkRange) is all that biome becomes the sub-biome. */
    static class LayerSurrounded extends GenLayer {
        private final int checkRange, surrounding, biome;
        private final float spawnChance;

        LayerSurrounded(long seed, GenLayer parent, int surrounding, int biome, int checkRange, float spawnChance) {
            super(seed);
            this.parent = parent;
            this.surrounding = surrounding;
            this.biome = biome;
            this.checkRange = checkRange;
            this.spawnChance = spawnChance;
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int r = this.checkRange, w = sizeX + r * 2;
            int[] in = this.parent.getInts(areaX - r, areaZ - r, w, sizeZ + r * 2);
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int zz = 0; zz < sizeZ; zz++) for (int xx = 0; xx < sizeX; xx++) {
                this.initChunkSeed(areaX + xx, areaZ + zz); // initChunkSeed
                out[xx + zz * sizeX] = in[xx + r + (zz + r) * w];
                boolean surrounded = true;
                check:
                for (int xo = -r; xo <= r; xo++) for (int zo = -r; zo <= r; zo++) {
                    if (xo * xo + zo * zo <= r * r + 1 && in[xx + r + xo + (zz + r + zo) * w] != this.surrounding) {
                        surrounded = false;
                        break check;
                    }
                }
                if (surrounded && this.nextInt(10000) <= this.spawnChance * 10000.0F) out[xx + zz * sizeX] = this.biome; // nextInt
            }
            return out;
        }
    }

    /** 3.9.6 GenLayerMask: id "from" becomes "to", everything else -1. */
    static class LayerMask extends GenLayer {
        private final int from, to;

        LayerMask(GenLayer parent, int from, int to) {
            super(0L);
            this.parent = parent;
            this.from = from;
            this.to = to;
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int[] in = this.parent.getInts(areaX, areaZ, sizeX, sizeZ);
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int i = 0; i < sizeX * sizeZ; i++) out[i] = in[i] == this.from ? this.to : -1;
            return out;
        }
    }

    /**
     * 0.126: caches the thinned mask in 16x16-cell tiles. The thin chain (10..12 passes of range 3..4) widens every
     * request by 30..48 cells on each side and ran again for every biome lookup (spark: ~5% of the server tick while
     * flying over new chunks). Its output depends only on the cell coordinates and the world seed, so tiles are computed
     * once and kept (LRU, 1024 tiles per world).
     */
    static class LayerTileCache extends GenLayer {
        private static final int T = 16;
        private final java.util.LinkedHashMap<Long, int[]> tiles = new java.util.LinkedHashMap<Long, int[]>(256, 0.75F, true) {
            @Override
            protected boolean removeEldestEntry(java.util.Map.Entry<Long, int[]> e) { return this.size() > 1024; }
        };

        LayerTileCache(GenLayer parent) {
            super(0L);
            this.parent = parent;
        }

        @Override
        public void initWorldGenSeed(long worldSeed) { // initWorldGenSeed
            super.initWorldGenSeed(worldSeed);
            synchronized (this.tiles) { this.tiles.clear(); }
        }

        private int[] tile(int tx, int tz) {
            Long key = ((long) tx << 32) ^ (tz & 0xFFFFFFFFL);
            synchronized (this.tiles) {
                int[] t = this.tiles.get(key);
                if (t != null) return t;
                int[] in = this.parent.getInts(tx * T, tz * T, T, T);
                t = new int[T * T];
                System.arraycopy(in, 0, t, 0, T * T);
                this.tiles.put(key, t);
                return t;
            }
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            int tx0 = Math.floorDiv(areaX, T), tx1 = Math.floorDiv(areaX + sizeX - 1, T);
            int tz0 = Math.floorDiv(areaZ, T), tz1 = Math.floorDiv(areaZ + sizeZ - 1, T);
            for (int tz = tz0; tz <= tz1; tz++) for (int tx = tx0; tx <= tx1; tx++) {
                int[] t = this.tile(tx, tz);
                int x0 = Math.max(areaX, tx * T), x1 = Math.min(areaX + sizeX, tx * T + T);
                int z0 = Math.max(areaZ, tz * T), z1 = Math.min(areaZ + sizeZ, tz * T + T);
                for (int z = z0; z < z1; z++) {
                    System.arraycopy(t, (z - tz * T) * T + (x0 - tx * T), out, (z - areaZ) * sizeX + (x0 - areaX), x1 - x0);
                }
            }
            return out;
        }
    }

    /** 3.9.6 GenLayerThinMask: a cell of the id with another one of the id within range is removed with the chance. */
    static class LayerThinMask extends GenLayer {
        private final int id, range;
        private final float removeChance;

        LayerThinMask(long seed, GenLayer parent, int id, int range, float removeChance) {
            super(seed);
            this.parent = parent;
            this.id = id;
            this.range = range;
            this.removeChance = removeChance;
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int r = this.range, w = sizeX + r * 2;
            int[] in = this.parent.getInts(areaX - r, areaZ - r, w, sizeZ + r * 2);
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int zz = 0; zz < sizeZ; zz++) {
                cell:
                for (int xx = 0; xx < sizeX; xx++) {
                    this.initChunkSeed(areaX + xx, areaZ + zz);
                    int id = in[xx + r + (zz + r) * w];
                    out[xx + zz * sizeX] = id;
                    if (id != this.id) continue;
                    for (int xo = -r; xo <= r; xo++) for (int zo = -r; zo <= r; zo++) {
                        if ((xo != 0 || zo != 0) && xo * xo + zo * zo <= r * r + 1 && in[xx + r + xo + (zz + r + zo) * w] == this.id
                                && this.nextInt(10000) <= this.removeChance * 10000.0F) {
                            out[xx + zz * sizeX] = -1;
                            continue cell;
                        }
                    }
                }
            }
            return out;
        }

        static GenLayer thin(long seed, GenLayer layer, int id, int range, float removeChance, int num) {
            for (int i = 0; i < num; i++) layer = new LayerThinMask(seed + i, layer, id, range, removeChance);
            return layer;
        }
    }

    /** 3.9.6 GenLayerZoomIncrement: a zoom; with increment the new (non-origin) cells get id + 1, so only the origin keeps the id. */
    static class LayerZoomIncrement extends GenLayer {
        private final boolean increment;

        LayerZoomIncrement(long seed, GenLayer parent, boolean increment) {
            super(seed);
            this.parent = parent;
            this.increment = increment;
        }

        private int inc(int v) {
            return v + (this.increment && v != -1 ? 1 : 0);
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int px = areaX >> 1, pz = areaZ >> 1, psx = (sizeX >> 1) + 2, psz = (sizeZ >> 1) + 2;
            int[] in = this.parent.getInts(px, pz, psx, psz);
            int nsx = psx - 1 << 1, nsz = psz - 1 << 1;
            int[] tmp = IntCache.getIntCache(nsx * nsz);
            for (int z = 0; z < psz - 1; z++) {
                int i = (z << 1) * nsx;
                int xnzn = in[(z) * psx], xnzp = in[(z + 1) * psx];
                for (int x = 0; x < psx - 1; x++) {
                    this.initChunkSeed(x + px << 1, z + pz << 1);
                    int xpzn = in[x + 1 + z * psx], xpzp = in[x + 1 + (z + 1) * psx];
                    tmp[i] = xnzn;
                    tmp[i++ + nsx] = this.inc(this.selectRandom(new int[]{xnzn, xnzp})); // selectRandom
                    tmp[i] = this.inc(this.selectRandom(new int[]{xnzn, xpzn}));
                    tmp[i++ + nsx] = this.inc(this.selectModeOrRandom(xnzn, xpzn, xnzp, xpzp)); // selectModeOrRandom
                    xnzn = xpzn;
                    xnzp = xpzp;
                }
            }
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int z = 0; z < sizeZ; z++) System.arraycopy(tmp, (z + (areaZ & 1)) * nsx + (areaX & 1), out, z * sizeX, sizeX);
            return out;
        }

        static GenLayer magnify(long seed, GenLayer layer, boolean increment, int num) {
            for (int i = 0; i < num; i++) layer = new LayerZoomIncrement(seed, layer, increment);
            return layer;
        }
    }

    /** 3.9.6 GenLayerCircleMask: the id within the radius marks the cell, everything else -1. */
    static class LayerCircleMask extends GenLayer {
        private final int id, radius;

        LayerCircleMask(long seed, GenLayer parent, int id, int radius) {
            super(seed);
            this.parent = parent;
            this.id = id;
            this.radius = radius;
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int r = this.radius, w = sizeX + r * 2;
            int[] in = this.parent.getInts(areaX - r, areaZ - r, w, sizeZ + r * 2);
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int zz = 0; zz < sizeZ; zz++) for (int xx = 0; xx < sizeX; xx++) {
                out[xx + zz * sizeX] = -1;
                search:
                for (int xo = -r; xo <= r; xo++) for (int zo = -r; zo <= r; zo++) {
                    if (xo * xo + zo * zo <= r * r && in[xx + r + xo + (zz + r + zo) * w] == this.id) {
                        out[xx + zz * sizeX] = this.id;
                        break search;
                    }
                }
            }
            return out;
        }
    }

    /** 3.9.6 GenLayerMixMask: the mask where it is not -1, else the parent. */
    static class LayerMixMask extends GenLayer {
        private final GenLayer mask;

        LayerMixMask(GenLayer parent, GenLayer mask) {
            super(0L);
            this.parent = parent;
            this.mask = mask;
        }

        @Override
        public void initWorldGenSeed(long seed) { // initWorldGenSeed
            this.mask.initWorldGenSeed(seed);
            super.initWorldGenSeed(seed);
        }

        @Override
        public int[] getInts(int areaX, int areaZ, int sizeX, int sizeZ) {
            int[] parent = this.parent.getInts(areaX, areaZ, sizeX, sizeZ);
            int[] mask = this.mask.getInts(areaX, areaZ, sizeX, sizeZ);
            int[] out = IntCache.getIntCache(sizeX * sizeZ);
            for (int i = 0; i < sizeX * sizeZ; i++) out[i] = mask[i] != -1 ? mask[i] : parent[i];
            return out;
        }
    }
}
