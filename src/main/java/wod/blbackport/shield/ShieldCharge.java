package wod.blbackport.shield;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraftforge.client.event.FOVUpdateEvent;

/**
 * 1.12 ItemSwatShield charge for the Syrmorite shield (author: test it; the Valonite shield has no charge here).
 * While blocking (BG2, offhand) sneak to prepare; stop sneaking to charge for (clamp(prep / 20 - 0.2, 0, 1))^2 x 80
 * ticks: each tick on the ground +0.35 forward motion (client, the player moves himself), 0.15 exhaustion (server);
 * living things within 1 block and 45 degrees of the movement are rammed for 7 damage (1.12: 10) and knockback 2. While
 * charging, attacks with an attacker are blocked (ShieldEvents). 8 s cooldown after a charge (1.12 CooldownTracker).
 * Runs on both sides from the same inputs (sneaking and BG2 blocking are synced), the state is kept per side.
 */
public final class ShieldCharge {

    private static final int MAX_CHARGE = 80, COOLDOWN = 160;
    /** 1.12: 10; 7 by the author. */
    public static final float RAM_DAMAGE = 7.0F;

    private static final class State {
        boolean preparing;
        int prepTicks, running, cooldown;
        double lastX, lastZ;
    }

    private static final Map<EntityPlayer, State> STATES = new WeakHashMap<EntityPlayer, State>();

    private static State state(EntityPlayer p) {
        State s = STATES.get(p);
        if (s == null) STATES.put(p, s = new State());
        return s;
    }

    public static boolean isCharging(EntityPlayer p) {
        State s = STATES.get(p);
        return s != null && s.running > 0;
    }

    public static int chargeTime(int prepTicks) {
        float strength = MathHelper.clamp_float(prepTicks / 20.0F - 0.2F, 0.0F, 1.0F); // clamp_float
        return (int) (strength * strength * MAX_CHARGE);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer p = event.player;
        State s = state(p);
        double moveX = p.posX - s.lastX, moveZ = p.posZ - s.lastZ;
        s.lastX = p.posX;
        s.lastZ = p.posZ;
        if (s.cooldown > 0) s.cooldown--;
        ItemStack shield = ShieldEvents.blockingShield(p);
        if (ShieldEvents.perk(shield) != ItemBLShield.Perk.CHARGE) {
            if (s.running > 0) s.cooldown = COOLDOWN;
            s.preparing = false;
            s.prepTicks = s.running = 0;
            return;
        }
        if (s.preparing && s.running <= 0) s.prepTicks++;
        if (s.preparing && !p.isSneaking() && s.running <= 0) { // isSneaking
            s.running = chargeTime(s.prepTicks);
            s.prepTicks = 0;
            s.preparing = false;
        } else if (!s.preparing && p.isSneaking() && s.running <= 0 && s.cooldown <= 0) {
            s.prepTicks = 0;
            s.preparing = true;
        }
        if (s.running > 0) {
            this.chargeTick(p, shield, moveX, moveZ);
            if (--s.running <= 0) s.cooldown = COOLDOWN;
        }
    }

    private void chargeTick(EntityPlayer p, ItemStack shield, double moveX, double moveZ) {
        float yaw = p.rotationYaw * (float) Math.PI / 180.0F;
        double dirX = -MathHelper.sin(yaw), dirZ = MathHelper.cos(yaw);
        if (p.onGround && !p.isSneaking()) { // onGround
            if (p.worldObj.isRemote) {
                p.motionX += dirX * 0.35D;
                p.motionZ += dirZ * 0.35D;
            } else {
                p.addExhaustion(0.15F); // addExhaustion
            }
        }
        if (p.worldObj.isRemote) return;
        double speed = Math.sqrt(moveX * moveX + moveZ * moveZ);
        if (speed <= 0.2D) return;
        double mx = moveX / speed, mz = moveZ / speed;
        for (Object o : p.worldObj.getEntitiesWithinAABBExcludingEntity(p, p.boundingBox.expand(1.0D, 1.0D, 1.0D))) { // getEntitiesWithinAABBExcludingEntity
            if (!(o instanceof EntityLivingBase)) continue;
            EntityLivingBase target = (EntityLivingBase) o;
            if (!target.canBeCollidedWith()) continue; // canBeCollidedWith
            double tx = target.posX - p.posX, tz = target.posZ - p.posZ;
            double tl = Math.sqrt(tx * tx + tz * tz);
            if (tl < 1.0E-4D || Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, (tx * mx + tz * mz) / tl)))) >= 45.0D) continue;
            if (target.attackEntityFrom(DamageSource.causePlayerDamage(p), RAM_DAMAGE)) {
                target.knockBack(p, 2.0F, -mx, -mz); // knockBack
            }
        }
    }

    @SideOnly(Side.CLIENT)
    public static final class Fov {
        @SubscribeEvent
        public void onFov(FOVUpdateEvent event) {
            State s = STATES.get(event.entity);
            if (s == null || !s.preparing || event.entity != Minecraft.getMinecraft().thePlayer) return;
            float progress = Math.min(chargeTime(s.prepTicks) / (float) MAX_CHARGE, 1.0F);
            event.newfov *= 1.0F - progress * 0.25F;
        }
    }
}
