package wod.blbackport.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * A 1.12 JSON block model with elements, for 1.7.10 chunk rendering: read from
 * assets/wodblbackport/models/block/NAME.json (parents in the same folder), textures "thebetweenlands:blocks/X" are
 * registered as wodblbackport:mud_dungeon/X. Supports element from/to, per-face uv (default uv from the element bounds),
 * face uv rotation, element rotation (origin, axis, angle), "shade": false and "tintindex" (multiplied by the tint
 * colour passed to render). Faces are emitted in the vertex order of 1.12 FaceBakery. The blockstate "y" rotation is
 * applied at render time (clockwise seen from above, as BakedBlockModel).
 */
@SideOnly(Side.CLIENT)
public final class JsonBlockModel {

    private static final class Quad {
        final float[] p = new float[12]; // 4 vertices x (x, y, z) in block units
        final float[] uv = new float[8]; // 4 vertices x (u, v) in pixels 0..16
        String tex;
        boolean tint, shade = true;
        float nx, ny, nz;
    }

    private final List<Quad> quads = new ArrayList<Quad>();
    private final Map<String, IIcon> icons = new HashMap<String, IIcon>();

    private static JsonObject read(String name) {
        try {
            ResourceLocation rl = new ResourceLocation(WoDBetweenlandsBackport.MODID, "models/block/" + name + ".json");
            InputStreamReader r = new InputStreamReader(Minecraft.getMinecraft().getResourceManager().getResource(rl).getInputStream(), "UTF-8");
            try {
                return new JsonParser().parse(r).getAsJsonObject();
            } finally {
                r.close();
            }
        } catch (Exception e) {
            cpw.mods.fml.common.FMLLog.warning("[WoDBLBackport] JSON model %s: %s", name, e);
            return null;
        }
    }

    private static String strip(String n) {
        int i = n.indexOf(':');
        n = i >= 0 ? n.substring(i + 1) : n;
        return n.startsWith("block/") ? n.substring(6) : n;
    }

