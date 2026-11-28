package wod.blbackport.util;

/** Immutable double vector, the parts of the 1.12 Vec3d the climber code uses (1.7.10 Vec3 is pooled and mutable). */
public final class V3 {

    public static final V3 ZERO = new V3(0, 0, 0), UP = new V3(0, 1, 0);

    public final double x, y, z;

    public V3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public V3 add(V3 o) { return new V3(x + o.x, y + o.y, z + o.z); }

    public V3 add(double ax, double ay, double az) { return new V3(x + ax, y + ay, z + az); }

    public V3 sub(V3 o) { return new V3(x - o.x, y - o.y, z - o.z); }

    public V3 scale(double s) { return new V3(x * s, y * s, z * s); }

    public double dot(V3 o) { return x * o.x + y * o.y + z * o.z; }

    public V3 cross(V3 o) { return new V3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }

    public double length() { return Math.sqrt(x * x + y * y + z * z); }

    /** Like Vec3d.normalize: the zero vector for very short vectors. */
    public V3 normalize() {
        double l = length();
        return l < 1.0E-4D ? ZERO : new V3(x / l, y / l, z / l);
    }

    public double distanceTo(V3 o) { return sub(o).length(); }

    public net.minecraft.util.Vec3 toVec3() { return net.minecraft.util.Vec3.createVectorHelper(x, y, z); }

    public static V3 of(net.minecraft.util.Vec3 v) { return new V3(v.xCoord, v.yCoord, v.zCoord); }

    /** Entity.getLook(1) of 1.7.10/1.12 for living entities: from rotationYawHead and rotationPitch. */
    public static V3 look(net.minecraft.entity.EntityLivingBase e) {
        return of(e.getLook(1.0F));
    }

    /** getPositionEyes(1) on the server (posY is at the feet there). */
    public static V3 eyes(net.minecraft.entity.Entity e) {
        return new V3(e.posX, e.posY + e.getEyeHeight(), e.posZ);
    }

    public static V3 pos(net.minecraft.entity.Entity e) {
        return new V3(e.posX, e.posY, e.posZ);
    }
}
