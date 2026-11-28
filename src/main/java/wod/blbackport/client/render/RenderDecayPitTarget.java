package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelDecayPitPlug;
import wod.blbackport.client.model.dungeon.ModelDecayPitTarget;
import wod.blbackport.client.model.dungeon.ModelDecayPitTargetShield;
import wod.blbackport.entity.dungeon.EntityDecayPitTarget;

/**
 * 1.12 RenderDecayPitTarget: plug model (y + 1.5) and target model (y + 4.5) (0.88: without the 1.12 glow layers: under
 * the shaderpack the glow passes over the whole model made it see-through; the entity is drawn at full brightness anyway), the 16
 * cog shields at their part positions and yaw, and the four chain beams: from each side of the target 1.7 blocks out to
 * the ground chains 12 blocks away, plus the inner piece to the centre; a beam fades in while its target is on and the
 * target is not dropping (1.12 beamTransparencyTicks). The 1.12 beam texture (chain_beam) is drawn as RenderBeams' soft
 * camera-facing strip in its teal colour.
 */
@SideOnly(Side.CLIENT)
public class RenderDecayPitTarget extends Render {

    private static ResourceLocation tex(String n) { return new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/" + n + ".png"); }

    private static final ResourceLocation PLUG = tex("decay_pit_plug"), PLUG_GLOW = tex("decay_pit_plug_glow"),
            SHIELD = tex("decay_pit_target_shield"), TARGET = tex("decay_pit_target"), TARGET_GLOW = tex("decay_pit_target_glow");
    private static final ModelDecayPitPlug PLUG_MODEL = new ModelDecayPitPlug();
    private static final ModelDecayPitTargetShield SHIELD_MODEL = new ModelDecayPitTargetShield();
    private static final ModelDecayPitTarget TARGET_MODEL = new ModelDecayPitTarget();
    private static final float[] BEAM = {0.25F, 0.85F, 0.75F};

    public RenderDecayPitTarget() {
        this.shadowSize = 0.0F; // shadowSize
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {
        EntityDecayPitTarget t = (EntityDecayPitTarget) e;
        // the models are opaque: drawn without blending (a blended entity comes out see-through under the shaderpack),
        // only the glow layers blend
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 1.5D, z);
        GL11.glScalef(-1, -1, 1);
        this.bindTexture(PLUG);
        PLUG_MODEL.render(0.0625F);
        GL11.glPopMatrix();

        double mx = t.prevPosX + (t.posX - t.prevPosX) * pt;
        double my = t.prevPosY + (t.posY - t.prevPosY) * pt;
        double mz = t.prevPosZ + (t.posZ - t.prevPosZ) * pt;
        this.bindTexture(SHIELD);
        for (EntityDecayPitTarget.Part s : t.shields) {
            float angle = s.prevRotationYaw + (s.rotationYaw - s.prevRotationYaw) * pt;
            double sx = s.prevPosX + (s.posX - s.prevPosX) * pt;
            double sy = s.prevPosY + (s.posY - s.prevPosY) * pt;
            double sz = s.prevPosZ + (s.posZ - s.prevPosZ) * pt;
            GL11.glPushMatrix();
            GL11.glTranslated(x + sx - mx, y + sy - my + 1.5D, z + sz - mz);
            GL11.glScalef(-1, -1, 1);
            GL11.glRotatef(angle, 0, 1, 0);
            SHIELD_MODEL.render(0.0625F);
            GL11.glPopMatrix();
        }

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 4.5D, z);
        GL11.glScalef(-1, -1, 1);
        this.bindTexture(TARGET);
        boolean n = t.isTargetActive(1), e2 = t.isTargetActive(2), so = t.isTargetActive(4), we = t.isTargetActive(8);
        TARGET_MODEL.setLenses(n, e2, so, we, false);
        TARGET_MODEL.render(0.0625F);
        TARGET_MODEL.setLenses(true, true, true, true, false);
        GL11.glPopMatrix();

        GL11.glEnable(GL11.GL_CULL_FACE);
        this.beams(t, x, y, z, pt);
    }

    private void glow(EntityDecayPitTarget t, ResourceLocation tex, Object model, float pt) {
        this.bindTexture(tex);
        GlowOverlay.begin(t);
        this.draw(model);
        GlowOverlay.additive(t);
        this.draw(model);
        GlowOverlay.end(t, pt); // leaves blending off
        GL11.glEnable(GL11.GL_ALPHA_TEST);
    }

    private void draw(Object model) {
        if (model instanceof ModelDecayPitPlug) ((ModelDecayPitPlug) model).render(0.0625F);
        else ((ModelDecayPitTarget) model).render(0.0625F);
    }

    private void beams(EntityDecayPitTarget t, double x, double y, double z, float pt) {
        double yStart = t.height - 1.0D;
        float time = (t.ticksExisted + pt) / 20.0F;
        RenderBeams.beginAdditive();
        for (int i = 0; i < 4; i++) {
            float alpha = t.beamTransparencyTicks[i] / 15.0F;
            if (alpha <= 0) continue;
            double ix = i == 0 ? 1.7D : i == 1 ? -1.7D : 0, iz = i == 2 ? 1.7D : i == 3 ? -1.7D : 0;
            double ox = i == 0 ? 12 : i == 1 ? -12 : 0, oz = i == 2 ? 12 : i == 3 ? -12 : 0;
            double oy = 2.5D + t.getProgress() * EntityDecayPitTarget.MOVE_UNIT - yStart;
            double bx = x, by = y + yStart, bz = z;
            RenderBeams.beam(bx, by, bz, bx + ix, by, bz + iz, 0.2D, BEAM, alpha, time);
            RenderBeams.beam(bx + ix, by, bz + iz, bx + ox, by + oy, bz + oz, 0.2D, BEAM, alpha, time);
        }
        RenderBeams.endAdditive();
        RenderBeams.restore();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TARGET; }
}