    /** Loads the model and registers its textures (call from Block.registerBlockIcons). */
    public static JsonBlockModel load(IIconRegister reg, String name) {
        JsonBlockModel m = new JsonBlockModel();
        Map<String, String> textures = new HashMap<String, String>();
        JsonArray elements = null;
        String cur = name;
        for (int depth = 0; cur != null && depth < 8; depth++) {
            JsonObject o = read(cur);
            if (o == null) break;
            if (o.has("textures")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("textures").entrySet()) {
                    if (!textures.containsKey(e.getKey())) textures.put(e.getKey(), e.getValue().getAsString());
                }
            }
            if (elements == null && o.has("elements")) elements = o.getAsJsonArray("elements");
            String par = o.has("parent") ? o.get("parent").getAsString() : null;
            cur = par != null && !par.startsWith("minecraft:") ? strip(par) : null; // vanilla parents carry no elements
        }
        if (elements == null) return m;
        for (JsonElement ee : elements) {
            JsonObject el = ee.getAsJsonObject();
            float[] from = vec(el.getAsJsonArray("from")), to = vec(el.getAsJsonArray("to"));
            boolean shade = !el.has("shade") || el.get("shade").getAsBoolean();
            JsonObject rot = el.has("rotation") ? el.getAsJsonObject("rotation") : null;
            for (Map.Entry<String, JsonElement> fe : el.getAsJsonObject("faces").entrySet()) {
                JsonObject f = fe.getValue().getAsJsonObject();
                Quad q = face(fe.getKey(), from, to, f);
                if (q == null) continue;
                q.shade = shade;
                q.tint = f.has("tintindex");
                String t = f.get("texture").getAsString();
                for (int i = 0; i < 6 && t.startsWith("#"); i++) t = textures.containsKey(t.substring(1)) ? textures.get(t.substring(1)) : t;
                q.tex = t;
                if (rot != null) rotate(q, rot);
                normal(q);
                m.quads.add(q);
                if (!m.icons.containsKey(t)) m.icons.put(t, reg.registerIcon(iconName(t)));
            }
        }
        return m;
    }

    static String iconName(String t) {
        String n = t.substring(t.indexOf(':') + 1);
        if (n.startsWith("blocks/")) n = n.substring(7);
        return WoDBetweenlandsBackport.MODID + ":mud_dungeon/" + n;
    }

    private static float[] vec(JsonArray a) {
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
    }

    private static Quad face(String dir, float[] a, float[] b, JsonObject f) {
        float x0 = a[0] / 16, y0 = a[1] / 16, z0 = a[2] / 16, x1 = b[0] / 16, y1 = b[1] / 16, z1 = b[2] / 16;
        float[][] v;
        float[] duv;
        switch (dir) {
            case "down": v = new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}}; duv = new float[]{a[0], 16 - b[2], b[0], 16 - a[2]}; break;
            case "up": v = new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}; duv = new float[]{a[0], a[2], b[0], b[2]}; break;
            case "north": v = new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}}; duv = new float[]{16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]}; break;
            case "south": v = new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}}; duv = new float[]{a[0], 16 - b[1], b[0], 16 - a[1]}; break;
            case "west": v = new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}}; duv = new float[]{a[2], 16 - b[1], b[2], 16 - a[1]}; break;
            case "east": v = new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}}; duv = new float[]{16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]}; break;
            default: return null;
        }
        float[] uv = duv;
        if (f.has("uv")) uv = vec4(f.getAsJsonArray("uv"));
        Quad q = new Quad();
        for (int i = 0; i < 4; i++) System.arraycopy(v[i], 0, q.p, i * 3, 3);
        float[][] c = {{uv[0], uv[1]}, {uv[0], uv[3]}, {uv[2], uv[3]}, {uv[2], uv[1]}};
        int r = f.has("rotation") ? (f.get("rotation").getAsInt() / 90) & 3 : 0;
        for (int i = 0; i < 4; i++) {
            float[] s = c[(i + r) & 3];
            q.uv[i * 2] = s[0];
            q.uv[i * 2 + 1] = s[1];
        }
        return q;
    }

    private static float[] vec4(JsonArray a) {
        return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()};
    }

    private static void rotate(Quad q, JsonObject rot) {
        float[] o = vec(rot.getAsJsonArray("origin"));
        double ang = Math.toRadians(rot.get("angle").getAsFloat());
        String axis = rot.get("axis").getAsString();
        float c = (float) Math.cos(ang), s = (float) Math.sin(ang);
        for (int i = 0; i < 4; i++) {
            float x = q.p[i * 3] - o[0] / 16, y = q.p[i * 3 + 1] - o[1] / 16, z = q.p[i * 3 + 2] - o[2] / 16;
            float nx = x, ny = y, nz = z;
            if (axis.equals("x")) { ny = y * c - z * s; nz = y * s + z * c; }
            else if (axis.equals("y")) { nx = x * c + z * s; nz = -x * s + z * c; }
            else { nx = x * c - y * s; ny = x * s + y * c; }
            q.p[i * 3] = nx + o[0] / 16;
            q.p[i * 3 + 1] = ny + o[1] / 16;
            q.p[i * 3 + 2] = nz + o[2] / 16;
        }
    }

    private static void normal(Quad q) {
        float ax = q.p[3] - q.p[0], ay = q.p[4] - q.p[1], az = q.p[5] - q.p[2];
        float bx = q.p[9] - q.p[0], by = q.p[10] - q.p[1], bz = q.p[11] - q.p[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-6) l = 1;
        q.nx = nx / l;
        q.ny = ny / l;
        q.nz = nz / l;
    }

    /**
     * Writes the model into the chunk being built. yawDeg: blockstate "y" (clockwise from above); tint: RGB for faces
     * with a tintindex.
     */
    public void render(Tessellator t, double x, double y, double z, float yawDeg, int brightness, int tint) {
        this.render(t, x, y, z, 0.0F, yawDeg, brightness, tint);
    }

    /**
     * As above with the blockstate "x" rotation applied first (1.12 ModelRotation: x 90 turns south to up, x 270 up to
     * south), then "y".
     */
    public void render(Tessellator t, double x, double y, double z, float xDeg, float yawDeg, int brightness, int tint) {
        double a = Math.toRadians(yawDeg), b = Math.toRadians(-xDeg);
        float cos = (float) Math.cos(a), sin = (float) Math.sin(a);
        float xc = (float) Math.cos(b), xs = (float) Math.sin(b);
        float tr = (tint >> 16 & 255) / 255F, tg = (tint >> 8 & 255) / 255F, tb = (tint & 255) / 255F;
        t.setBrightness(brightness);
        for (Quad q : this.quads) {
            IIcon icon = this.icons.get(q.tex);
            if (icon == null) continue;
            float ny0 = q.ny * xc - q.nz * xs, nz0 = q.ny * xs + q.nz * xc;
            float rnx = q.nx * cos - nz0 * sin, rnz = q.nx * sin + nz0 * cos;
            float shade = q.shade ? rnx * rnx * 0.6F + rnz * rnz * 0.8F + ny0 * ny0 * (ny0 > 0 ? 1.0F : 0.5F) : 1.0F;
            if (q.tint) t.setColorOpaque_F(tr * shade, tg * shade, tb * shade);
            else t.setColorOpaque_F(shade, shade, shade);
            for (int i = 0; i < 4; i++) {
                float px = q.p[i * 3] - 0.5F, py = q.p[i * 3 + 1] - 0.5F, pz = q.p[i * 3 + 2] - 0.5F;
                float py1 = py * xc - pz * xs, pz1 = py * xs + pz * xc;
                float rx = px * cos - pz1 * sin, rz = px * sin + pz1 * cos;
                t.addVertexWithUV(x + rx + 0.5, y + py1 + 0.5, z + rz + 0.5, icon.getInterpolatedU(q.uv[i * 2]), icon.getInterpolatedV(q.uv[i * 2 + 1]));
            }
        }
    }

    /** First icon of the model (particles, item). */
    public IIcon anyIcon() {
        return this.icons.isEmpty() ? null : this.icons.values().iterator().next();
    }
}
