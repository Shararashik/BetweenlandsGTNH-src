package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** Draws nothing (1.12 RenderFlameJet). */
@SideOnly(Side.CLIENT)
public class RenderNothing extends Render {

    public RenderNothing() {
        this.shadowSize = 0.0F; // shadowSize
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float partialTicks) { // doRender
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return null;
    }
}
