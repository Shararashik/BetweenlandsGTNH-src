package wod.blbackport.client.render;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.lang.reflect.Method;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.RenderItemFrame;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.init.Items;
import net.minecraft.util.Direction;
import org.lwjgl.opengl.GL11;
import wod.blbackport.client.model.JsonBlockModel;
import wod.blbackport.content.ItemFrames;

/**
 * The Betweenlands item frame: the 1.12 frame and background models (item_frame, item_frame_background; the background
 * tinted with the frame's dye colour) in place of the vanilla wooden frame, then the vanilla item drawing (private
 * RenderItemFrame.func_82402_b, by reflection) and name tag. With a map in it the vanilla map frame is drawn as before.
 */
@SideOnly(Side.CLIENT)
public class RenderBLItemFrame extends RenderItemFrame {

    private static JsonBlockModel frame, background;
    private static Method renderItem;

    /** The models are loaded with the block icons (TextureStitchEvent on the blocks atlas). */
    public static void loadModels(IIconRegister reg) {
        frame = JsonBlockModel.load(reg, "item_frame");
        background = JsonBlockModel.load(reg, "item_frame_background");
    }

    @Override
    public void doRender(Entity entity, double x, double y, double z, float yaw, float pt) {
        EntityItemFrame e = (EntityItemFrame) entity;
        if (frame == null || (e.getDisplayedItem() != null && e.getDisplayedItem().getItem() == Items.filled_map)) { // a map: vanilla
            super.doRender(entity, x, y, z, yaw, pt);
            return;
        }
        int color = e instanceof ItemFrames.Frame ? ((ItemFrames.Frame) e).getColor() : 7;
        GL11.glPushMatrix();
        double d0 = e.posX - x - 0.5D, d1 = e.posY - y - 0.5D, d2 = e.posZ - z - 0.5D;
        int bx = e.field_146063_b + Direction.offsetX[e.hangingDirection], by = e.field_146064_c, bz = e.field_146062_d + Direction.offsetZ[e.hangingDirection];
        GL11.glTranslated(bx - d0, by - d1, bz - d2);
        // the frame: 1.12 model faces north with its back on the south side of the block; direction 0 S, 1 W, 2 N, 3 E
        float modelYaw = new float[]{180.0F, 270.0F, 0.0F, 90.0F}[e.hangingDirection & 3];
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_LIGHTING);
        this.bindTexture(TextureMap.locationBlocksTexture); // bindTexture: blocks atlas
        Tessellator t = Tessellator.instance;
        int light = e.getBrightnessForRender(pt); // getBrightnessForRender
        t.startDrawingQuads();
        frame.render(t, 0, 0, 0, modelYaw, light, 0xFFFFFF);
        background.render(t, 0, 0, 0, modelYaw, light, ItemFrames.COLORS[color & 15] & 0xFFFFFF);
        t.draw();
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
        try {
            if (renderItem == null) renderItem = ReflectionHelper.findMethod(RenderItemFrame.class, this, new String[]{"func_82402_b", "renderItemInFrame"}, EntityItemFrame.class);
            renderItem.invoke(this, e);
        } catch (Exception ex) {
            // item not drawn
        }
        GL11.glPopMatrix();
        this.func_147914_a(e, x + Direction.offsetX[e.hangingDirection] * 0.3F, y - 0.25D, z + Direction.offsetZ[e.hangingDirection] * 0.3F); // name tag
    }
}
