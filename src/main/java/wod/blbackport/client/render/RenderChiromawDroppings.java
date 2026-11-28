package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelChiromawDroppings;
import wod.blbackport.entity.EntityChiromawDroppings;

/** 1.12 RenderChiromawDroppings: the spinning cube until it splats (the cloud is particles). */
@SideOnly(Side.CLIENT)
public class RenderChiromawDroppings extends Render {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_droppings.png");
    private final ModelChiromawDroppings model = new ModelChiromawDroppings();

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityChiromawDroppings d = (EntityChiromawDroppings) e;
        if (d.getHasExploded()) return;
        this.bindEntityTexture(e); // bindEntityTexture
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.25D, z);
        GL11.glScalef(1.0F, -1.0F, -1.0F);
        this.model.render(d, pt);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
