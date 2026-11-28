package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import thebetweenlands.blocks.stalactite.StalactiteHelper;

/**
 * Port of thebetweenlands.client.render.model.SpikeRenderer (1.12): a stalactite-shaped spike of `length` segments,
 * built once into quads (QuadBuilder + BakedQuad in 1.12) and drawn with the 1.7.10 Tessellator. UVs are 0..16 sprite
 * coordinates as in QuadBuilder (IIcon.getInterpolatedU/V); normals are computed per quad for entity lighting.
 * StalactiteHelper.getValsFor is identical in the 1.7.10 Betweenlands.
 */
@SideOnly(Side.CLIENT)
public class SpikeRenderer {

    private final List<double[]> quads = new ArrayList<double[]>(); // 4 vertices * (x, y, z, u, v) + normal (3)
    public final int length;
    public final float widthScale, heightScale, offsetScale;
    public final int bx, by, bz;
    public final double x, y, z;

    public SpikeRenderer(int length, float widthScale, float heightScale, float offsetScale, long seed, double x, double y, double z) {
        this.length = length;
        this.widthScale = widthScale;
        this.heightScale = heightScale;
        this.offsetScale = offsetScale;
        Random rand = new Random();
        rand.setSeed(seed);
        this.bx = rand.nextInt();
        this.by = rand.nextInt(128);
        this.bz = rand.nextInt();
        this.x = x;
        this.y = y;
        this.z = z;
    }

    private IIcon sprite;
    private final double[] pending = new double[20];
    private int pendingCount;

