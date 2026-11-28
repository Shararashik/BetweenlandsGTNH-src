package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;

/** Thrown Glowing Goop: a camera-facing quad with the goop block icon (block atlas), like RenderSnowball. */
@SideOnly(Side.CLIENT)
public class RenderGlowingGoop extends Render {

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partialTicks) {
        IIcon icon = WoDBetweenlandsBackport.glowingGoopBlock.getIcon(1, 0);
        if (icon == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef((float) x, (float) y, (float) z);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(0.5F, 0.5F, 0.5F);
        this.bindEntityTexture(e);
        GL11.glRotatef(180.0F - this.renderManager.playerViewY, 0.0F, 1.0F, 0.0F);
        GL11.glRotatef(-this.renderManager.playerViewX, 1.0F, 0.0F, 0.0F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0.0F, 1.0F, 0.0F);
        t.addVertexWithUV(-0.5D, -0.25D, 0.0D, icon.getMinU(), icon.getMaxV()); // getMinU, getMaxV
        t.addVertexWithUV(0.5D, -0.25D, 0.0D, icon.getMaxU(), icon.getMaxV());
        t.addVertexWithUV(0.5D, 0.75D, 0.0D, icon.getMaxU(), icon.getMinV());
        t.addVertexWithUV(-0.5D, 0.75D, 0.0D, icon.getMinU(), icon.getMinV());
        t.draw();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TextureMap.locationBlocksTexture; // blocks atlas
    }
}
