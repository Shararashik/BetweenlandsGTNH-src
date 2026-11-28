package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelAshSprite;

/** 1.12 RenderAshSprite (shadow 0.2, the model 0.85 down). */
@SideOnly(Side.CLIENT)
public class RenderAshSprite extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/ash_sprite.png");

    public RenderAshSprite() {
        super(new ModelAshSprite(), 0.2F);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float pt) {
        GL11.glTranslatef(0F, 0.85F, 0F);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEXTURE; }
}
