package wod.blbackport.shield;

import cpw.mods.fml.common.FMLLog;
import java.lang.reflect.Method;
import mods.battlegear2.api.core.IInventoryPlayerBattle;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

/**
 * The offhand item with either Battlegear 2: the original keeps it in its own inventory (IInventoryPlayerBattle), the
 * fork for Backhand (GTNewHorizons/Battlegear2-for-Backhand) removed that interface and uses the slot of Backhand.
 * Backhand is called by reflection, so it is not needed to build. Only for code that runs with Battlegear 2 loaded.
 */
final class Offhand {

    private static final boolean BATTLEGEAR_INVENTORY = exists("mods.battlegear2.api.core.IInventoryPlayerBattle");
    private static final Method BACKHAND_GET = BATTLEGEAR_INVENTORY ? null : backhand("getOffhandItem", EntityPlayer.class);
    private static final Method BACKHAND_SET = BATTLEGEAR_INVENTORY ? null : backhand("setPlayerOffhandItem", EntityPlayer.class, ItemStack.class);

    private Offhand() {}

    /** The offhand item, or null. */
    static ItemStack get(EntityPlayer player) {
        if (BATTLEGEAR_INVENTORY) return Battlegear.get(player.inventory);
        return (ItemStack) call(BACKHAND_GET, player);
    }

    /** Empties the offhand slot. */
    static void clear(EntityPlayer player) {
        if (BATTLEGEAR_INVENTORY) Battlegear.clear(player.inventory);
        else call(BACKHAND_SET, player, null);
    }

    private static boolean exists(String name) {
        try {
            Class.forName(name, false, Offhand.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static Method backhand(String name, Class<?>... params) {
        try {
            return Class.forName("xonin.backhand.api.core.BackhandUtils").getMethod(name, params);
        } catch (Exception e) {
            FMLLog.warning("[WoDBLBackport] No offhand access (%s), the shield perks are off: %s", name, e);
            return null;
        }
    }

    private static Object call(Method method, Object... args) {
        if (method == null) return null;
        try {
            return method.invoke(null, args);
        } catch (Exception e) {
            throw new RuntimeException("Backhand " + method.getName() + " failed", e);
        }
    }

    /** Separate class: it must not be loaded when IInventoryPlayerBattle does not exist. */
    private static final class Battlegear {

        static ItemStack get(InventoryPlayer inv) {
            return inv instanceof IInventoryPlayerBattle ? ((IInventoryPlayerBattle) inv).battlegear2$getCurrentOffhandWeapon() : null;
        }

        static void clear(InventoryPlayer inv) {
            if (inv instanceof IInventoryPlayerBattle) {
                ((IInventoryPlayerBattle) inv).battlegear2$setInventorySlotContents(inv.currentItem + IInventoryPlayerBattle.WEAPON_SETS, null, true);
            }
        }
    }
}
