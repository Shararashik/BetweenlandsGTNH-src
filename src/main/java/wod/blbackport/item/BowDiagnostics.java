package wod.blbackport.item;

import cpw.mods.fml.common.FMLLog;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.ArrowLooseEvent;
import net.minecraftforge.event.entity.player.ArrowNockEvent;
import thebetweenlands.entities.projectiles.EntityBLArrow;
import thebetweenlands.items.bow.ItemBLArrow;
import thebetweenlands.items.bow.ItemWeedwoodBow;
import thebetweenlands.utils.CorrodibleItemHelper;

/**
 * 0.109, temporary: the Betweenlands bows (weedwood, Predator) do not shoot in survival for the author, in creative they
 * do, and no handler in the pack visibly cancels them. Every step of a shot with a BL bow is written to the log
 * ("[WoDBLBackport] Bow ..."): the nock and loose events before (HIGHEST) and after (LOWEST, also when cancelled) all
 * other handlers, the charge, corrosion and the BL arrows found, and whether the BL arrow joins the world.
 */
public class BowDiagnostics {

    private static boolean isBLBow(ItemStack s) {
        return s != null && s.getItem() instanceof ItemWeedwoodBow;
    }

    private static String side(EntityPlayer p) {
        return p.worldObj.isRemote ? "client" : "server";
    }

    private static String arrows(EntityPlayer p) {
        StringBuilder b = new StringBuilder();
        ItemStack[] inv = p.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) {
            if (inv[i] != null && inv[i].getItem() instanceof ItemBLArrow) b.append(i).append(':').append(inv[i].getDisplayName()).append('x').append(inv[i].stackSize).append(' ');
        }
        return b.length() == 0 ? "none" : b.toString().trim();
    }

    private static final ThreadLocal<Boolean> REPLAY = new ThreadLocal<Boolean>();
    private static java.lang.reflect.Field busId;

    /**
     * Who cancels the nock: the listeners of the event are run once more, one by one, on a fresh copy of the event,
     * and the first one after which it is cancelled is written to the log. The item in use is put back afterwards.
     */
    private static void findCanceller(ArrowNockEvent e) {
        if (REPLAY.get() != null) return;
        REPLAY.set(Boolean.TRUE);
        EntityPlayer p = e.entityPlayer;
        ItemStack inUse = p.getItemInUse();
        try {
            if (busId == null) {
                busId = cpw.mods.fml.common.eventhandler.EventBus.class.getDeclaredField("busID");
                busId.setAccessible(true);
            }
            int id = busId.getInt(net.minecraftforge.common.MinecraftForge.EVENT_BUS);
            cpw.mods.fml.common.eventhandler.IEventListener[] all = e.getListenerList().getListeners(id);
            ArrowNockEvent copy = new ArrowNockEvent(p, e.result);
            StringBuilder names = new StringBuilder();
            String canceller = null;
            for (cpw.mods.fml.common.eventhandler.IEventListener l : all) {
                if (l instanceof EventPriority) continue;
                String n = l.toString();
                names.append("\n    ").append(n);
                if (n.contains("BowDiagnostics")) continue;
                boolean before = copy.isCanceled();
                try {
                    l.invoke(copy);
                } catch (Throwable t) {
                    names.append(" (threw ").append(t).append(')');
                }
                if (!before && copy.isCanceled() && canceller == null) canceller = n;
            }
            FMLLog.info("[WoDBLBackport] Bow nock (%s): cancelled by %s; listeners:%s", side(p), canceller == null ? "nobody on replay" : canceller, names);
        } catch (Throwable t) {
            FMLLog.info("[WoDBLBackport] Bow nock replay failed: %s", t);
        } finally {
            if (p.getItemInUse() != inUse && inUse == null) p.clearItemInUse(); // clearItemInUse: undo what the replay set
            REPLAY.remove();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void nockFirst(ArrowNockEvent e) {
        if (REPLAY.get() != null || !isBLBow(e.result)) return;
        FMLLog.info("[WoDBLBackport] Bow nock (%s, before handlers): %s, creative %s, BL arrows: %s, item in use %s",
                side(e.entityPlayer), e.result.getDisplayName(), e.entityPlayer.capabilities.isCreativeMode, arrows(e.entityPlayer), e.entityPlayer.getItemInUse());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void nockLast(ArrowNockEvent e) {
        if (REPLAY.get() != null || !isBLBow(e.result)) return;
        FMLLog.info("[WoDBLBackport] Bow nock (%s, after handlers): cancelled %s, result %s, item in use %s", side(e.entityPlayer), e.isCanceled(),
                e.result == null ? "null" : e.result.getDisplayName(), e.entityPlayer.getItemInUse());
        if (e.isCanceled() && e.entityPlayer.getItemInUse() == null) findCanceller(e);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void looseFirst(ArrowLooseEvent e) {
        if (!isBLBow(e.bow)) return;
        FMLLog.info("[WoDBLBackport] Bow loose (%s, before handlers): %s, charge %d, corrosion modifier %.2f, creative %s, BL arrows: %s",
                side(e.entityPlayer), e.bow.getDisplayName(), e.charge, CorrodibleItemHelper.getModifier(e.bow), e.entityPlayer.capabilities.isCreativeMode, arrows(e.entityPlayer));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void looseLast(ArrowLooseEvent e) {
        if (!isBLBow(e.bow)) return;
        float f = Math.min(e.charge, 10) / 10.0F;
        f = (f * f + f * 2.0F) / 2.0F * CorrodibleItemHelper.getModifier(e.bow) * 1.15F;
        FMLLog.info("[WoDBLBackport] Bow loose (%s, after handlers): cancelled %s, charge %d, BL power %.2f (no shot under 0.10)",
                side(e.entityPlayer), e.isCanceled(), e.charge, f);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void join(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !(e.entity instanceof EntityBLArrow)) return;
        EntityBLArrow a = (EntityBLArrow) e.entity;
        if (a.ticksExisted > 0) return; // loaded with a chunk, not shot
        FMLLog.info("[WoDBLBackport] Bow arrow joins the world: %s at %.1f %.1f %.1f, shooter %s, cancelled %s",
                a.getArrowType(), a.posX, a.posY, a.posZ, a.shootingEntity == null ? "none" : a.shootingEntity.getCommandSenderName(), e.isCanceled());
    }
}
