package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import org.lwjgl.opengl.GL11;
import wod.blbackport.entity.climber.EntityClimberBase;

/** Port of the 1.12 RenderClimberBase: model moved onto the surface point and turned to the surface normal. */
@SideOnly(Side.CLIENT)
public abstract class RenderClimberBase extends RenderLiving {

    public RenderClimberBase(ModelBase model, float shadow) {
        super(model, shadow);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { // doRender
        EntityClimberBase c = (EntityClimberBase) e;
        EntityClimberBase.Orientation o = c.getOrientation(pt);
        double rox = c.prevStickingOffsetX + (c.stickingOffsetX - c.prevStickingOffsetX) * pt - o.normal.x * 0.55f;
        double roy = c.prevStickingOffsetY + (c.stickingOffsetY - c.prevStickingOffsetY) * pt - o.normal.y * 0.55f;
        double roz = c.prevStickingOffsetZ + (c.stickingOffsetZ - c.prevStickingOffsetZ) * pt - o.normal.z * 0.55f;
        super.doRender(e, x + rox, y + roy, z + roz, yaw, pt);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float ageInTicks, float rotationYaw, float pt) { // rotateCorpse (1.12 applyRotations)
        EntityClimberBase.Orientation o = ((EntityClimberBase) e).getOrientation(pt);
        GL11.glRotatef(o.yaw, 0, 1, 0);
        GL11.glRotatef(o.pitch, 1, 0, 0);
        GL11.glRotatef(Math.signum(0.1f - o.upComponent) * o.yaw, 0, 1, 0);
        super.rotateCorpse(e, ageInTicks, rotationYaw, pt);
    }
}
