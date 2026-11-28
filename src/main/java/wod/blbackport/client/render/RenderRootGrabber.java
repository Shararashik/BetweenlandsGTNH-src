package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.SpikeRenderer;
import wod.blbackport.client.particle.RootSpikeFX;
import wod.blbackport.entity.spirit.EntityRootGrabber;

/**
 * 1.12 RenderRootGrabber: 2..3 rings of 5..9 root spikes (SpikeRenderer length 3) leaning inwards (30 degrees), rising
 * with the grabber's root offset and swaying; block-breaking cracks by its damage.
 */
@SideOnly(Side.CLIENT)
public class RenderRootGrabber extends Render {

    private static final ResourceLocation[] DESTROY = new ResourceLocation[10];
    static {
        for (int i = 0; i < 10; i++) DESTROY[i] = new ResourceLocation("textures/blocks/destroy_stage_" + i + ".png");
    }

    private static final class Part {
        float x, y, z, yaw, pitch;
        SpikeRenderer spike;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityRootGrabber g = (EntityRootGrabber) e;
        IIcon icon = RootSpikeFX.sprite();
        if (icon == null) return;
        if (g.modelParts == null) {
            List<Part> parts = new ArrayList<Part>();
            Random rand = new Random(g.getEntityId());
            int rings = 2 + rand.nextInt(2);
            for (int j = 0; j < rings; j++) {
                float radius = (g.width - 0.5F) / rings * j;
                int roots = 5 + rand.nextInt(5);
                for (int i = 0; i < roots; i++) {
                    float scale = 0.6F + rand.nextFloat() * 0.2F;
                    double angle = i * Math.PI * 2 / roots;
                    Part p = new Part();
                    p.spike = new SpikeRenderer(3, scale * 0.5F, scale, 1, rand.nextLong(), -scale * 0.5F * 1.5F, 0, -scale * 0.5F * 1.5F).build(icon, icon);
                    p.x = (float) (Math.cos(angle) * radius);
                    p.z = (float) (Math.sin(angle) * radius);
                    p.yaw = -(float) Math.toDegrees(angle);
                    p.pitch = 30.0F;
                    parts.add(p);
                }
            }
            g.modelParts = parts;
        }
        Tessellator t = Tessellator.instance;
        int damage = MathHelper.ceiling_float_int(g.getDamage() * 10.0F);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glTranslated(x, y + 1, z);
        float anim = g.ticksExisted + pt;
        for (Part p : (List<Part>) g.modelParts) {
            GL11.glPushMatrix();
            GL11.glTranslatef(p.x, p.y, p.z);
            GL11.glRotatef(p.yaw - 90, 0, 1, 0);
            GL11.glRotatef(p.pitch, 1, 0, 0);
            GL11.glTranslatef(0, g.getRenderYOffset(pt), 0);
            GL11.glRotatef((float) Math.cos(anim / 4) * 0.5F, 0, 0, 1);
            GL11.glRotatef((float) Math.sin(anim / 5) * 0.8F, 1, 0, 0);
            this.bindTexture(TextureMap.locationBlocksTexture);
            t.startDrawingQuads();
            t.setBrightness(g.getBrightnessForRender(pt));
            t.setColorOpaque_F(1, 1, 1);
            p.spike.upload(t);
            t.draw();
            if (damage > 0 && damage <= 10) {
                this.bindTexture(DESTROY[damage - 1]);
                GL11.glBlendFunc(GL11.GL_DST_COLOR, GL11.GL_SRC_COLOR);
                GL11.glColor4f(1, 1, 1, 0.5F);
                GL11.glPolygonOffset(-3.0F, -3.0F);
                GL11.glEnable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GL11.glPushMatrix();
                GL11.glLoadIdentity();
                GL11.glScalef(1.0F / (icon.getMaxU() - icon.getMinU()), 1.0F / (icon.getMaxV() - icon.getMinV()), 0);
                GL11.glTranslatef(-icon.getMinU(), -icon.getMinV(), 0);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                t.startDrawingQuads();
                t.setBrightness(g.getBrightnessForRender(pt));
                p.spike.upload(t);
                t.draw();
                GL11.glMatrixMode(GL11.GL_TEXTURE);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glPolygonOffset(0, 0);
                GL11.glDisable(GL11.GL_POLYGON_OFFSET_FILL);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(1, 1, 1, 1);
            }
            GL11.glPopMatrix();
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TextureMap.locationBlocksTexture;
    }
}
