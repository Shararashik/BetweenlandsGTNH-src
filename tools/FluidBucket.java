import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Makes a filled bucket icon the way the 1.12 dynamic bucket looks: pixels where the water bucket differs from the
 * empty bucket are the fluid; they get the colour of the fluid's still texture (first frame) at the same spot,
 * keeping the brightness of the water pixel.
 * Usage: java FluidBucket.java empty.png water.png fluid_still.png out.png
 */
public class FluidBucket {
    public static void main(String[] a) throws Exception {
        BufferedImage empty = ImageIO.read(new File(a[0]));
        BufferedImage water = ImageIO.read(new File(a[1]));
        BufferedImage fluid = ImageIO.read(new File(a[2]));
        int w = water.getWidth(), h = water.getHeight(), fw = fluid.getWidth();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int changed = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int e = empty.getRGB(x, y), wa = water.getRGB(x, y);
                if (e == wa) {
                    out.setRGB(x, y, wa);
                    continue;
                }
                int f = fluid.getRGB(x * fw / w, y * fw / w);
                float lw = lum(wa) / 255f;
                float shade = 0.7f + 0.6f * lw;
                int r = clamp((int) (((f >> 16) & 255) * shade)), g = clamp((int) (((f >> 8) & 255) * shade)), b = clamp((int) ((f & 255) * shade));
                out.setRGB(x, y, (wa & 0xFF000000) | (r << 16) | (g << 8) | b);
                changed++;
            }
        }
        ImageIO.write(out, "png", new File(a[3]));
        System.out.println("fluid pixels: " + changed);
    }

    static int lum(int c) {
        return (int) (0.3 * ((c >> 16) & 255) + 0.59 * ((c >> 8) & 255) + 0.11 * (c & 255));
    }

    static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
