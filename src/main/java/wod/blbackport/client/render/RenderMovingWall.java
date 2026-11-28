package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.dungeon.EntityMovingWall;

/** 1.12 RenderMovingWall + ModelMovingWall (one 48 x 48 x 16 px box, texture moving_wall 128 x 64) and the slide sound. */
@SideOnly(Side.CLIENT)
public class RenderMovingWall extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/moving_wall.png");

    private static final class Model extends ModelBase {
        final ModelRenderer wall;

        Model() {
            this.textureWidth = 128;
            this.textureHeight = 64;
            this.wall = new ModelRenderer(this, 0, 0);
            this.wall.addBox(-24, -24, -8, 48, 48, 16, 0.0F);
        }
    }

    private static final Model MODEL = new Model();

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        this.bindEntityTexture(e);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(e.rotationYaw, 0F, 1F, 0F);
        GL11.glScalef(-1.0F, -1.0F, 1.0F);
        GL11.glTranslatef(0.0F, -0.501F, 0.0F);
        MODEL.wall.render(0.0625F);
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEXTURE; }

    /** 1.12 MovingWallSound: wall.slide loops at the wall while it moves (volume 0.5). */
    public static void tickSound(EntityMovingWall wall) {
        Object s = wall.getSlideSound();
        if (wall.isMoving() && (s == null || ((Slide) s).isDonePlaying())) { // isDonePlaying
            Slide slide = new Slide(wall);
            wall.setSlideSound(slide);
            Minecraft.getMinecraft().getSoundHandler().playSound(slide); // getSoundHandler().playSound
        }
    }

    static final class Slide extends MovingSound {
        private final EntityMovingWall wall;

        Slide(EntityMovingWall wall) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "wall.slide"));
            this.wall = wall;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.volume = 0.5F;
            this.update();
        }

        @Override
        public void update() {
            if (!this.wall.isEntityAlive() || !this.wall.isMoving()) {
                this.donePlaying = true;
                return;
            }
            this.xPosF = (float) this.wall.posX;
            this.yPosF = (float) this.wall.posY;
            this.zPosF = (float) this.wall.posZ;
        }
    }
}
