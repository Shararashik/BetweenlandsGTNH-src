package wod.blbackport.client.model;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import thebetweenlands.client.model.MowzieModelRenderer;
import wod.blbackport.client.particle.ParticleSprites;
import wod.blbackport.client.render.RenderBoulderSprite;
import wod.blbackport.entity.EntityBoulderSprite;

/**
 * Port of thebetweenlands.client.render.model.entity.ModelBoulderSprite (1.12): boxes, init pose and the walk/roll
 * animation unchanged (setLivingAnimations). Stalactites on the back: SpikeRenderer meshes built from the entity's
 * seed (1.12 EntityBoulderSprite.initStalactiteModels), textures from the block atlas (thebetweenlands:stalacmite_*
 * of the 1.7.10 stalactite block = blocks/stalactite_* of 1.12).
 */
@SideOnly(Side.CLIENT)
public class ModelBoulderSprite extends MowzieModelBaseBL {

    public MowzieModelRenderer block_main, brow1, nosebridge, mosstache_left1, mosstache_right1, lebushybeard, leg_left, leg_right,
            brow_left, brow_right, nosetip, nosewings, mosstache_left2, mossbush_left1, mosstache_right2, mossbush_right1,
            lebushybeard_sideleft, lebushybeard_sideright, actualbush, extrabush;
    public StalactitesModelRenderer stalactites;

