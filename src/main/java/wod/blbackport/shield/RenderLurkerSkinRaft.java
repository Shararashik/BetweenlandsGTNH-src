package wod.blbackport.shield;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.client.model.shield.ModelLurkerSkinShield;

/** 1.12 RenderLurkerSkinRaft: the lurker skin shield model laid flat (renderAsRaft), boat rotation and hit wobble. */
@SideOnly(Side.CLIENT)
public class RenderLurkerSkinRaft extends Render {

    private static final ResourceLocation TEXTURE = new ResourceLocation(WoDBetweenlandsBackport.MODID, "textures/entity/lurker_skin_raft.png");
    private final ModelLurkerSkinShield model = new ModelLurkerSkinShield(64);

    public RenderLurkerSkinRaft() {
        this.shadowSize = 0.5F; // shadowSize
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partialTicks) {
        EntityBoat boat = (EntityBoat) e;
        GL11.glPushMatrix();
        // 1.7.10 boat: posY is the middle of the box (1.12: the bottom), so 0.375 - 0.125; its yaw is the angle of the
        // backward motion, atan2(-dz, -dx), = entity yaw + 270: the 1.12 rotation 180 - entity yaw becomes 90 - yaw
        GL11.glTranslatef((float) x, (float) y + 0.25F, (float) z);
        GL11.glRotatef(90.0F - yaw, 0.0F, 1.0F, 0.0F);
        float wobble = boat.getTimeSinceHit() - partialTicks; // getTimeSinceHit
        float strength = boat.getDamageTaken() - partialTicks; // getDamageTaken
        if (strength < 0.0F) strength = 0.0F;
        if (wobble > 0.0F) {
            GL11.glRotatef(MathHelper.sin(wobble) * wobble * strength / 10.0F * boat.getForwardDirection(), 1.0F, 0.0F, 0.0F); // getForwardDirection
        }
        GL11.glScalef(-1.0F, -1.0F, 1.0F);
        this.bindEntityTexture(e); // bindEntityTexture
        this.model.renderAsRaft(e, partialTicks, 0.0F, -0.1F, 0.0F, 0.0F, 0.0625F);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return TEXTURE;
    }
}
