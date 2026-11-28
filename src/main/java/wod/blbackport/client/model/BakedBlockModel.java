package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;
import net.minecraft.client.model.TexturedQuad;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;

/**
 * A 1.12 BL "baked ModelBase" block model (ModelFromModelBase: a Techne/Tabula ModelBase whose texture sheet is one
 * block-atlas sprite) for 1.7.10: the boxes of the ModelBase are transformed once into quads in block space, which an
 * ISimpleBlockRenderingHandler then writes into the chunk with the Tessellator.
 * <p>
 * Transform: like ModelRenderer.render in 1.7.10 (translate offset, translate rotation point, rotate Z, Y, X, children
 * inside), then the entity render convention: the model's y = 24 px is the ground, model -z faces north. Block space
 * = (x/16 + 0.5, 1.5 - y/16, 0.5 - z/16), a proper rotation, so the quad winding of ModelBox stays front-facing.
 * UVs stay normalised to the model sheet; {@code vScale} squeezes them when the sheet was padded to a square sprite
 * (1.7.10 atlas sprites must be square, e.g. a 64x32 sheet stored as 64x64 gets vScale 0.5).
 */
@SideOnly(Side.CLIENT)
public final class BakedBlockModel {

    /** Per quad: 4 vertices x (x, y, z, u, v), then the normal (x, y, z). */
    private static final int STRIDE = 23;

    private final float[] data;
    private final int quadCount;

    public BakedBlockModel(ModelBase model, float vScale) {
        List<float[]> quads = new ArrayList<float[]>();
        Set<ModelRenderer> children = new HashSet<ModelRenderer>();
        for (Object o : model.boxList) { // boxList
            ModelRenderer r = (ModelRenderer) o;
            if (r.childModels != null) children.addAll(r.childModels); // childModels
        }
        for (Object o : model.boxList) {
            ModelRenderer r = (ModelRenderer) o;
            if (!children.contains(r)) bake(r, Mat.identity(), vScale, quads);
        }
        this.quadCount = quads.size();
        this.data = new float[quadCount * STRIDE];
        for (int i = 0; i < quadCount; i++) System.arraycopy(quads.get(i), 0, data, i * STRIDE, STRIDE);
    }

    private static void bake(ModelRenderer r, Mat parent, float vScale, List<float[]> out) {
        if (r.isHidden || !r.showModel) return; // isHidden, !showModel
        // pixels; offsetX/Y/Z are glTranslated without the 1/16 scale in 1.7.10, so they are block units
        Mat m = parent.mul(Mat.translate(r.offsetX * 16.0, r.offsetY * 16.0, r.offsetZ * 16.0))
                .mul(Mat.translate(r.rotationPointX, r.rotationPointY, r.rotationPointZ))
                .mul(Mat.rotZ(r.rotateAngleZ)).mul(Mat.rotY(r.rotateAngleY)).mul(Mat.rotX(r.rotateAngleX));
        if (r.cubeList != null) { // cubeList
            for (Object b : r.cubeList) {
                TexturedQuad[] tq = ReflectionHelper.getPrivateValue(ModelBox.class, (ModelBox) b, "field_78254_i", "quadList");
                for (TexturedQuad q : tq) {
                    float[] f = bakeQuad(q, m, vScale);
                    if (f != null) out.add(f); // zero-area faces of flat (0-thick) boxes
                }
            }
        }
        if (r.childModels != null) {
            for (Object c : r.childModels) bake((ModelRenderer) c, m, vScale, out);
        }
    }

