import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Comparison sheet of block textures (1.7.10 vs 1.12) for the author. Input file, one row per line:
 *   Row title|label=path[#RRGGBB tint];label=path;...|label=path;...
 * The first group after the title is drawn as "1.7.10", the second as "1.12". Animated sheets: first frame only.
 * Run: java tools/TextureSheet.java rows.txt out.png
 */
public class TextureSheet {
    static final int SCALE = 4, CELL = 16 * SCALE, PAD = 8, LABEL = 28;

    public static void main(String[] a) throws Exception {
        List<String> rows = new ArrayList<>();
        for (String l : Files.readAllLines(Paths.get(a[0]))) if (!l.isBlank()) rows.add(l);
        int maxCells = 0;
        for (String r : rows) { String[] p = r.split("[|]"); maxCells = Math.max(maxCells, p[1].split(";").length + p[2].split(";").length); }
        int w = 230 + maxCells * (CELL + PAD) + 40, rowH = CELL + LABEL + 30;
        BufferedImage out = new BufferedImage(w, rows.size() * rowH + 20, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(40, 40, 40)); g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int y = 10;
        for (String r : rows) {
            String[] p = r.split("[|]");
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 15)); g.drawString(p[0], 10, y + 20);
            int x = 230;
            for (int grp = 1; grp <= 2; grp++) {
                g.setColor(grp == 1 ? new Color(255, 200, 120) : new Color(140, 210, 255));
                g.setFont(new Font("SansSerif", Font.BOLD, 13)); g.drawString(grp == 1 ? "1.7.10" : "1.12", x, y + 14);
                for (String cell : p[grp].split(";")) {
                    String[] kv = cell.split("=", 2);
                    String path = kv[1]; int tint = -1;
                    if (path.contains("#")) { tint = Integer.parseInt(path.substring(path.indexOf('#') + 1), 16); path = path.substring(0, path.indexOf('#')); }
                    BufferedImage img = ImageIO.read(new File(path));
                    int s = img.getWidth();
                    BufferedImage f = img.getSubimage(0, 0, s, Math.min(s, img.getHeight()));
                    drawChecker(g, x, y + LABEL, CELL);
                    for (int py = 0; py < f.getHeight(); py++) for (int px = 0; px < f.getWidth(); px++) {
                        int c = f.getRGB(px, py); int al = c >>> 24; if (al == 0) continue;
                        int rr = c >> 16 & 255, gg = c >> 8 & 255, bb = c & 255;
                        if (tint >= 0) { rr = rr * (tint >> 16 & 255) / 255; gg = gg * (tint >> 8 & 255) / 255; bb = bb * (tint & 255) / 255; }
                        g.setColor(new Color(rr, gg, bb, al));
                        int cs = CELL / f.getWidth();
                        g.fillRect(x + px * cs, y + LABEL + py * cs, cs, cs);
                    }
                    g.setColor(new Color(220, 220, 220)); g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                    g.drawString(kv[0], x, y + LABEL + CELL + 14);
                    x += CELL + PAD;
                }
                x += 30;
            }
            y += rowH;
        }
        ImageIO.write(out, "png", new File(a[1]));
    }

    static void drawChecker(Graphics2D g, int x, int y, int size) {
        for (int i = 0; i < size; i += 8) for (int j = 0; j < size; j += 8) {
            g.setColor(((i + j) / 8 % 2 == 0) ? new Color(70, 70, 70) : new Color(90, 90, 90));
            g.fillRect(x + i, y + j, 8, 8);
        }
    }
}
