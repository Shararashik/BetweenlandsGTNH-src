import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * Cuts a vertical animation sheet (frames of width x width, as in 1.12 textures with .mcmeta) into single frames
 * <outPrefix>0.png, <outPrefix>1.png, ... Run with: java tools/SplitFrames.java sheet.png out/dir/name_
 */
public class SplitFrames {
    public static void main(String[] a) throws Exception {
        BufferedImage img = ImageIO.read(new File(a[0]));
        int w = img.getWidth();
        int n = img.getHeight() / w;
        for (int i = 0; i < n; i++) {
            BufferedImage f = new BufferedImage(w, w, BufferedImage.TYPE_INT_ARGB);
            f.getGraphics().drawImage(img.getSubimage(0, i * w, w, w), 0, 0, null);
            ImageIO.write(f, "png", new File(a[1] + i + ".png"));
        }
        System.out.println(n + " frames");
    }
}
