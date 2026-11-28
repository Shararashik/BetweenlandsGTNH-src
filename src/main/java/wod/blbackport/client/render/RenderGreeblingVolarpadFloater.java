package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelGreeblingVolarpadFloater;
import wod.blbackport.entity.EntityGreeblingVolarpadFloater;

/** Port of RenderGreeblingVolarpadFloater (1.12): the greebling (chiromaw.png) under a half-size volarpad block (BL 1.7.10). */
@SideOnly(Side.CLIENT)
public class RenderGreeblingVolarpadFloater extends Render {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw.png");
    private final ModelGreeblingVolarpadFloater model = new ModelGreeblingVolarpadFloater();
    private final thebetweenlands.client.model.block.ModelVolarpad volarpad = new thebetweenlands.client.model.block.ModelVolarpad();
    private static final ResourceLocation VOLARPAD = new ResourceLocation("thebetweenlands", "textures/blocks/volarpad1.png");

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityGreeblingVolarpadFloater f = (EntityGreeblingVolarpadFloater) e;
        this.bindTexture(TEXTURE);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(f.smoothedAngle(pt), 0, 1, 0);
        GL11.glPushMatrix();
        GL11.glTranslated(0.0625D, 1.5D, -0.125D);
        GL11.glScaled(-1D, -1D, 1D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        this.model.render();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        GL11.glTranslated(0.125D, 1.125D, -0.35D);
        GL11.glScaled(0.5D, 0.5D, 0.5D);
        GL11.glRotatef(180F, 0F, 1F, 0F);
        // 1.12 draws the volarpad block model from the block corner; here the 1.7.10 ModelVolarpad (stalks and pad, no roots
        // or moss: renderKite) in block space as a block model is placed (y 24 px = ground, x/z centred). 0.39 used
        // renderBlockAsItem, whose inventory model is a third of the size and shifted down: the pad was not in the hands.
        this.bindTexture(VOLARPAD);
        GL11.glTranslated(0.5D, 1.5D, 0.5D);
        GL11.glScaled(1.0D, -1.0D, -1.0D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        this.volarpad.renderKite();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
