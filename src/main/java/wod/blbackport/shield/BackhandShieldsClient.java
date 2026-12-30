package wod.blbackport.shield;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import org.lwjgl.opengl.GL11;
import xonin.backhand.api.core.IBackhandPlayer;

/** Client half of BackhandShields: the use state of the local player and the stamina bar. */
@SideOnly(Side.CLIENT)
public final class BackhandShieldsClient {

    static boolean offhandInUse(EntityPlayer p) {
        return ((IBackhandPlayer) p).isOffhandItemInUse();
    }

    static int useCount(EntityPlayer p) {
        return p.getItemInUseCount();
    }

    /** The condition under which the item renderer puts the hand being drawn into the blocking pose (Backhand MixinItemRenderer). */
    static boolean raisedInFirstPerson(EntityPlayer p) {
        IBackhandPlayer b = (IBackhandPlayer) p;
        return p.getItemInUseCount() > 0 && b.isUsingOffhand() == b.isOffhandItemInUse();
    }

    /** As letting the use key go, the server hears of it. */
    static void release(EntityPlayer p) {
        if (p.isUsingItem()) Minecraft.getMinecraft().playerController.onStoppedUsingItem(p);
    }

    /** A thin bar under the crosshair while the stamina is not full; red when the shield cannot be raised. */
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HOTBAR) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null) return;
        BackhandShields.Stamina s = BackhandShields.stamina(p);
        if (s.value >= 1.0F) return;
        int x = event.resolution.getScaledWidth() / 2 - 10, y = event.resolution.getScaledHeight() / 2 + 12;
        Gui.drawRect(x - 1, y - 1, x + 21, y + 2, 0x90000000);
        Gui.drawRect(x, y, x + Math.round(20.0F * Math.max(0.0F, s.value)), y + 1, s.exhausted ? 0xFFC03028 : 0xFFD8D8C0);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F); // drawRect leaves its colour
        Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.icons);
    }
}