    public ModelBoulderSprite() {
        this.textureWidth = 128;
        this.textureHeight = 128;
        this.mosstache_left1 = new MowzieModelRenderer(this, 0, 61);
        this.mosstache_left1.setRotationPoint(0.0F, 6.0F, -6.5F);
        this.mosstache_left1.addBox(0.0F, -3.0F, -3.0F, 4, 3, 3, 0.0F);
        this.setRotateAngle(this.mosstache_left1, 0.0F, 0.0F, 0.091106184F);
        this.mossbush_left1 = new MowzieModelRenderer(this, 36, 61);
        this.mossbush_left1.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.mossbush_left1.addBox(-0.5F, -3.5F, -3.5F, 5, 4, 4, 0.0F);
        this.nosewings = new MowzieModelRenderer(this, 34, 50);
        this.nosewings.setRotationPoint(0.0F, -1.0F, 1.0F);
        this.nosewings.addBox(-4.0F, 0.0F, 0.0F, 8, 4, 4, 0.0F);
        this.lebushybeard = new MowzieModelRenderer(this, 0, 81);
        this.lebushybeard.setRotationPoint(0.0F, 7.5F, -6.5F);
        this.lebushybeard.addBox(-8.5F, -4.0F, -3.0F, 17, 4, 4, 0.0F);
        this.setRotateAngle(this.lebushybeard, -0.091106184F, 0.0F, 0.0F);
        this.mossbush_right1 = new MowzieModelRenderer(this, 36, 71);
        this.mossbush_right1.setRotationPoint(0.0F, 0.0F, 0.0F);
        this.mossbush_right1.addBox(-4.5F, -3.5F, -3.5F, 5, 4, 4, 0.0F);
        this.leg_right = new MowzieModelRenderer(this, 84, 0);
        this.leg_right.setRotationPoint(-4.0F, 7.5F, 2.5F);
        this.leg_right.addBox(-3.0F, 0.0F, -6.0F, 6, 4, 6, 0.0F);
        this.setRotateAngle(this.leg_right, 0.045553092F, 0.0F, 0.0F);
        this.block_main = new MowzieModelRenderer(this, 0, 0);
        this.block_main.setRotationPoint(0.0F, 12.6F, 1.8F);
        this.block_main.addBox(-8.0F, -8.5F, -6.5F, 16, 16, 13, 0.0F);
        this.setRotateAngle(this.block_main, -0.045553092F, 0.0F, 0.0F);
        this.nosetip = new MowzieModelRenderer(this, 17, 50);
        this.nosetip.setRotationPoint(0.0F, 0.0F, -4.0F);
        this.nosetip.addBox(-2.01F, 0.0F, 0.0F, 4, 3, 4, 0.0F);
        this.setRotateAngle(this.nosetip, 0.18203785F, 0.0F, 0.0F);
        this.mosstache_right1 = new MowzieModelRenderer(this, 0, 71);
        this.mosstache_right1.setRotationPoint(0.0F, 6.0F, -6.5F);
        this.mosstache_right1.addBox(-4.0F, -3.0F, -3.0F, 4, 3, 3, 0.0F);
        this.setRotateAngle(this.mosstache_right1, 0.0F, 0.0F, -0.091106184F);
        this.leg_left = new MowzieModelRenderer(this, 59, 0);
        this.leg_left.setRotationPoint(4.0F, 7.5F, 2.5F);
        this.leg_left.addBox(-3.0F, 0.0F, -6.0F, 6, 4, 6, 0.0F);
        this.setRotateAngle(this.leg_left, 0.045553092F, 0.0F, 0.0F);
        this.brow_right = new MowzieModelRenderer(this, 31, 38);
        this.brow_right.setRotationPoint(-1.0F, 2.0F, -2.0F);
        this.brow_right.addBox(-8.0F, 0.0F, -1.0F, 8, 4, 7, 0.0F);
        this.setRotateAngle(this.brow_right, 0.0F, 0.0F, 0.045553092F);
        this.actualbush = new MowzieModelRenderer(this, 0, 91);
        this.actualbush.setRotationPoint(0.0F, 0.0F, -3.0F);
        this.actualbush.addBox(-7.5F, 0.0F, 0.0F, 15, 4, 8, 0.0F);
        this.setRotateAngle(this.actualbush, 0.13665928F, 0.0F, 0.0F);
        this.lebushybeard_sideleft = new MowzieModelRenderer(this, 43, 81);
        this.lebushybeard_sideleft.setRotationPoint(8.5F, 0.0F, 1.0F);
        this.lebushybeard_sideleft.addBox(-3.0F, -4.0F, 0.0F, 3, 4, 5, 0.0F);
        this.setRotateAngle(this.lebushybeard_sideleft, 0.091106184F, 0.0F, 0.0F);
        this.extrabush = new MowzieModelRenderer(this, 47, 91);
        this.extrabush.setRotationPoint(0.0F, 0.0F, -3.0F);
        this.extrabush.addBox(-2.5F, -2.5F, -0.4F, 5, 5, 1, 0.0F);
        this.setRotateAngle(this.extrabush, 0.13665928F, 0.0F, 0.0F);
        this.nosebridge = new MowzieModelRenderer(this, 0, 50);
        this.nosebridge.setRotationPoint(0.0F, 0.5F, -6.5F);
        this.nosebridge.addBox(-2.0F, -6.0F, -4.0F, 4, 6, 4, 0.0F);
        this.setRotateAngle(this.nosebridge, -0.091106184F, 0.0F, 0.0F);
        this.brow_left = new MowzieModelRenderer(this, 0, 38);
        this.brow_left.setRotationPoint(1.0F, 2.0F, -2.0F);
        this.brow_left.addBox(0.0F, 0.0F, -1.0F, 8, 4, 7, 0.0F);
        this.setRotateAngle(this.brow_left, 0.0F, 0.0F, -0.045553092F);
        this.mosstache_left2 = new MowzieModelRenderer(this, 15, 61);
        this.mosstache_left2.setRotationPoint(4.0F, 0.0F, 0.0F);
        this.mosstache_left2.addBox(0.0F, -3.0F, -2.99F, 5, 3, 5, 0.0F);
        this.setRotateAngle(this.mosstache_left2, 0.0F, 0.0F, -0.27314404F);
        this.mosstache_right2 = new MowzieModelRenderer(this, 15, 71);
        this.mosstache_right2.setRotationPoint(-4.0F, 0.0F, 0.0F);
        this.mosstache_right2.addBox(-5.0F, -3.0F, -3.0F, 5, 3, 5, 0.0F);
        this.setRotateAngle(this.mosstache_right2, 0.0F, 0.0F, 0.27314404F);
        this.lebushybeard_sideright = new MowzieModelRenderer(this, 60, 81);
        this.lebushybeard_sideright.setRotationPoint(-8.5F, 0.0F, 1.0F);
        this.lebushybeard_sideright.addBox(0.0F, -4.0F, 0.0F, 3, 4, 5, 0.0F);
        this.setRotateAngle(this.lebushybeard_sideright, 0.091106184F, 0.0F, 0.0F);
        this.brow1 = new MowzieModelRenderer(this, 0, 31);
        this.brow1.setRotationPoint(0.0F, -8.5F, -6.5F);
        this.brow1.addBox(-8.0F, 0.0F, -2.0F, 16, 4, 2, 0.0F);
        this.block_main.addChild(this.mosstache_left1);
        this.mosstache_left1.addChild(this.mossbush_left1);
        this.nosetip.addChild(this.nosewings);
        this.block_main.addChild(this.lebushybeard);
        this.mosstache_right1.addChild(this.mossbush_right1);
        this.block_main.addChild(this.leg_right);
        this.nosebridge.addChild(this.nosetip);
        this.block_main.addChild(this.mosstache_right1);
        this.block_main.addChild(this.leg_left);
        this.brow1.addChild(this.brow_right);
        this.lebushybeard.addChild(this.actualbush);
        this.lebushybeard.addChild(this.lebushybeard_sideleft);
        this.lebushybeard.addChild(this.extrabush);
        this.block_main.addChild(this.nosebridge);
        this.brow1.addChild(this.brow_left);
        this.mosstache_left1.addChild(this.mosstache_left2);
        this.mosstache_right1.addChild(this.mosstache_right2);
        this.lebushybeard.addChild(this.lebushybeard_sideright);
        this.block_main.addChild(this.brow1);
        this.stalactites = new StalactitesModelRenderer(this);
        this.block_main.addChild(this.stalactites);
        this.setInitPose();
    }

