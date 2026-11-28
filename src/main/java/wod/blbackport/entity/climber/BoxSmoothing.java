package wod.blbackport.entity.climber;

import java.util.List;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import wod.blbackport.util.V3;

/** Port of thebetweenlands.util.BoxSmoothingUtil (1.12): closest point on a smooth union of the collision boxes (as ellipsoids). */
public final class BoxSmoothing {

    private BoxSmoothing() {
    }

    private static float invSqrt(float x) {
        float xhalf = 0.5f * x;
        int i = Float.floatToIntBits(x);
        i = 0x5f3759df - (i >> 1);
        x = Float.intBitsToFloat(i);
        x *= (1.5f - xhalf * x * x);
        return x;
    }

    private static float sampleSdf(float[] erx, float[] ery, float[] erz, float[] ecx, float[] ecy, float[] ecz, float x, float y, float z, float smoothingRange, float invSmoothingRange) {
        float sdfDst = 0.0f;
        boolean first = true;
        for (int i = 0; i < erx.length; i++) {
            float rsx = x - ecx[i], rsy = y - ecy[i], rsz = z - ecz[i];
            float prx = rsx * erx[i], pry = rsy * ery[i], prz = rsz * erz[i];
            float k1 = invSqrt(prx * prx + pry * pry + prz * prz);
            float ellipsoidDst = MathHelper.sqrt_float(rsx * rsx + rsy * rsy + rsz * rsz) * (1.0f - 1.0f * k1);
            if (!first) {
                float h = MathHelper.clamp_float(0.5f + 0.5f * (ellipsoidDst - sdfDst) * invSmoothingRange, 0.0f, 1.0f);
                sdfDst = ellipsoidDst + (sdfDst - ellipsoidDst) * h - smoothingRange * h * (1.0f - h);
            } else {
                sdfDst = ellipsoidDst;
                first = false;
            }
        }
        return sdfDst;
    }

    /** @return {point, normal} or null. */
    public static V3[] findClosestSmoothPoint(List<AxisAlignedBB> boxes, float smoothingRange, float boxScale, float dx, int iters, float threshold, V3 p) {
        float px = 0, py = 0, pz = 0;
        float invSmoothingRange = 1.0f / smoothingRange;
        int n = boxes.size();
        float[] erx = new float[n], ery = new float[n], erz = new float[n], ecx = new float[n], ecy = new float[n], ecz = new float[n];
        int i = 0;
        for (AxisAlignedBB box : boxes) {
            erx[i] = 1.0f / ((float) (box.maxX - box.minX) / 2 * boxScale);
            ery[i] = 1.0f / ((float) (box.maxY - box.minY) / 2 * boxScale);
            erz[i] = 1.0f / ((float) (box.maxZ - box.minZ) / 2 * boxScale);
            ecx[i] = (float) ((box.minX + box.maxX) / 2 - p.x);
            ecy[i] = (float) ((box.minY + box.maxY) / 2 - p.y);
            ecz[i] = (float) ((box.minZ + box.maxZ) / 2 - p.z);
            i++;
        }
        for (int j = 0; j < iters; j++) {
            float dst = sampleSdf(erx, ery, erz, ecx, ecy, ecz, px, py, pz, smoothingRange, invSmoothingRange);
            float fx1 = sampleSdf(erx, ery, erz, ecx, ecy, ecz, px + dx, py, pz, smoothingRange, invSmoothingRange);
            float fy1 = sampleSdf(erx, ery, erz, ecx, ecy, ecz, px, py + dx, pz, smoothingRange, invSmoothingRange);
            float fz1 = sampleSdf(erx, ery, erz, ecx, ecy, ecz, px, py, pz + dx, smoothingRange, invSmoothingRange);
            float gx = dst - fx1, gy = dst - fy1, gz = dst - fz1;
            float m = invSqrt(gx * gx + gy * gy + gz * gz);
            gx *= m;
            gy *= m;
            gz *= m;
            if (Float.isNaN(gx) || Float.isNaN(gy) || Float.isNaN(gz) || Float.isNaN(px) || Float.isNaN(py) || Float.isNaN(pz)) return null;
            float step = Math.max(dst, threshold / 2.0f);
            px += gx * step;
            py += gy * step;
            pz += gz * step;
            if (dst < threshold) {
                return new V3[]{new V3(p.x + px, p.y + py, p.z + pz), new V3(-gx, -gy, -gz).normalize()};
            }
        }
        return null;
    }
}
