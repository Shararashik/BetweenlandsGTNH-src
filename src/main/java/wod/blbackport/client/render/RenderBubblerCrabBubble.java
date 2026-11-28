package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityBubblerCrabBubble;

/** Port of RenderBubblerCrabBubble (1.12): camera-facing quad, grows with the swell after the bubble lands. */
@SideOnly(Side.CLIENT)
public class RenderBubblerCrabBubble extends Render {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/bubbler_crab_bubble.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partialTicks) { // doRender
        EntityBubblerCrabBubble entity = (EntityBubblerCrabBubble) e;
        GL11.glPushMatrix();
        float radius = Math.min(entity.swell, 120) * 0.0065F;
        this.bindEntityTexture(entity); // bindEntityTexture
        GL11.glTranslatef((float) x, (float) y + (1.0F + radius) * 0.25F - 0.05F, (float) z);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(1.0F + radius, 1.0F + radius, 1.0F + radius);
        GL11.glRotatef(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F); // renderManager.playerViewY
        GL11.glRotatef(-this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F); // playerViewX
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads(); // startDrawingQuads
        t.setNormal(0.0F, 1.0F, 0.0F); // setNormal
        t.addVertexWithUV(-0.25D, -0.25D, 0.0D, 0.0D, 1.0D); // addVertexWithUV
        t.addVertexWithUV(0.25D, -0.25D, 0.0D, 1.0D, 1.0D);
        t.addVertexWithUV(0.25D, 0.25D, 0.0D, 1.0D, 0.0D);
        t.addVertexWithUV(-0.25D, 0.25D, 0.0D, 0.0D, 0.0D);
        t.draw(); // draw
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
