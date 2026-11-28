package wod.blbackport.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

/**
 * Random bark textures of Weedwood (blockstate log_weedwood of Betweenlands 1.12), chosen per block position like the
 * 1.12 weighted blockstate variants. The base texture is the 1.7.10 one (same picture as 1.12 log_weedwood).
 * - Log side faces (axis x/y/z): base, 1, 2 weight 100; 3, 4 weight 10; 5, 6 weight 5 (total 330).
 * - All-bark block (weedwoodLog meta & 12 == 12, and the weedwoodBark block): the same plus 8 rare variants (weight 1
 *   each) where one horizontal face shows a hollow (texture 7 or 8) on north/south/east/west (total 338).
 * End faces, the Spoopy event textures and other BlockBLLog types (sap, rubber, weedwood) stay as the mod draws them.
 * Icons: textures/blocks/weedwood/log_weedwood_1..8 (registered in ParticleSprites).
 */
@SideOnly(Side.CLIENT)
public final class WeedwoodBarkVariants {

    /** index 1..8 = log_weedwood_1..8 */
    public static final IIcon[] ICONS = new IIcon[9];

    private static final int[] LOG_WEIGHTS = {100, 100, 100, 10, 10, 5, 5};
    // variants 7..14 of the bark block: {texture, side} with north = 2, south = 3, east = 5, west = 4
    private static final int[][] HOLLOW = {{7, 2}, {8, 2}, {7, 3}, {8, 3}, {7, 5}, {8, 5}, {7, 4}, {8, 4}};

    private WeedwoodBarkVariants() {
    }

    /**
     * @param defaultIcon what the mod draws for this face (BlockBLLog.getIcon(side, meta))
     * @param sideIcon    the normal (non-Spoopy) side icon of the block
     * @return the icon to draw
     */
    public static IIcon icon(String type, IIcon defaultIcon, IIcon sideIcon, IBlockAccess world, int x, int y, int z, int side, int meta) {
        if (defaultIcon != sideIcon || ICONS[1] == null) return defaultIcon; // top/bottom of a log, Spoopy event, textures not loaded
        boolean isLog = "weedwoodLog".equals(type);
        if (!isLog && !"weedwoodBark".equals(type)) return defaultIcon;
        int orientation = meta & 12;
        boolean allBark = !isLog || orientation == 12;
        if (!allBark) {
            // end faces of a log are drawn with the top icon anyway; side faces only reach here
            if (orientation == 0 && side < 2 || orientation == 4 && side >= 4 || orientation == 8 && (side == 2 || side == 3)) return defaultIcon;
        }
        long h = positionHash(x, y, z);
        int total = allBark ? 338 : 330;
        int r = (int) ((h >>> 16) % total);
        for (int i = 0; i < LOG_WEIGHTS.length; i++) {
            r -= LOG_WEIGHTS[i];
            if (r < 0) return i == 0 ? defaultIcon : ICONS[i];
        }
        // r in 0..7: one hollow face
        int[] hollow = HOLLOW[Math.min(r, 7)];
        return side == hollow[1] ? ICONS[hollow[0]] : defaultIcon;
    }

    /** 1.8+ MathHelper.getPositionRandom: the same hash vanilla uses for random block models. */
    public static long positionHash(int x, int y, int z) {
        long l = (long) (x * 3129871) ^ (long) z * 116129781L ^ (long) y;
        l = l * l * 42317861L + l * 11L;
        return l & Long.MAX_VALUE;
    }
}
