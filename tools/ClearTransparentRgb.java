import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Sets RGB of fully transparent pixels to black (overlay/glow textures). Additive passes (GL_ONE, GL_ONE) add the RGB
 * of every fragment the alpha test lets through, and under an Angelica shaderpack transparent pixels are not cut, so
 * coloured transparent pixels make the whole mob glow. Visible pixels are not changed.
 * Run: java tools/ClearTransparentRgb.java in.png out.png
 */
public class ClearTransparentRgb {
    public static void main(String[] a) throws Exception {
        BufferedImage img = ImageIO.read(new File(a[0]));
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) {
            int p = img.getRGB(x, y);
            if ((p >>> 24) == 0 && p != 0) { p = 0; n++; }
            out.setRGB(x, y, p);
        }
        ImageIO.write(out, "png", new File(a[1]));
        System.out.println(n + " pixels cleared");
    }
}
