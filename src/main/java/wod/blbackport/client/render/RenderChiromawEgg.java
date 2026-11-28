package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelChiromawEgg;

/** The 1.12 chiromaw egg (ModelChiromawEgg, chiromaw_egg.png), placed the way a living model is (flipped, 1.5 down). */
@SideOnly(Side.CLIENT)
public class RenderChiromawEgg extends Render {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_egg.png");
    private final ModelChiromawEgg model = new ModelChiromawEgg();

    public RenderChiromawEgg() {
        this.shadowSize = 0.3F; // shadowSize
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        this.bindEntityTexture(e);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(180.0F - e.rotationYaw, 0.0F, 1.0F, 0.0F);
        GL11.glScalef(-1.0F, -1.0F, 1.0F);
        GL11.glTranslatef(0.0F, -1.501F, 0.0F);
        this.model.render(e, 0, 0, 0, 0, 0, 0.0625F);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
