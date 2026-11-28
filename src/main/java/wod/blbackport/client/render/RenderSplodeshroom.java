package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.client.model.dungeon.ModelSplodeshroom;

/** 1.12 RenderSplodeshroom. */
@SideOnly(Side.CLIENT)
public class RenderSplodeshroom extends RenderLiving {
    public static final ResourceLocation TEXTURE = new ResourceLocation("wodblbackport", "textures/entity/splodeshroom.png");

    public RenderSplodeshroom() {
        super(new ModelSplodeshroom(), 0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) { return TEXTURE; }
}
