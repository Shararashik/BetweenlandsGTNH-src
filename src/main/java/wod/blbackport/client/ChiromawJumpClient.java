package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import wod.blbackport.entity.EntityChiromawTame;

/**
 * 1.12 EntityChiromawTame.onInputUpdate: the jump key pressed (not held) in the air with a tame chiromaw on the head
 * makes the second jump. 1.7.10 has no InputUpdateEvent, so a client tick watches the key.
 */
@SideOnly(Side.CLIENT)
public class ChiromawJumpClient {

    private boolean wasDown;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.currentScreen != null) { // no player or a screen open
            this.wasDown = false;
            return;
        }
        boolean down = mc.gameSettings.keyBindJump.getIsKeyPressed(); // keyBindJump.getIsKeyPressed
        if (down && !this.wasDown && !p.onGround && p.riddenByEntity instanceof EntityChiromawTame) {
            ((EntityChiromawTame) p.riddenByEntity).performDoubleJump(p);
        }
        this.wasDown = down;
    }
}