    @Override
    public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) { // render
        EntityBoulderSprite sprite = (EntityBoulderSprite) entity;
        this.stalactites.setStalactites(TextureMap.locationBlocksTexture, getStalactites(sprite), RenderBoulderSprite.TEXTURE);
        this.block_main.render(f5);
    }

    /** 1.12 EntityBoulderSprite.initStalactiteModels, cached on the entity. */
    @SuppressWarnings("unchecked")
    private static List<SpikeRenderer> getStalactites(EntityBoulderSprite sprite) {
        if (sprite.stalactites == null) {
            List<SpikeRenderer> list = new ArrayList<SpikeRenderer>();
            Random rng = new Random();
            rng.setSeed(sprite.getStalactitesSeed());
            if (sprite.getNumStalactites() > 0 && ParticleSprites.stalactiteBottom != null) {
                for (int i = 0; i < sprite.getNumStalactites(); ++i) {
                    double ox = -0.08D + rng.nextDouble() * 0.5D - 0.25D, oy = 0.5D, oz = -0.15D + rng.nextDouble() * 0.5D - 0.25D;
                    float scale = (0.2F + rng.nextFloat() * 0.4F) * 0.6F;
                    list.add(new SpikeRenderer(sprite.getStalactiteHeights()[i], scale, scale, scale, rng.nextLong(), ox, oy, oz)
                            .build(ParticleSprites.stalactiteBottom, ParticleSprites.stalactiteMiddle));
                }
            }
            sprite.stalactites = (List) list;
        }
        return (List) sprite.stalactites;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entityIn, float limbSwing, float limbSwingAngle, float partialTickTime) { // setLivingAnimations
        this.setToInitPose();
        EntityBoulderSprite entity = (EntityBoulderSprite) entityIn;
        float globalSpeed = 2.0F;
        float globalDegree = 0.8F;
        float legDegree = 0.8F;
        this.walk(this.leg_left, 0.5F * globalSpeed, 0.8F * legDegree, false, -2.0F, 0.6F * legDegree, limbSwing, limbSwingAngle);
        this.walk(this.leg_right, 0.5F * globalSpeed, 0.8F * legDegree, true, -2.0F, 0.6F * legDegree, limbSwing, limbSwingAngle);
        this.bob(this.block_main, 0.5F * globalSpeed, 2.0F, true, limbSwing, limbSwingAngle);
        this.swing(this.block_main, globalSpeed * 0.5F, globalDegree * 0.6F, false, 2.8F, 0.0F, limbSwing + 1.5F, limbSwingAngle);
        this.flap(this.block_main, globalSpeed * 0.5F, globalDegree * 0.3F, false, 2.8F, 0.0F, limbSwing - 1.25F, limbSwingAngle);
        this.walk(this.block_main, globalSpeed * 0.5F, globalDegree * 0.15F, false, 0.2F, 0.0F, limbSwing * 1.1F, limbSwingAngle);
        float rollAnimationWeight = entity.getRollAnimationWeight(partialTickTime);
        float bobWeight = rollAnimationWeight * (1.0F - entity.getRollAnimationInAirWeight(partialTickTime));
        float rollAnimation = 0.415F + entity.getRollAnimation(partialTickTime);
        this.block_main.offsetY = (-((float) Math.abs(Math.sin((rollAnimation + 0.6F) * Math.PI))) * 0.8F + 0.3F) * bobWeight; // offsetY
        float rollRotX = (float) ((rollAnimation + ((Math.sin((rollAnimation + 0.5F) * Math.PI * 2.0D) + 1.0D) * 0.05000000074505806D + 0.5D)
                * 1.100000023841858D) * Math.PI * 2.0D) % 6.2831855F;
        this.block_main.rotateAngleX = rollRotX - 0.045553092F * (1.0F - bobWeight);
    }

    public void setRotateAngle(ModelRenderer r, float x, float y, float z) {
        r.rotateAngleX = x;
        r.rotateAngleY = y;
        r.rotateAngleZ = z;
    }

    /** ModelBoulderSprite.StalactitesModelRenderer: draws the spikes in the frame of block_main, flipped (-1, -1, 1). */
    public static class StalactitesModelRenderer extends MowzieModelRenderer {
        private List<SpikeRenderer> stalactites;
        private ResourceLocation texture;
        private ResourceLocation prevTexture;

        public StalactitesModelRenderer(ModelBase model) {
            super(model);
        }

        public void setStalactites(ResourceLocation texture, List<SpikeRenderer> stalactites, ResourceLocation prevTexture) {
            this.texture = texture;
            this.stalactites = stalactites;
            this.prevTexture = prevTexture;
        }

        @Override
        public void render(float scale) { // render
            this.renderStalactites();
        }

        @Override
        public void renderWithRotation(float scale) { // renderWithRotation
            this.renderStalactites();
        }

        private void renderStalactites() {
            if (this.stalactites == null || this.stalactites.isEmpty()) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (this.texture != null) mc.getTextureManager().bindTexture(this.texture); // getTextureManager().bindTexture
            GL11.glPushMatrix();
            GL11.glScalef(-1.0F, -1.0F, 1.0F);
            Tessellator t = Tessellator.instance;
            t.startDrawingQuads(); // startDrawingQuads
            for (SpikeRenderer spike : this.stalactites) spike.upload(t);
            t.draw(); // draw
            GL11.glPopMatrix();
            if (this.prevTexture != null) mc.getTextureManager().bindTexture(this.prevTexture);
        }
    }
}
