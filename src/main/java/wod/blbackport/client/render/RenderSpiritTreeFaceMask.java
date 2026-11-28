package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelSpiritTreeFaceMaskLarge;
import wod.blbackport.client.model.ModelSpiritTreeFaceMaskSmall;
import wod.blbackport.entity.spirit.EntitySpiritTreeFaceMask;

/** Port of the 1.12 RenderSpiritTreeFaceMask: the mask model alone, turned to the wall direction. */
@SideOnly(Side.CLIENT)
public class RenderSpiritTreeFaceMask extends Render {

    private static final ResourceLocation TEXTURE_LARGE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/spirit_tree_face_large.png");
    private static final ResourceLocation TEXTURE_SMALL = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/spirit_tree_face_small.png");
    private final ModelBase large = new ModelSpiritTreeFaceMaskLarge(false), small = new ModelSpiritTreeFaceMaskSmall(false);

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { // doRender
        EntitySpiritTreeFaceMask mask = (EntitySpiritTreeFaceMask) e;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(180.0F - yaw, 0.0F, 1.0F, 0.0F);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glScalef(-1, -1, 1);
        this.bindEntityTexture(e); // bindEntityTexture
        if (mask.isLarge()) {
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F); // in game it faced the wall
            GL11.glTranslated(0, -0.4D, 0);
        } else {
            GL11.glRotatef(180.0F, 0.0F, 1.0F, 0.0F); // 0.54: in game it faced the wall too
            GL11.glTranslated(0, -1.1D, 0.5D);
        }
        (mask.isLarge() ? this.large : this.small).render(e, 0, 0, 0, 0, 0, 0.0625F);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return ((EntitySpiritTreeFaceMask) e).isLarge() ? TEXTURE_LARGE : TEXTURE_SMALL;
    }
}
