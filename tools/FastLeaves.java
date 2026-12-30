import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Makes the opaque "fast graphics" leaves texture from a 1.12 leaves texture (1.12 has only the cutout one):
 * transparent pixels become the average colour of the opaque ones darkened to 55%, like the BL 1.7.10 *Fast textures.
 * Usage: java FastLeaves.java in.png out.png
 */
public class FastLeaves {
    public static void main(String[] a) throws Exception {
        BufferedImage in = ImageIO.read(new File(a[0]));
        int w = in.getWidth(), h = in.getHeight();
        long r = 0, g = 0, b = 0, n = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = in.getRGB(x, y);
            if ((c >>> 24) > 127) { r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; n++; }
        }
        int fill = 0xFF000000 | (int) (r / n * 0.55) << 16 | (int) (g / n * 0.55) << 8 | (int) (b / n * 0.55);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = in.getRGB(x, y);
            out.setRGB(x, y, (c >>> 24) > 127 ? (c | 0xFF000000) : fill);
        }
        ImageIO.write(out, "png", new File(a[1]));
    }
}
