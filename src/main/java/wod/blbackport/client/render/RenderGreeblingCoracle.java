package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelGreeblingCoracle;

/** 1.12 RenderGreeblingCoracle, shadow 0.2. */
@SideOnly(Side.CLIENT)
public class RenderGreeblingCoracle extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/greebling_coracle.png");

    public RenderGreeblingCoracle() {
        super(new ModelGreeblingCoracle(), 0.2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
