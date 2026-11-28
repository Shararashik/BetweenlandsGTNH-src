package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelBubblerCrab;

/** Port of RenderBubblerCrab (1.12): plain RenderLiving, shadow 0.5F. */
@SideOnly(Side.CLIENT)
public class RenderBubblerCrab extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/bubbler_crab.png");

    public RenderBubblerCrab() {
        super(new ModelBubblerCrab(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
