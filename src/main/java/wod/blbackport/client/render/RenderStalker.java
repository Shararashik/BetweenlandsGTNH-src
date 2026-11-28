package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.ModelStalker;

/** Port of RenderStalker (1.12): RenderClimberBase with ModelStalker, shadow 0.5. */
@SideOnly(Side.CLIENT)
public class RenderStalker extends RenderClimberBase {

    public static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/stalker.png");

    public RenderStalker() {
        super(new ModelStalker(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
