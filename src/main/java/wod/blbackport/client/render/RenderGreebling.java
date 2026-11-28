package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelGreebling;
import wod.blbackport.entity.EntityGreebling;

/** 1.12 RenderGreebling: texture by type (0 lute, 1 cup), shadow 0.2. */
@SideOnly(Side.CLIENT)
public class RenderGreebling extends RenderLiving {

    private static final ResourceLocation TEXTURE_0 = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/greebling_0.png");
    private static final ResourceLocation TEXTURE_1 = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/greebling_1.png");

    public RenderGreebling() {
        super(new ModelGreebling(), 0.2F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return ((EntityGreebling) entity).getType() == 0 ? TEXTURE_0 : TEXTURE_1;
    }
}
