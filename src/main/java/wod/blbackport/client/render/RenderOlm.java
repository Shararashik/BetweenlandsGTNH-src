package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelOlm;

/** Port of RenderOlm (1.12): scale 0.75, shadow 0.2. */
@SideOnly(Side.CLIENT)
public class RenderOlm extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/olm.png");

    public RenderOlm() {
        super(new ModelOlm(), 0.2F);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float partialTicks) { // preRenderCallback
        GL11.glScalef(0.75F, 0.75F, 0.75F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