    private static float[] bakeQuad(TexturedQuad q, Mat m, float vScale) {
        float[] f = new float[STRIDE];
        double[][] p = new double[4][];
        for (int i = 0; i < 4; i++) {
            // 1.12 ModelFromModelBase: (x + 0.5, 1.5 - y, z + 0.5), a mirror (only y flipped); vertex order reversed
            // so the faces stay front-facing (0.66 and before used 0.5 - z: every model was mirrored north-south)
            PositionTextureVertex v = q.vertexPositions[3 - i];
            double[] t = m.apply(v.vector3D.xCoord, v.vector3D.yCoord, v.vector3D.zCoord);
            p[i] = new double[]{t[0] / 16.0 + 0.5, 1.5 - t[1] / 16.0, 0.5 + t[2] / 16.0};
            f[i * 5] = (float) p[i][0];
            f[i * 5 + 1] = (float) p[i][1];
            f[i * 5 + 2] = (float) p[i][2];
            f[i * 5 + 3] = v.texturePositionX;
            f[i * 5 + 4] = v.texturePositionY * vScale;
        }
        // face normal (v1 - v0) x (v2 - v0): counter-clockwise front face, as GL culls it
        double ax = p[1][0] - p[0][0], ay = p[1][1] - p[0][1], az = p[1][2] - p[0][2];
        double bx = p[2][0] - p[0][0], by = p[2][1] - p[0][1], bz = p[2][2] - p[0][2];
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0E-9) return null;
        nx /= len; ny /= len; nz /= len;
        f[20] = (float) nx;
        f[21] = (float) ny;
        f[22] = (float) nz;
        return f;
    }

    private float[] eyes;

    /**
     * 0.131: where two glowing eyes go on this model (simulacra): the highest front-facing (normal -z) quad, eyes at 30%
     * and 70% of its width and 70% of its height, just in front of it. {x1, x2, y, z, half size}, block units.
     */
    public float[] eyes() {
        if (this.eyes != null) return this.eyes;
        int best = -1;
        float bestTop = -1;
        for (int q = 0; q < this.quadCount; q++) {
            int o = q * STRIDE;
            if (this.data[o + 22] > -0.9F) continue;
            float top = -1, x0 = 9, x1 = -9;
            for (int i = 0; i < 4; i++) { top = Math.max(top, this.data[o + i * 5 + 1]); x0 = Math.min(x0, this.data[o + i * 5]); x1 = Math.max(x1, this.data[o + i * 5]); }
            if (x1 - x0 < 0.12F) continue; // too narrow for two eyes
            if (top > bestTop + 0.001F) { bestTop = top; best = q; }
        }
        if (best < 0) return this.eyes = new float[0];
        int o = best * STRIDE;
        float x0 = 9, x1 = -9, y0 = 9, y1 = -9, z = 9;
        for (int i = 0; i < 4; i++) {
            x0 = Math.min(x0, this.data[o + i * 5]); x1 = Math.max(x1, this.data[o + i * 5]);
            y0 = Math.min(y0, this.data[o + i * 5 + 1]); y1 = Math.max(y1, this.data[o + i * 5 + 1]);
            z = Math.min(z, this.data[o + i * 5 + 2]);
        }
        float w = x1 - x0, half = Math.min(w * 0.07F, 0.03F);
        return this.eyes = new float[]{x0 + w * 0.3F, x0 + w * 0.7F, y0 + (y1 - y0) * 0.7F, z - 0.004F, half};
    }

    /** Draws the eyes of eyes() into the chunk, full bright, turned like renderWorld. */
    public void renderEyes(Tessellator t, IIcon icon, double x, double y, double z, float yawDeg) {
        float[] e = this.eyes();
        if (e.length == 0) return;
        double a = Math.toRadians(yawDeg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        t.setBrightness(0xF000F0); // setBrightness: full
        t.setColorOpaque_F(1.0F, 1.0F, 1.0F);
        float h = e[4];
        double u0 = icon.getMinU(), u1 = icon.getMaxU(), v0 = icon.getMinV(), v1 = icon.getMaxV();
        for (int k = 0; k < 2; k++) {
            float cx = e[k], cy = e[2], cz = e[3];
            float[][] c = {{cx - h, cy - h}, {cx - h, cy + h}, {cx + h, cy + h}, {cx + h, cy - h}};
            double[][] uv = {{u0, v1}, {u0, v0}, {u1, v0}, {u1, v1}};
            for (int i = 0; i < 4; i++) { // facing -z: counter-clockwise seen from -z
                float px = c[i][0] - 0.5F, pz = cz - 0.5F;
                float rx = px * cos - pz * sin, rz = px * sin + pz * cos;
                t.addVertexWithUV(x + rx + 0.5, y + c[i][1], z + rz + 0.5, uv[i][0], uv[i][1]);
            }
        }
    }

    /**
     * Writes the model into the chunk being built (Tessellator already drawing). (x, y, z) is the block corner plus the
     * block offset; yawDeg turns the model around the vertical axis through the block centre (clockwise seen from
     * above, like the "y" of a 1.12 blockstate). Shading by normal like vanilla block faces.
     */
    public void renderWorld(Tessellator t, IIcon icon, double x, double y, double z, float yawDeg, int brightness,
                            float r, float g, float b) {
        double a = Math.toRadians(yawDeg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        t.setBrightness(brightness); // setBrightness
        for (int q = 0; q < quadCount; q++) {
            int o = q * STRIDE;
            float nx = data[o + 20], ny = data[o + 21], nz = data[o + 22];
            float rnx = nx * cos - nz * sin, rnz = nx * sin + nz * cos;
            float shade = rnx * rnx * 0.6F + rnz * rnz * 0.8F + ny * ny * (ny > 0 ? 1.0F : 0.5F);
            t.setColorOpaque_F(r * shade, g * shade, b * shade); // setColorOpaque_F
            for (int i = 0; i < 4; i++) {
                int v = o + i * 5;
                float px = data[v] - 0.5F, pz = data[v + 2] - 0.5F;
                float rx = px * cos - pz * sin, rz = px * sin + pz * cos;
                t.addVertexWithUV(x + rx + 0.5, y + data[v + 1], z + rz + 0.5,
                        icon.getInterpolatedU(data[v + 3] * 16.0), icon.getInterpolatedV(data[v + 4] * 16.0)); // addVertexWithUV
            }
        }
    }

    /**
     * Like renderWorld, for a model attached to a neighbour (1.12 blockstate "x"/"y" rotations of barnacles): the
     * model's up direction is turned away from the block it hangs on. attachSide = ForgeDirection index of that block:
     * 0 below (model as is), 1 above (upside down), 2 north, 3 south, 4 west, 5 east. Rotation about the block centre.
     */
    public void renderAttached(Tessellator t, IIcon icon, double x, double y, double z, int attachSide, float yawDeg,
                               int brightness) {
        double a = Math.toRadians(yawDeg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        t.setBrightness(brightness);
        float[] p = new float[3], n = new float[3];
        for (int q = 0; q < quadCount; q++) {
            int o = q * STRIDE;
            n[0] = data[o + 20] * cos - data[o + 22] * sin;
            n[1] = data[o + 21];
            n[2] = data[o + 20] * sin + data[o + 22] * cos;
            orient(n, attachSide);
            float shade = n[0] * n[0] * 0.6F + n[2] * n[2] * 0.8F + n[1] * n[1] * (n[1] > 0 ? 1.0F : 0.5F);
            t.setColorOpaque_F(shade, shade, shade);
            for (int i = 0; i < 4; i++) {
                int v = o + i * 5;
                float px = data[v] - 0.5F, pz = data[v + 2] - 0.5F;
                p[0] = px * cos - pz * sin;
                p[1] = data[v + 1] - 0.5F;
                p[2] = px * sin + pz * cos;
                orient(p, attachSide);
                t.addVertexWithUV(x + p[0] + 0.5, y + p[1] + 0.5, z + p[2] + 0.5,
                        icon.getInterpolatedU(data[v + 3] * 16.0), icon.getInterpolatedV(data[v + 4] * 16.0));
            }
        }
    }

    /** Turns +y away from the attached side (see renderAttached), in place, centred coordinates. */
    private static void orient(float[] v, int attachSide) {
        float x = v[0], y = v[1], z = v[2];
        switch (attachSide) {
            case 1: v[1] = -y; v[2] = -z; break;          // 180 about X
            case 2: v[1] = -z; v[2] = y; break;           // +90 about X: up -> south
            case 3: v[1] = z; v[2] = -y; break;           // -90 about X: up -> north
            case 4: v[0] = y; v[1] = -x; break;           // -90 about Z: up -> east
            case 5: v[0] = -y; v[1] = x; break;           // +90 about Z: up -> west
            default: break;
        }
    }

    /** Item / inventory rendering: own draw call, GL normals for the item lighting, centred on the origin. */
    public void renderInventory(IIcon icon, float yawDeg) {
        Tessellator t = Tessellator.instance;
        double a = Math.toRadians(yawDeg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        t.startDrawingQuads(); // startDrawingQuads
        for (int q = 0; q < quadCount; q++) {
            int o = q * STRIDE;
            float nx = data[o + 20], nz = data[o + 22];
            t.setNormal(nx * cos - nz * sin, data[o + 21], nx * sin + nz * cos); // setNormal
            for (int i = 0; i < 4; i++) {
                int v = o + i * 5;
                float px = data[v] - 0.5F, pz = data[v + 2] - 0.5F;
                t.addVertexWithUV(px * cos - pz * sin, data[v + 1] - 0.5, px * sin + pz * cos,
                        icon.getInterpolatedU(data[v + 3] * 16.0), icon.getInterpolatedV(data[v + 4] * 16.0));
            }
        }
        t.draw(); // draw
    }

    /** Minimal 4x4 affine matrix (row-major 3x4) in pixels. */
    private static final class Mat {
        final double[] m;

        Mat(double[] m) { this.m = m; }

        static Mat identity() { return new Mat(new double[]{1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0}); }

        static Mat translate(double x, double y, double z) { return new Mat(new double[]{1, 0, 0, x, 0, 1, 0, y, 0, 0, 1, z}); }

        static Mat rotX(float a) {
            double c = Math.cos(a), s = Math.sin(a);
            return new Mat(new double[]{1, 0, 0, 0, 0, c, -s, 0, 0, s, c, 0});
        }

        static Mat rotY(float a) {
            double c = Math.cos(a), s = Math.sin(a);
            return new Mat(new double[]{c, 0, s, 0, 0, 1, 0, 0, -s, 0, c, 0});
        }

        static Mat rotZ(float a) {
            double c = Math.cos(a), s = Math.sin(a);
            return new Mat(new double[]{c, -s, 0, 0, s, c, 0, 0, 0, 0, 1, 0});
        }

        Mat mul(Mat o) {
            double[] a = m, b = o.m, r = new double[12];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 4; j++) {
                    double v = a[i * 4] * b[j] + a[i * 4 + 1] * b[4 + j] + a[i * 4 + 2] * b[8 + j];
                    if (j == 3) v += a[i * 4 + 3];
                    r[i * 4 + j] = v;
                }
            }
            return new Mat(r);
        }

        double[] apply(double x, double y, double z) {
            return new double[]{m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7],
                    m[8] * x + m[9] * y + m[10] * z + m[11]};
        }
    }
}
