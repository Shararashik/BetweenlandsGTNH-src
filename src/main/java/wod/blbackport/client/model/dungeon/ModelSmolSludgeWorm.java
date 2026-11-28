package wod.blbackport.client.model.dungeon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;

/** 1.12 ModelSmolSludgeWorm (head, body segment and tail of the small sludge worm; also the tiny sludge worm's parts). */
@SideOnly(Side.CLIENT)
public class ModelSmolSludgeWorm extends ModelBase {

    public ModelRenderer head1, mouth_left, mouth_bottom, jaw_bottom_left, jaw_bottom_right, butt, pincer_a, pincer_b, body1;

    public ModelSmolSludgeWorm() {
        this.textureWidth = 32;
        this.textureHeight = 32;
        this.jaw_bottom_right = new ModelRenderer(this, 11, 18);
        this.jaw_bottom_right.setRotationPoint(-1.5F, 1.0F, -2.5F);
        this.jaw_bottom_right.addBox(-0.5F, 0.0F, -3.5F, 1, 2, 4, 0.0F);
        rot(this.jaw_bottom_right, 0.136659280431156F, 0.0F, 0.7740535232594852F);
        this.mouth_left = new ModelRenderer(this, 0, 11);
        this.mouth_left.setRotationPoint(2.0F, -0.5F, -2.5F);
        this.mouth_left.addBox(-2.0F, -1.5F, -2.0F, 2, 3, 3, 0.0F);
        rot(this.mouth_left, 0.0F, -0.36425021489121656F, -0.22759093446006054F);
        this.jaw_bottom_left = new ModelRenderer(this, 0, 18);
        this.jaw_bottom_left.setRotationPoint(1.5F, 1.0F, -2.5F);
        this.jaw_bottom_left.addBox(-0.5F, 0.0F, -3.5F, 1, 2, 4, 0.0F);
        rot(this.jaw_bottom_left, 0.136659280431156F, 0.0F, -0.7740535232594852F);
        this.head1 = new ModelRenderer(this, 0, 0);
        this.head1.setRotationPoint(0.0F, 21.5F, 0.0F);
        this.head1.addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5, 0.0F);
        this.mouth_bottom = new ModelRenderer(this, 13, 11);
        this.mouth_bottom.setRotationPoint(-2.0F, -0.5F, -2.5F);
        this.mouth_bottom.addBox(0.0F, -1.5F, -2.0F, 2, 3, 3, 0.0F);
        rot(this.mouth_bottom, 0.0F, 0.36425021489121656F, 0.22759093446006054F);
        this.head1.addChild(this.jaw_bottom_right);
        this.head1.addChild(this.mouth_left);
        this.head1.addChild(this.jaw_bottom_left);
        this.head1.addChild(this.mouth_bottom);

        this.body1 = new ModelRenderer(this, 0, 15);
        this.body1.setRotationPoint(0.0F, 21.5F, 0.0F);
        this.body1.addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5, 0.0F);

        this.pincer_b = new ModelRenderer(this, 7, 9);
        this.pincer_b.setRotationPoint(0.0F, 2.0F, 2.0F);
        this.pincer_b.addBox(-0.5F, -2.0F, 0.0F, 1, 2, 3, 0.0F);
        rot(this.pincer_b, 0.18203784098300857F, 0.0F, 0.0F);
        this.butt = new ModelRenderer(this, 0, 0);
        this.butt.setRotationPoint(0.0F, 21.5F, 0.0F);
        this.butt.addBox(-2.0F, -1.5F, -1.5F, 4, 4, 4, 0.0F);
        this.pincer_a = new ModelRenderer(this, 0, 9);
        this.pincer_a.setRotationPoint(0.0F, -0.2F, 2.5F);
        this.pincer_a.addBox(-0.5F, 0.0F, 0.0F, 1, 2, 2, 0.0F);
        rot(this.pincer_a, -0.22759093446006054F, 0.0F, 0.0F);
        this.pincer_a.addChild(this.pincer_b);
        this.butt.addChild(this.pincer_a);
    }

    private static float smoothed(Entity worm, int frame, float pt) {
        return worm.ticksExisted + frame + pt; // 1.12: ticks + frame + (1) * partialTicks
    }

    public void renderHead(Entity worm, int frame, float wibbleStrength, float pt) {
        float t = smoothed(worm, frame, pt);
        float wibble = MathHelper.sin(1F + t * 0.25F) * 0.125F * wibbleStrength;
        float jaw = MathHelper.sin(1F + t * 0.5F) * 0.5F;
        GL11.glTranslatef(0F, -0.0625F - wibble * 0.5F, wibble * 2F);
        this.head1.render(0.0625F);
        this.head1.rotateAngleX = worm.rotationPitch / (180F / (float) Math.PI);
        this.jaw_bottom_left.rotateAngleY = -jaw;
        this.jaw_bottom_right.rotateAngleY = jaw;
        this.mouth_bottom.rotateAngleY = -jaw;
        this.mouth_left.rotateAngleY = jaw;
    }

    public void renderBody(Entity worm, int frame, float wibbleStrength, float pt) {
        float t = smoothed(worm, frame, pt);
        float wibble = MathHelper.sin(1F + t * 0.25F) * 0.125F * wibbleStrength;
        GL11.glTranslatef(0F, -wibble, -wibble * 2F);
        GL11.glScalef(1F + wibble * 2F, 1F + wibble, 1.25F - wibble * 1.5F);
        this.body1.render(0.0625F);
    }

    public void renderTail(Entity worm, int frame, float wibbleStrength, float pt) {
        float t = smoothed(worm, frame, pt);
        float wibble = MathHelper.sin(1F + t * 0.25F) * 0.125F * wibbleStrength;
        GL11.glTranslatef(0F, -0.0625F - wibble * 0.5F, -0.0625F + wibble * 2F);
        this.butt.render(0.0625F);
    }

    private static void rot(ModelRenderer m, float x, float y, float z) {
        m.rotateAngleX = x;
        m.rotateAngleY = y;
        m.rotateAngleZ = z;
    }
}
