package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderArrow;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;

/** Chiromaw barb: the vanilla arrow renderer with the 1.12 chiromaw_barb texture (same 32 x 32 layout as arrows.png). */
@SideOnly(Side.CLIENT)
public class RenderChiromawBarb extends RenderArrow {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/chiromaw_barb.png");

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
