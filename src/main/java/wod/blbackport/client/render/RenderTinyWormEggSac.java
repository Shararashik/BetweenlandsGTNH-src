package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelTinyWormEggSac;

/** 1.12 RenderTinyWormEggSac. */
@SideOnly(Side.CLIENT)
public class RenderTinyWormEggSac extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/worm_egg_sac.png");

    public RenderTinyWormEggSac() {
        super(new ModelTinyWormEggSac(), 0.5F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE;
    }
}
