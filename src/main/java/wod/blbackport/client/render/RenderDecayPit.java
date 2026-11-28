package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.DecayPitBlocks;
import wod.blbackport.client.model.dungeon.ModelDecayPitChain;
import wod.blbackport.client.model.dungeon.ModelDecayPitPlug;
import wod.blbackport.client.model.dungeon.ModelDecayPitTarget;

/**
 * 1.12 RenderDecayPitControl, RenderDecayPitHangingChain, RenderDecayPitGroundChain.
 * Control: the floor around the hole (lit by the block above): outer gear mask ring (r 4.25..7.5) at y + 3, inner (r
 * 2.75..4.25) at y + 2, the vertical ring wall between them, the hole bottom (r 2.25) at y + 1; then over them the outer
 * ring texture turning one way and the inner one the other way (texture matrix), and two hole swirl layers without depth
 * writes. Fades out with the floor. Plugged: the plug falls in, and until the floor is gone its chains and the target
 * model fade with it. The state is set back after drawing (no push/popAttrib: Angelica caches the GL state).
 * Hanging chain: four chains (1.12 ModelDecayPitChain) at the sides of the block hang down 4 + depth blocks.
 * Ground chain: 5 links above the block, moving up or down with the target.
 */
@SideOnly(Side.CLIENT)
public class RenderDecayPit extends TileEntitySpecialRenderer {

    private static ResourceLocation tex(String n) { return new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/" + n + ".png"); }

    private static final ResourceLocation OUTER_RING = tex("decay_pit_outer_ring"), INNER_RING = tex("decay_pit_inner_ring"),
            OUTER_MASK = tex("decay_pit_outer_gear_mask"), INNER_MASK = tex("decay_pit_inner_gear_mask"), VERTICAL_RING = tex("decay_pit_vertical_ring"),
            HOLE_1 = tex("decay_pit_hole_1"), HOLE_2 = tex("decay_pit_hole_2"), HOLE_3 = tex("decay_pit_hole_3"),
            PLUG = tex("decay_pit_plug"), CHAIN = tex("decay_pit_chain");
    private static final ResourceLocation COMPACTED_MUD = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/blocks/compacted_mud.png");

    private static final ModelDecayPitPlug PLUG_MODEL = new ModelDecayPitPlug();
    private static final ModelDecayPitTarget TARGET_MODEL = new ModelDecayPitTarget();
    static final ModelDecayPitChain CHAIN_MODEL = new ModelDecayPitChain();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
        if (te instanceof DecayPitBlocks.TileControl) this.control((DecayPitBlocks.TileControl) te, x, y, z, pt);
        else if (te instanceof DecayPitBlocks.TileHangingChain) this.hanging((DecayPitBlocks.TileHangingChain) te, x, y, z, pt);
        else if (te instanceof DecayPitBlocks.TileGroundChain) this.ground((DecayPitBlocks.TileGroundChain) te, x, y, z, pt);
    }

    private void control(DecayPitBlocks.TileControl te, double x, double y, double z, float pt) {
        int light = te.getWorldObj().getLightBrightnessForSkyBlocks(te.xCoord, te.yCoord + 1, te.zCoord, 0); // getLightBrightnessForSkyBlocks
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        float fade = te.floorFadeTicksPrev + (te.floorFadeTicks - te.floorFadeTicksPrev) * pt;
        Tessellator t = Tessellator.instance;
        if (te.showFloor) {
            float rot = te.animationTicksPrev + (te.animationTicks - te.animationTicksPrev) * pt;
            GL11.glPushMatrix();
            // opaque layers without blending while the floor is not fading (a blended TESR comes out see-through under the shaderpack)
            if (fade > 0) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            } else {
                GL11.glDisable(GL11.GL_BLEND);
            }
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1, 1, 1, 1 - fade);
            double cx = x + 0.5D, cz = z + 0.5D;

            this.ring(OUTER_MASK, cx, y + 3.001D, cz, 7.5D, 4.25D, false);
            this.ring(INNER_MASK, cx, y + 2.001D, cz, 4.25D, 2.75D, false);
            this.ring(VERTICAL_RING, cx, y + 3.001D, cz, 7.5D, 4.25D, true);
            this.funnel(cx, y, cz, fade);
            this.ring(HOLE_1, cx, y + 1.003D, cz, 2.25D, 0, false);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            texRotation(rot);
            this.ring(OUTER_RING, cx, y + 3.003D, cz, 7.5D, 4.24D, false);
            texRotation(-rot);
            this.ring(INNER_RING, cx, y + 2.003D, cz, 4.25D, 2.75D, false);

