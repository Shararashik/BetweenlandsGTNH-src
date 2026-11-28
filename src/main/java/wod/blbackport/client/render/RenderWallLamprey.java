package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelWallLamprey;
import wod.blbackport.entity.dungeon.EntityWallLamprey;

/**
 * 1.12 RenderWallLamprey: the lamprey (ModelWallLamprey, it bends back into the wall while hidden) over the hole painted on
 * the wall (RenderWallHole.drawHole). Transform as 1.12 RenderWallFace + RenderWallHole: yaw, pitch around the middle,
 * then 0.55 up and 0.3 out.
 */
@SideOnly(Side.CLIENT)
public class RenderWallLamprey extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/wall_lamprey.png");

    /** How far the fully shown lamprey is moved out of the wall (blocks). */
    public static final double OUT = 0.4D, UP = 0.5D;
    private static final int[][] DIR = wod.blbackport.entity.spirit.EntityWallFace.DIR;

    public RenderWallLamprey() {
        super(new ModelWallLamprey(), 0.0F);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float pt) {
        EntityWallLamprey l = (EntityWallLamprey) e;
        RenderWallHole.drawHole(l, x, y, z, pt, l.getHoleDepthPercent(pt));
        float shown = 1.0F - l.getLampreyHiddenPercent(pt);
        if (shown <= 0.001F) return;
        // 1.12 cuts a tunnel into the wall with the stencil buffer and part of the body is seen inside it; here the wall is
        // solid, so the lamprey is moved out of the face by up to OUT blocks while it is out of hiding
        // and the model, made for the 1.12 two-block hole (its own block and the one below, relative to its up), sits half a
        // block low: it is moved UP blocks along its up so it comes out of the middle of the painted hole
        int f = l.getFacing(), u = l.getFacingUp();
        double out = OUT * shown;
        super.doRender(e, x + DIR[f][0] * out + DIR[u][0] * UP, y + DIR[f][1] * out + DIR[u][1] * UP, z + DIR[f][2] * out + DIR[u][2] * UP, yaw, pt);
    }

    @Override
    protected void rotateCorpse(EntityLivingBase e, float age, float yaw, float pt) { // rotateCorpse
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) { // preRenderCallback
        GL11.glTranslatef(0, -e.width / 2, 0);
        GL11.glRotatef(e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * pt, 1, 0, 0);
        GL11.glTranslatef(0, e.width / 2, 0);
        GL11.glTranslated(0, 0.55D, 0.3D);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
