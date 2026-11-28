package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelRockSnotGrabber;
import wod.blbackport.entity.EntityRockSnotTendril;

/** Port of RenderRockSnotTendril (1.12): the grabber head and a ring-quad rope back to the Rock Snot. */
@SideOnly(Side.CLIENT)
public class RenderRockSnotTendril extends Render {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/rock_snot_grabber.png");
    public static final ResourceLocation RING = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/decay_pit_vertical_ring.png");
    private final ModelRockSnotGrabber model = new ModelRockSnotGrabber();

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partialTicks) {
        EntityRockSnotTendril entity = (EntityRockSnotTendril) e;
        if (entity.getParentEntity() == null || entity.isHolding()) return;
        float sYaw = entity.prevRotationYaw + (entity.rotationYaw - entity.prevRotationYaw) * partialTicks;
        float sPitch = entity.prevRotationPitch + (entity.rotationPitch - entity.prevRotationPitch) * partialTicks;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y + 0.125F, (float) z);
        GL11.glRotatef(entity.getExtending() ? sYaw + 180.0F : sYaw, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(sPitch + 90.0F, 1.0F, 0.0F, 0.0F);
        this.bindTexture(TEXTURE);
        this.model.render(entity, 0.0F, 0.0F, entity.ticksExisted, 0.0F, 0.0F, 0.0625F);
        GL11.glPopMatrix();

        GL11.glPushMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        this.bindTexture(RING);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double px = x + entity.getParentEntity().posX - entity.posX;
        double py = y + entity.getParentEntity().posY - entity.posY;
        double pz = z + entity.getParentEntity().posZ - entity.posZ;
        for (int part = 0; part < 8; ++part) ringQuads(t, x, y, z, px, py, pz, 45.0D * part, 0.125D, 0.125D, 0.25D, 0.25D);
        t.draw();
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    private static void ringQuads(Tessellator t, double x, double y, double z, double xp, double yp, double zp, double angle,
                                  double oxIn, double ozIn, double oxInP, double ozInP) {
        double a1 = Math.toRadians(angle), a2 = Math.toRadians(angle + 45.0D);
        double a1p = Math.toRadians(angle + 180.0D), a2p = Math.toRadians(angle + 235.0D);
        double x1 = -Math.sin(a1) * oxIn, z1 = Math.cos(a1) * ozIn, x2 = -Math.sin(a2) * oxIn, z2 = Math.cos(a2) * ozIn;
        double x1p = -Math.sin(a1p) * oxInP, z1p = Math.cos(a1p) * ozInP, x2p = -Math.sin(a2p) * oxInP, z2p = Math.cos(a2p) * ozInP;
        t.addVertexWithUV(xp - x1p, yp + 0.0625D, zp + z1p, 1.0D, 1.0D);
        t.addVertexWithUV(x - x1, y + 0.125D, z + z1, 1.0D, 0.0D);
        t.addVertexWithUV(x - x2, y + 0.125D, z + z2, 0.0D, 0.0D);
        t.addVertexWithUV(xp - x2p, yp + 0.0625D, zp + z2p, 0.0D, 1.0D);
        t.addVertexWithUV(xp + x1p, yp + 0.0625D, zp + z1p, 1.0D, 1.0D);
        t.addVertexWithUV(x + x1, y + 0.125D, z + z1, 1.0D, 0.0D);
        t.addVertexWithUV(x + x2, y + 0.125D, z + z2, 0.0D, 0.0D);
        t.addVertexWithUV(xp + x2p, yp + 0.0625D, zp + z2p, 0.0D, 1.0D);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