            GL11.glDepthMask(false);
            texRotation(rot);
            this.ring(HOLE_2, cx, y + 1.503D, cz, 2.0D, 0, false);
            texRotation(rot * 2.0F);
            this.ring(HOLE_3, cx, y + 1.753D, cz, 2.25D, 0, false);
            GL11.glMatrixMode(GL11.GL_TEXTURE);
            GL11.glLoadIdentity();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glDepthMask(true);

            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }

        if (te.isPlugged) {
            float fall = te.plugDropTicksPrev + (te.plugDropTicks - te.plugDropTicksPrev) * pt;
            GL11.glDisable(GL11.GL_BLEND); // the plug is opaque
            GL11.glEnable(GL11.GL_ALPHA_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glColor4f(1, 1, 1, 1);
            this.bindTexture(PLUG); // bindTexture
            GL11.glPushMatrix();
            float jump = (te.plugJumpPrev + (te.plugJump - te.plugJumpPrev) * pt) * 0.1F;
            GL11.glTranslated(x + 0.5D, y + 4 - fall + jump, z + 0.5D);
            GL11.glScalef(-1, -1, 1);
            GL11.glRotatef(te.plugRotation, 0, 1, 0);
            PLUG_MODEL.renderJustPlug(0.0625F);
            GL11.glPopMatrix();
            if (te.showFloor) {
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                GL11.glColor4f(1, 1, 1, 1 - fade);
                GL11.glPushMatrix();
                GL11.glTranslated(x + 0.5D, y + 4 - fall, z + 0.5D);
                GL11.glScalef(-1, -1, 1);
                PLUG_MODEL.renderJustChains(0.0625F);
                GL11.glPopMatrix();
                GL11.glPushMatrix();
                GL11.glTranslated(x + 0.5D, y + 7 - fall, z + 0.5D);
                GL11.glScalef(-1, -1, 1);
                TARGET_MODEL.render(0.0625F);
                GL11.glPopMatrix();
            }
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_BLEND);
        }
    }

    /**
     * The 1.12 pit has sloped compacted mud blocks around the hole (a funnel from the inner ring down to the hole); here
     * they are compacted mud slabs (a square step), so the funnel is drawn over them: from r 2.75 at y + 2 to r 1.5 just
     * above the slab tops, then down to r 1.0 at the hole bottom. Darker towards the hole.
     */
    private void funnel(double cx, double y, double cz, float fade) {
        this.bindTexture(COMPACTED_MUD);
        Tessellator t = Tessellator.instance;
        double[][] rings = {{2.75D, 2.002D, 0.85F}, {1.5D, 1.52D, 0.6F}, {1.0D, 1.004D, 0.3F}};
        t.startDrawingQuads();
        for (int k = 0; k < rings.length - 1; k++) {
            double r1 = rings[k][0], y1 = rings[k][1], r2 = rings[k + 1][0], y2 = rings[k + 1][1];
            float c1 = (float) rings[k][2], c2 = (float) rings[k + 1][2];
            double slope = Math.sqrt((r1 - r2) * (r1 - r2) + (y1 - y2) * (y1 - y2));
            for (int part = 0; part < 24; part++) {
                double a1 = Math.toRadians(15.0D * part), a2 = Math.toRadians(15.0D * part + 15.0D);
                double s1 = -Math.sin(a1), c1a = Math.cos(a1), s2 = -Math.sin(a2), c2a = Math.cos(a2);
                double u1 = part * 0.5D, u2 = part * 0.5D + 0.5D;
                t.setColorRGBA_F(c1, c1, c1, 1 - fade);
                t.addVertexWithUV(cx + s1 * r1, y + y1, cz + c1a * r1, u1, 0);
                t.addVertexWithUV(cx + s2 * r1, y + y1, cz + c2a * r1, u2, 0);
                t.setColorRGBA_F(c2, c2, c2, 1 - fade);
                t.addVertexWithUV(cx + s2 * r2, y + y2, cz + c2a * r2, u2, slope);
                t.addVertexWithUV(cx + s1 * r2, y + y2, cz + c1a * r2, u1, slope);
            }
        }
        t.draw();
        GL11.glColor4f(1, 1, 1, 1 - fade);
    }

    private static void texRotation(float deg) {
        GL11.glMatrixMode(GL11.GL_TEXTURE);
        GL11.glLoadIdentity();
        GL11.glTranslatef(0.5F, 0.5F, 0);
        GL11.glRotatef(deg, 0, 0, 1);
        GL11.glTranslatef(-0.5F, -0.5F, 0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
    }

    /** 24 parts of 15 degrees; 1.12 buildRingQuads (flat ring with the texture laid over the outer circle, or the inner wall one block high). */
    private void ring(ResourceLocation tex, double x, double y, double z, double outer, double inner, boolean wall) {
        this.bindTexture(tex);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (int part = 0; part < 24; part++) {
            double a1 = Math.toRadians(15.0D * part), a2 = Math.toRadians(15.0D * part + 15.0D);
            double xo1 = -Math.sin(a1) * outer, zo1 = Math.cos(a1) * outer, xi1 = -Math.sin(a1) * inner, zi1 = Math.cos(a1) * inner;
            double xo2 = -Math.sin(a2) * outer, zo2 = Math.cos(a2) * outer, xi2 = -Math.sin(a2) * inner, zi2 = Math.cos(a2) * inner;
            if (!wall) {
                t.addVertexWithUV(x + xo1, y, z + zo1, zo1 / outer / 2 + 0.5, 1 - (xo1 / outer / 2 + 0.5));
                t.addVertexWithUV(x + xi1, y, z + zi1, zi1 / outer / 2 + 0.5, 1 - (xi1 / outer / 2 + 0.5));
                t.addVertexWithUV(x + xi2, y, z + zi2, zi2 / outer / 2 + 0.5, 1 - (xi2 / outer / 2 + 0.5));
                t.addVertexWithUV(x + xo2, y, z + zo2, zo2 / outer / 2 + 0.5, 1 - (xo2 / outer / 2 + 0.5));
            } else {
                t.addVertexWithUV(x + xi1, y, z + zi1, 1, 1);
                t.addVertexWithUV(x + xi1, y - 1, z + zi1, 1, 0);
                t.addVertexWithUV(x + xi2, y - 1, z + zi2, 0, 0);
                t.addVertexWithUV(x + xi2, y, z + zi2, 0, 1);
            }
        }
        t.draw();
    }

    private void hanging(DecayPitBlocks.TileHangingChain te, double x, double y, double z, float pt) {
        this.bindTexture(CHAIN);
        float depth = te.progress * DecayPitBlocks.TileHangingChain.MOVE_UNIT;
        int n = 4 + (int) Math.floor(depth);
        for (int len = 0; len <= n; len++) {
            double yy = y + len - depth;
            chainPart(x + 1.5D, yy, z + 0.5D, 0);
            chainPart(x - 0.5D, yy, z + 0.5D, 180);
            chainPart(x + 0.5D, yy, z + 1.5D, 90);
            chainPart(x + 0.5D, yy, z - 0.5D, 270);
        }
    }

    private static void chainPart(double x, double y, double z, float angle) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y - 2.5D, z);
        GL11.glScalef(-1, -1, 1);
        GL11.glRotatef(angle, 0, 1, 0);
        CHAIN_MODEL.render(0.0625F);
        GL11.glPopMatrix();
    }

    private void ground(DecayPitBlocks.TileGroundChain te, double x, double y, double z, float pt) {
        float scroll = (te.animationTicksChainPrev + (te.animationTicksChain - te.animationTicksChainPrev) * pt) * 0.0078125F;
        int meta = te.getBlockMetadata(); // getBlockMetadata: S0 W1 N2 E3
        int[] easy = {0, 1, 2, 3}; // 1.12 easyFacingIndex equals the horizontal index
        float rot = easy[meta & 3] * 90.0F;
        this.bindTexture(CHAIN);
        if (te.moving) {
            GL11.glPushMatrix();
            if (te.raising) GL11.glTranslated(x + 0.5D, y + 0.5D + scroll, z + 0.5D);
            else GL11.glTranslated(x + 0.5D, y + te.length + 1.5D - scroll, z + 0.5D);
            GL11.glScalef(-1, -1, 1);
            GL11.glRotatef(rot, 0, 1, 0);
            CHAIN_MODEL.render(0.0625F);
            GL11.glPopMatrix();
        }
        for (int len = 1; len <= te.length; len++) {
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5D, y + len + 0.5D + (te.raising ? scroll : -scroll), z + 0.5D);
            GL11.glScalef(-1, -1, 1);
            GL11.glRotatef(rot, 0, 1, 0);
            CHAIN_MODEL.render(0.0625F);
            GL11.glPopMatrix();
        }
    }
}
