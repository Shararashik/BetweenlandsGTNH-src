package wod.blbackport.util;

/** 1.8+ MathHelper.getPositionRandom / getCoordinateRandom: the hash vanilla uses for random block models and offsets. */
public final class PosRandom {

    private PosRandom() {
    }

    public static long hash(int x, int y, int z) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return l;
    }

    /** Index into a weighted model list, as 1.12 WeightedBakedModel: abs((int) rand >> 16) % totalWeight. */
    public static int weighted(int x, int y, int z, int totalWeight) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return Math.abs((int) l >> 16) % totalWeight;
    }
}
