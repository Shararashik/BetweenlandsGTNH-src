package wod.blbackport.block;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;

/**
 * Climbing the mud bricks with rungs. 1.7.10 checks ladders only at the block the entity's feet are in, and this block
 * is (almost) a full cube, so the entity never stands inside it. Here a living entity whose feet or head block has a
 * climbable brick right beside it, with the rung side facing the entity and the entity touching it, climbs like on a
 * ladder: no fall damage, slow descent (none while sneaking), up when pushing against it. Runs on both sides (the player
 * moves client side).
 */
public class ClimbableBricksEvents {

    private static final int[][] OFF = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}}; // rung side S 0, W 1, N 2, E 3

    private static boolean nearClimbable(EntityLivingBase e) {
        World w = e.worldObj;
        int ex = MathHelper.floor_double(e.posX), ez = MathHelper.floor_double(e.posZ);
        int ey = MathHelper.floor_double(e.boundingBox.minY);
        double reach = e.width / 2.0D + 0.12D;
        for (int dy = 0; dy <= 1; dy++) {
            for (int f = 0; f < 4; f++) {
                // the brick is on the opposite side of the entity from its rung side
                int bx = ex - OFF[f][0], bz = ez - OFF[f][1], by = ey + dy;
                if (w.getBlock(bx, by, bz) != DungeonModelBlocks.mudBricksClimbable) continue;
                if ((w.getBlockMetadata(bx, by, bz) & 3) != f) continue;
                // distance from the entity centre to the rung face of the brick
                double d;
                switch (f) {
                    case 0: d = e.posZ - (bz + 1); break;
                    case 1: d = bx - e.posX; break;
                    case 2: d = bz - e.posZ; break;
                    default: d = e.posX - (bx + 1); break;
                }
                if (d <= reach) return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase e = event.entityLiving;
        if (DungeonModelBlocks.mudBricksClimbable == null || !nearClimbable(e)) return;
        e.fallDistance = 0.0F; // fallDistance
        if (e.motionY < -0.15D) e.motionY = -0.15D;
        if (e instanceof EntityPlayer && e.isSneaking() && e.motionY < 0.0D) e.motionY = 0.0D; // sneaking holds
        if (e.isCollidedHorizontally) e.motionY = 0.2D; // isCollidedHorizontally: climb
    }
}
