package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelShambler;
import wod.blbackport.entity.EntityShambler;

/** Port of RenderShambler (1.12): the body, then the 16 tongue parts (the last one is the tip with teeth). */
@SideOnly(Side.CLIENT)
public class RenderShambler extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/shambler.png");
    private final ModelShambler tongueModel = new ModelShambler();

    public RenderShambler() {
        super(new ModelShambler(), 0.5F);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { // doRender
        super.doRender(e, x, y, z, yaw, pt);
        EntityShambler s = (EntityShambler) e;
        if (s.getTongueLength() <= 0 && s.getTongueLengthPrev() <= 0) return;
        double ex = s.lastTickPosX + (s.posX - s.lastTickPosX) * pt;
        double ey = s.lastTickPosY + (s.posY - s.lastTickPosY) * pt;
        double ez = s.lastTickPosZ + (s.posZ - s.lastTickPosZ) * pt;
        float ryaw = s.prevRotationYaw + (s.rotationYaw - s.prevRotationYaw) * pt;
        float pitch = s.prevRotationPitch + (s.rotationPitch - s.prevRotationPitch) * pt;
        this.bindTexture(TEXTURE); // bindTexture
        for (int i = 1; i <= 16; i++) {
            double[] p = s.tonguePoint(pt, i);
            GL11.glPushMatrix();
            GL11.glTranslated(p[0] - ex + x, p[1] - ey + y - 0.85D, p[2] - ez + z);
            GL11.glScalef(-1.0F, -1.0F, 1.0F);
            GL11.glRotatef(180.0F + ryaw, 0.0F, 1.0F, 0.0F);
            GL11.glRotatef(180.0F + pitch, 1.0F, 0.0F, 0.0F);
            if (i == 16) this.tongueModel.renderTongueEnd(0.0625F);
            else this.tongueModel.renderTonguePart(0.0625F);
            GL11.glPopMatrix();
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
