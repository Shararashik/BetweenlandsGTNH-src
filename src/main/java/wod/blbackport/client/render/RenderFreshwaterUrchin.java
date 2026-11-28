package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelFreshwaterUrchin;

/** Port of RenderFreshwaterUrchin (1.12): plain RenderLiving, shadow 0.2F. */
@SideOnly(Side.CLIENT)
public class RenderFreshwaterUrchin extends RenderLiving {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/freshwater_urchin.png");

    public RenderFreshwaterUrchin() {
        super(new ModelFreshwaterUrchin(), 0.2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
