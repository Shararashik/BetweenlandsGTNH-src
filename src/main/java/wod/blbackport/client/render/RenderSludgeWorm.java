package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelSmolSludgeWorm;
import wod.blbackport.entity.dungeon.EntitySludgeWorm;

/**
 * 1.12 RenderSludgeWorm: head at the entity, a body model at every middle part, the tail at the last part; each part
 * turned by its own yaw and wobbling less on tight bends. Red tint while hurt.
 */
@SideOnly(Side.CLIENT)
public class RenderSludgeWorm extends Render {

    public static final ResourceLocation TEXTURE_HEAD = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/smol_sludge_worm_head.png");
    public static final ResourceLocation TEXTURE_BODY = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/smol_sludge_worm_body.png");

    private final ModelSmolSludgeWorm model = new ModelSmolSludgeWorm();

    public RenderSludgeWorm() {
        this.shadowSize = 0.0F; // shadowSize
    }

    private static float wrapDiff(float a, float b) {
        double d = (a - b) % 360.0F;
        return (float) (2 * d % 360.0F - d);
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) { // doRender
        EntitySludgeWorm worm = (EntitySludgeWorm) e;
        EntityDragonPart[] parts = worm.parts;
        float total = 0;
        for (int i = 1; i < parts.length; i++) total += Math.abs(wrapDiff(parts[i - 1].rotationYaw, parts[i].rotationYaw));
        float avgWibble = MathHelper.clamp_float(1.0F - total / (parts.length - 1) / 60.0F, 0, 1);
        boolean hurt = worm.hurtTime > 0 || worm.deathTime > 0; // hurtTime, deathTime
        if (hurt) GL11.glColor4f(1.0F, 0.6F, 0.6F, 1.0F);

        // head
        float w = Math.min(avgWibble, MathHelper.clamp_float(1.0F - Math.abs(wrapDiff(parts[0].rotationYaw, parts[1].rotationYaw)) / 60.0F, 0, 1));
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 1.5F, z);
        GL11.glScalef(-1F, -1F, 1F);
        GL11.glRotatef(180F + parts[0].rotationYaw, 0, 1F, 0);
        this.renderHeadModel(worm, 1, w, pt);
        GL11.glPopMatrix();

        double ex = worm.lastTickPosX + (worm.posX - worm.lastTickPosX) * pt;
        double ey = worm.lastTickPosY + (worm.posY - worm.lastTickPosY) * pt;
        double ez = worm.lastTickPosZ + (worm.posZ - worm.lastTickPosZ) * pt;
        double rx = ex - x, ry = ey - y, rz = ez - z;
        float zOffset = 0;
        for (int i = 1; i < parts.length; i++) {
            EntityDragonPart part = parts[i], prev = parts[i - 1];
            double px = part.lastTickPosX + (part.posX - part.lastTickPosX) * pt - rx;
            double py = part.lastTickPosY + (part.posY - part.lastTickPosY) * pt - ry;
            double pz = part.lastTickPosZ + (part.posZ - part.lastTickPosZ) * pt - rz;
            float py2 = part.prevRotationYaw + (part.rotationYaw - part.prevRotationYaw) * pt;
            float pw = Math.min(avgWibble, MathHelper.clamp_float(1.0F - Math.abs(wrapDiff(prev.rotationYaw, part.rotationYaw)) / 60.0F, 0, 1));
            GL11.glPushMatrix();
            if (i < parts.length - 1) {
                GL11.glTranslated(px, py - 1.125F + (zOffset -= 0.001F), pz);
                GL11.glRotatef(-py2, 0, 1F, 0);
                this.renderBodyModel(worm, i, pw, pt);
            } else {
                GL11.glTranslated(px, py + 1.525F, pz);
                GL11.glScalef(-1F, -1F, 1F);
                GL11.glRotatef(180F + py2, 0, 1F, 0);
                GL11.glDisable(GL11.GL_CULL_FACE);
                this.renderTailModel(worm, i, pw, pt);
                GL11.glEnable(GL11.GL_CULL_FACE);
            }
            GL11.glPopMatrix();
        }
        if (hurt) GL11.glColor4f(1, 1, 1, 1);
    }

    protected void renderHeadModel(EntitySludgeWorm worm, int frame, float w, float pt) {
        this.bindTexture(TEXTURE_HEAD);
        this.model.renderHead(worm, frame, w, pt);
    }

    protected void renderBodyModel(EntitySludgeWorm worm, int frame, float w, float pt) {
        this.bindTexture(TEXTURE_BODY);
        this.model.renderBody(worm, frame, w, pt);
    }

    protected void renderTailModel(EntitySludgeWorm worm, int frame, float w, float pt) {
        this.bindTexture(TEXTURE_BODY);
        this.model.renderTail(worm, frame, w, pt);
    }

    /** 1.12 RenderTinySludgeWorm: the tiny model, half the wobble. */
    public static class Tiny extends RenderSludgeWorm {
        private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/tiny_sludge_worm.png");
        private final wod.blbackport.client.model.dungeon.ModelTinySludgeWorm tiny = new wod.blbackport.client.model.dungeon.ModelTinySludgeWorm();

        @Override
        protected void renderHeadModel(EntitySludgeWorm worm, int frame, float w, float pt) {
            this.bindTexture(TEXTURE);
            this.tiny.renderHead(worm, frame, w / 2, pt);
        }

        @Override
        protected void renderBodyModel(EntitySludgeWorm worm, int frame, float w, float pt) {
            this.bindTexture(TEXTURE);
            this.tiny.renderBody(worm, frame, w / 2, pt);
        }

        @Override
        protected void renderTailModel(EntitySludgeWorm worm, int frame, float w, float pt) {
            this.bindTexture(TEXTURE);
            this.tiny.renderTail(worm, frame, w / 2, pt);
        }

        @Override
        protected ResourceLocation getEntityTexture(Entity e) {
            return TEXTURE;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEXTURE_HEAD;
    }
}
