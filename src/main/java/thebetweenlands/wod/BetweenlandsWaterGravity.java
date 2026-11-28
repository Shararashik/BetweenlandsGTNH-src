package thebetweenlands.wod;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import thebetweenlands.blocks.terrain.BlockSwampWater;

/**
 * WoD: from WoDCompat (BetweenlandsWater). Client only. AquaAcrobatics replaces the water movement of the player with
 * the one from 1.13: gravity 0.005 instead of 0.02, none at all while sprinting. In Betweenlands water the difference is
 * added back, so the player sinks as in the original mod. Registered only when AquaAcrobatics is loaded.
 */
public final class BetweenlandsWaterGravity {
    private static final double VANILLA_GRAVITY = 0.02D;
    private static final double AQUA_GRAVITY = 0.005D;

    public static boolean shouldRegister(boolean enabled) {
        return enabled && Loader.isModLoaded("aquaacrobatics");
    }

    private static boolean isSwampWater(EntityPlayer player, double y) {
        int x = MathHelper.floor_double(player.posX);
        int z = MathHelper.floor_double(player.posZ);
        return player.worldObj.getBlock(x, MathHelper.floor_double(y), z) instanceof BlockSwampWater;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != Side.CLIENT) return;
        EntityPlayer player = event.player;
        if (player != Minecraft.getMinecraft().thePlayer || !player.isInWater() || player.isRiding() || player.capabilities.isFlying) return;
        if (isSwampWater(player, player.boundingBox.minY + 0.1D) || isSwampWater(player, player.posY)) {
            player.motionY -= player.isSprinting() ? VANILLA_GRAVITY : VANILLA_GRAVITY - AQUA_GRAVITY;
        }
    }
}