    private void vertex(double vx, double vy, double vz, float u, float v) {
        int o = this.pendingCount * 5;
        this.pending[o] = vx;
        this.pending[o + 1] = vy;
        this.pending[o + 2] = vz;
        this.pending[o + 3] = this.sprite.getInterpolatedU(u); // getInterpolatedU
        this.pending[o + 4] = this.sprite.getInterpolatedV(v); // getInterpolatedV
        if (++this.pendingCount == 4) {
            double[] q = new double[23];
            System.arraycopy(this.pending, 0, q, 0, 20);
            double ax = q[10] - q[0], ay = q[11] - q[1], az = q[12] - q[2];
            double bx = q[15] - q[5], by = q[16] - q[6], bz = q[17] - q[7];
            double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len > 1.0E-9D) {
                q[20] = nx / len;
                q[21] = ny / len;
                q[22] = nz / len;
            }
            this.quads.add(q);
            this.pendingCount = 0;
        }
    }

    public SpikeRenderer build(IIcon bottomSprite, IIcon midSprite) {
        this.quads.clear();
        for (int y = 0; y < this.length; ++y) {
            int distUp = this.length - 1 - y;
            float height = 1.0F;
            int totalHeight = 1 + y + distUp;
            double squareAmount = 1.2D;
            // noTop = true, noBottom = false in the 1.12 code
            double halfTotalHeightSQ = Math.pow(totalHeight, squareAmount);
            float distToMidBottom = Math.abs(distUp + 1);
            float distToMidTop = Math.abs(distUp);
            int minValBottom = 1;
            int minValTop = distUp == 0 ? 0 : 1;
            int scaledValBottom = (int) (Math.pow(distToMidBottom, squareAmount) / halfTotalHeightSQ * (8 - minValBottom)) + minValBottom;
            int scaledValTop = (int) (Math.pow(distToMidTop, squareAmount) / halfTotalHeightSQ * (8 - minValTop)) + minValTop;
            float umin = 0.0F, umax = 16.0F, vmin = 0.0F, vmax = 16.0F;
            float halfSize = scaledValBottom / 16.0F * this.widthScale;
            float halfSizeTexW = halfSize * (umax - umin);
            float halfSize1 = scaledValTop / 16.0F * this.widthScale;
            float halfSizeTex1 = halfSize1 * (umax - umin);
            StalactiteHelper core = StalactiteHelper.getValsFor(this.bx, this.by + y, this.bz);
            if (y == 0) { // y == 0 && !noBottom: the base sits in the middle
                core.bX = 0.5D;
                core.bZ = 0.5D;
            }
            core.bX *= this.offsetScale;
            core.tX *= this.offsetScale;
            core.bZ *= this.offsetScale;
            core.tZ *= this.offsetScale;
            core.bX += this.x;
            core.tX += this.x;
            core.bZ += this.z;
            core.tZ += this.z;
            this.sprite = y == 0 ? bottomSprite : midSprite;

            double yb = this.y + y * this.heightScale, yt = this.y + (y + height) * this.heightScale;
            vertex(core.bX - halfSize, yb, core.bZ - halfSize, umin + halfSizeTexW * 2.0F, vmax);
            vertex(core.bX - halfSize, yb, core.bZ + halfSize, umin, vmax);
            vertex(core.tX - halfSize1, yt, core.tZ + halfSize1, umin, vmin);
            vertex(core.tX - halfSize1, yt, core.tZ - halfSize1, umin + halfSizeTex1 * 2.0F, vmin);
            vertex(core.bX + halfSize, yb, core.bZ + halfSize, umin + halfSizeTexW * 2.0F, vmax);
            vertex(core.bX + halfSize, yb, core.bZ - halfSize, umin, vmax);
            vertex(core.tX + halfSize1, yt, core.tZ - halfSize1, umin, vmin);
            vertex(core.tX + halfSize1, yt, core.tZ + halfSize1, umin + halfSizeTex1 * 2.0F, vmin);
            vertex(core.bX + halfSize, yb, core.bZ - halfSize, umin + halfSizeTexW * 2.0F, vmax);
            vertex(core.bX - halfSize, yb, core.bZ - halfSize, umin, vmax);
            vertex(core.tX - halfSize1, yt, core.tZ - halfSize1, umin, vmin);
            vertex(core.tX + halfSize1, yt, core.tZ - halfSize1, umin + halfSizeTex1 * 2.0F, vmin);
            vertex(core.bX - halfSize, yb, core.bZ + halfSize, umin + halfSizeTexW * 2.0F, vmax);
            vertex(core.bX + halfSize, yb, core.bZ + halfSize, umin, vmax);
            vertex(core.tX + halfSize1, yt, core.tZ + halfSize1, umin, vmin);
            vertex(core.tX - halfSize1, yt, core.tZ + halfSize1, umin + halfSizeTex1 * 2.0F, vmin);
            if (distUp == 0) { // top cap; the 1.12 code does not apply heightScale here
                double yc = this.y + y + height;
                vertex(core.tX - halfSize1, yc, core.tZ - halfSize1, umin, vmin);
                vertex(core.tX - halfSize1, yc, core.tZ + halfSize1, umin + halfSizeTex1 * 2.0F, vmin);
                vertex(core.tX + halfSize1, yc, core.tZ + halfSize1, umin + halfSizeTex1 * 2.0F, vmin + halfSizeTex1 * 2.0F);
                vertex(core.tX + halfSize1, yc, core.tZ - halfSize1, umin, vmin + halfSizeTex1 * 2.0F);
            }
            if (y == 0) { // bottom cap
                double yc = this.y + y;
                vertex(core.bX - halfSize, yc, core.bZ + halfSize, umin + halfSizeTexW * 2.0F, vmin);
                vertex(core.bX - halfSize, yc, core.bZ - halfSize, umin, vmin);
                vertex(core.bX + halfSize, yc, core.bZ - halfSize, umin, vmin + halfSizeTexW * 2.0F);
                vertex(core.bX + halfSize, yc, core.bZ + halfSize, umin + halfSizeTexW * 2.0F, vmin + halfSizeTexW * 2.0F);
            }
        }
        return this;
    }

    /** Adds the quads to a Tessellator that is drawing GL_QUADS. */
    public void upload(Tessellator t) {
        for (double[] q : this.quads) {
            t.setNormal((float) q[20], (float) q[21], (float) q[22]); // setNormal
            for (int i = 0; i < 4; i++) {
                int o = i * 5;
                t.addVertexWithUV(q[o], q[o + 1], q[o + 2], q[o + 3], q[o + 4]); // addVertexWithUV
            }
        }
    }
}
