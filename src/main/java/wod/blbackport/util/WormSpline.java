package wod.blbackport.util;

/**
 * Catmull-Rom spline through points (x, y, z), sampled by arc length (stand-in for the 1.12 CatmullRomSpline +
 * ReparameterizedSpline: instead of Newton steps it samples the curve densely and inverts the cumulative length table).
 * Points 0 and n-1 are the outer control points; the curve runs from point 1 to point n-2.
 */
public final class WormSpline {

    private final double[][] pts;
    private final int segments;
    private final double[] table; // parameter t at equal arc length steps
    private final double length;

    public WormSpline(double[][] pts, int samples) {
        this.pts = pts;
        this.segments = pts.length - 3;
        int n = Math.max(8, samples);
        double[] cum = new double[n + 1];
        double[] prev = this.raw(0);
        for (int i = 1; i <= n; i++) {
            double[] p = this.raw((double) i / n);
            double dx = p[0] - prev[0], dy = p[1] - prev[1], dz = p[2] - prev[2];
            cum[i] = cum[i - 1] + Math.sqrt(dx * dx + dy * dy + dz * dz);
            prev = p;
        }
        this.length = cum[n];
        this.table = new double[n + 1];
        int j = 0;
        for (int i = 0; i <= n; i++) {
            double s = this.length * i / n;
            while (j < n - 1 && cum[j + 1] < s) j++;
            double span = cum[j + 1] - cum[j];
            double f = span > 1.0E-9 ? (s - cum[j]) / span : 0;
            this.table[i] = (j + Math.max(0, Math.min(1, f))) / n;
        }
    }

    public double getArcLength() { return this.length; }

    private double param(double u) {
        u = Math.max(0, Math.min(1, u));
        double f = u * (this.table.length - 1);
        int i = Math.min(this.table.length - 2, (int) f);
        double r = f - i;
        return this.table[i] + (this.table[i + 1] - this.table[i]) * r;
    }

    /** Point at the arc length fraction u (0..1). */
    public double[] interpolate(double u) { return this.raw(this.param(u)); }

    /** Derivative (direction) at the arc length fraction u. */
    public double[] derivative(double u) {
        double t = this.param(u);
        int seg = Math.min(this.segments - 1, (int) (t * this.segments));
        double lt = t * this.segments - seg;
        double[] p0 = this.pts[seg], p1 = this.pts[seg + 1], p2 = this.pts[seg + 2], p3 = this.pts[seg + 3];
        double[] d = new double[3];
        for (int k = 0; k < 3; k++) {
            d[k] = 0.5D * ((-p0[k] + p2[k]) + 2 * (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * lt + 3 * (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * lt * lt);
        }
        return d;
    }

    private double[] raw(double t) {
        t = Math.max(0, Math.min(1, t));
        int seg = Math.min(this.segments - 1, (int) (t * this.segments));
        double lt = t * this.segments - seg;
        double[] p0 = this.pts[seg], p1 = this.pts[seg + 1], p2 = this.pts[seg + 2], p3 = this.pts[seg + 3];
        double t2 = lt * lt, t3 = t2 * lt;
        double[] r = new double[3];
        for (int k = 0; k < 3; k++) {
            r[k] = 0.5D * ((2 * p1[k]) + (-p0[k] + p2[k]) * lt + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t2 + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * t3);
        }
        return r;
    }
}
