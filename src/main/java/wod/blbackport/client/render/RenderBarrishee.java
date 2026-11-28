package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.dungeon.ModelBarrishee;
import wod.blbackport.entity.dungeon.EntityBarrishee;

/**
 * 1.12 RenderBarrishee: shadow 1, the glowing face overlay (barrishee_face), half a block lower while it rises from the
 * ground (ambush) or slams, and a small shudder down while it screams. The light of the BL world shader while screaming
 * is not ported.
 */
@SideOnly(Side.CLIENT)
public class RenderBarrishee extends RenderLiving {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/barrishee.png");
    private static final ResourceLocation FACE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/barrishee_face.png");

    public RenderBarrishee() {
        super(new ModelBarrishee(), 1.0F);
        this.setRenderPassModel(this.mainModel); // setRenderPassModel: the same model for the face pass
    }

    private static int fudge(EntityBarrishee e) {
        int t = e.getScreamTimer();
        if (t >= 20 && t <= 30) return t - 20;
        if (t > 30 && t < 40) return 10;
        if (t >= 40) return -t + 50;
        return 0;
    }

    @Override
    protected void preRenderCallback(EntityLivingBase entity, float pt) { // preRenderCallback
        EntityBarrishee e = (EntityBarrishee) entity;
        if (e.isAmbushSpawn() || e.isSlamming()) {
            if (e.isScreaming()) GL11.glTranslatef(0F, -0.5F + e.standingAngle * 0.5F - fudge(e) * 0.00625F - 0.0625F, 0F);
            else GL11.glTranslatef(0F, -0.5F + e.standingAngle * 0.5F, 0F);
        } else if (e.isScreaming()) {
            GL11.glTranslatef(0F, -fudge(e) * 0.00625F - 0.0625F, 0F);
        }
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float pt) { // shouldRenderPass
        if (pass == 0) {
            this.bindTexture(FACE);
            return GlowOverlay.begin(entity);
        }
        if (pass == 1) GlowOverlay.end(entity, pt);
        return -1;
    }

    @Override
    protected void func_82408_c(EntityLivingBase entity, int pass, float pt) {
        GlowOverlay.additive(entity);
    }

    @Override
    protected int inheritRenderPass(EntityLivingBase entity, int pass, float pt) {
        return -1;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) { return TEXTURE; }

    /** Starts the gear rumble loop for a Barrishee that has none playing. */
    public static void tickGearSound(EntityBarrishee b) {
        GearSound s = (GearSound) b.gearSound;
        if (s == null || s.isDonePlaying()) { // isDonePlaying
            if (!b.isEntityAlive()) return;
            s = new GearSound(b);
            b.gearSound = s;
            net.minecraft.client.Minecraft.getMinecraft().getSoundHandler().playSound(s);
        }
    }

    /** Like the vanilla MovingSoundMinecart (minecart.base): louder the faster it walks, pitch 0.5, grinding gears. */
    static final class GearSound extends net.minecraft.client.audio.MovingSound {
        private final EntityBarrishee b;
        private float distance = 0.0F;

        GearSound(EntityBarrishee b) {
            super(new ResourceLocation("minecart.base"));
            this.b = b;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.volume = 0.0F;
        }

        @Override
        public void update() {
            if (this.b.isDead) {
                this.donePlaying = true;
                return;
            }
            this.xPosF = (float) this.b.posX;
            this.yPosF = (float) this.b.posY;
            this.zPosF = (float) this.b.posZ;
            double dx = this.b.posX - this.b.prevPosX, dz = this.b.posZ - this.b.prevPosZ;
            float speed = (float) Math.sqrt(dx * dx + dz * dz);
            this.distance = net.minecraft.util.MathHelper.clamp_float(this.distance + 0.0025F, 0.0F, 1.0F);
            this.volume = speed >= 0.01F ? net.minecraft.util.MathHelper.clamp_float(speed * 4.0F, 0.0F, 0.5F) * (0.7F + this.distance * 0.3F) : 0.0F;
            this.field_147663_c = 0.5F; // pitch
        }
    }
}
