package wod.blbackport.compat;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.config.Configuration;

/**
 * Ring of Mire Walking and the More Fun Quicksand Mod (moved here from WoDCompat 1.59..1.64 in 0.128; author: keep it in
 * the submod with a check that MFQM is installed: the mixin is only added with MFQM, see LateMixinLoader). The MFQM
 * sinking blocks (quicksand, mud, mire, morass, moor, wet peat, sinking clay, soft gravel, soft snow, larvae, dense web,
 * honey, corrupted sand, swallowing flesh, wax and others) hold and pull down an entity in their
 * onEntityCollidedWithBlock. 1.60 (author: the ring must be the strongest aid; in 1.59 spamming jump did nothing): for a
 * player wearing the ring with power that handler does not run at all (MixinMfqmMireRing), and carry() lifts him to the
 * top of the sinking mass (0.15 a tick while his feet are more than 0.2 below its surface), where he stands (no falling,
 * on ground, so he can walk and jump), slowed to 90% once a tick. Stronger than the MFQM wading boots and life jacket.
 * The server uses one point of ring power every second while the player is in such a block.
 */
public final class MfqmMireRing {

    private static final String MFQM_BLOCKS = "MoreFunQuicksandMod.main.blocks.";
    private static boolean on;
    private static final java.util.Map<EntityPlayer, Integer> SLOWED = new java.util.WeakHashMap<EntityPlayer, Integer>();

    private MfqmMireRing() {}

    public static void init(Configuration config) {
        on = config.getBoolean("MFQM Mire Walking Ring", "general", true,
                "The Ring of Mire Walking helps out of the More Fun Quicksand Mod sinking blocks (only with that mod installed).");
        if (!on || !cpw.mods.fml.common.Loader.isModLoaded("MFQM")) { on = false; return; }
        FMLCommonHandler.instance().bus().register(new MfqmMireRing());
    }

    public static boolean worn(EntityPlayer p) {
        return wod.blbackport.item.ItemMireWalkingRing.isWorn(p);
    }

    private static boolean isMfqm(Block b) {
        return b != null && b.getClass().getName().startsWith(MFQM_BLOCKS);
    }

    /** From MixinMfqmMireRing: true = the ring handled the contact, the MFQM handler is skipped. */
    public static boolean carry(net.minecraft.world.World w, int x, int y, int z, Entity e) {
        if (!on) return false;
        Object o = e;
        if (!(o instanceof EntityPlayer)) return false;
        EntityPlayer p = (EntityPlayer) o;
        if (p.capabilities.isCreativeMode || !worn(p)) return false;
        int top = y;
        while (top < y + 8 && isMfqm(w.getBlock(x, top + 1, z))) top++;
        double surface = top + 1, feet = p.boundingBox.minY;
        if (feet < surface - 0.2D) {
            if (p.motionY < 0.15D) p.motionY = 0.15D;
        } else if (p.motionY < 0) {
            p.motionY = 0;
            p.onGround = true; // onGround: can jump
        }
        p.fallDistance = 0; // fallDistance
        Integer last = SLOWED.get(p);
        if (last == null || last != p.ticksExisted) {
            SLOWED.put(p, p.ticksExisted);
            p.motionX *= 0.9D;
            p.motionZ *= 0.9D;
        }
        return true;
    }

    /** Some MFQM block in the player's box. */
    private static boolean inMfqm(EntityPlayer p) {
        AxisAlignedBB bb = p.boundingBox;
        int x0 = (int) Math.floor(bb.minX + 0.001), x1 = (int) Math.floor(bb.maxX - 0.001);
        int y0 = (int) Math.floor(bb.minY - 0.01), y1 = (int) Math.floor(bb.maxY - 0.001);
        int z0 = (int) Math.floor(bb.minZ + 0.001), z1 = (int) Math.floor(bb.maxZ - 0.001);
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    Block b = p.worldObj.getBlock(x, y, z);
                    if (b.getClass().getName().startsWith(MFQM_BLOCKS)) return true;
                }
        return false;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer p = event.player;
        if (p.capabilities.isCreativeMode) return; // creative
        if (event.side == Side.SERVER) {
            if (p.ticksExisted % 20 == 0 && inMfqm(p) && worn(p)) {
                wod.blbackport.item.ItemMireWalkingRing.drain(p);
            }
            return;
        }
    }
}
