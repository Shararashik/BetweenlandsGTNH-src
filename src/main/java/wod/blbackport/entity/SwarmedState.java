package wod.blbackport.entity;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;

/**
 * Port of the 1.12 SwarmedCapability ("swarmed" state of a player). Swarms within 3.25 blocks raise the strength;
 * water or fire clears it; swinging, jumping, sneaking or shaking the view lower it; below 0.1 it decays, above it the
 * player takes the swarm's attack damage (bypasses armor) every 15..90 ticks. 1.12 keeps it in a synced capability;
 * the submod has no network channel, so the same state is computed on both sides from the same inputs: the server one
 * deals the damage, the client one (local player) drives the screen crawlers and the attack sound (client/SwarmOverlay).
 * Not saved (decays within seconds anyway).
 */
public final class SwarmedState {

    private static final Map<EntityPlayer, SwarmedState> SERVER = new WeakHashMap<EntityPlayer, SwarmedState>();
    private static final Map<EntityPlayer, SwarmedState> CLIENT = new WeakHashMap<EntityPlayer, SwarmedState>();

    /** 1.12 new DamageSource("bl.swarm").setDamageBypassesArmor() (protected in 1.7.10, hence the subclass). */
    public static final DamageSource SWARM_DAMAGE = new SwarmDamage();

    private static final class SwarmDamage extends DamageSource {
        SwarmDamage() {
            super("bl.swarm");
            this.setDamageBypassesArmor(); // setDamageBypassesArmor
        }
    }

    public float strength;
    public int hurtTimer, damageTimer;
    public float damage;
    private float lastYaw, lastPitch, lastYawDelta, lastPitchDelta;

    public static SwarmedState get(EntityPlayer player) {
        Map<EntityPlayer, SwarmedState> map = player.worldObj.isRemote ? CLIENT : SERVER;
        synchronized (map) {
            SwarmedState s = map.get(player);
            if (s == null) {
                s = new SwarmedState();
                map.put(player, s);
            }
            return s;
        }
    }

    public void setStrength(float s) {
        this.strength = MathHelper.clamp_float(s, 0, 1);
    }

    /** 1.12 SwarmedCapability.onPlayerTick (server there; here both sides, damage only on the server). */
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EntityPlayer player = event.player;
        boolean client = player.worldObj.isRemote;
        if (client && !wod.blbackport.WoDBetweenlandsBackport.proxy.isLocalPlayer(player)) return; // only the local player on the client
        SwarmedState cap = get(player);
        if (cap.hurtTimer > 0) cap.hurtTimer--;
        if (cap.strength > 0) {
            if (player.isInsideOfMaterial(Material.water) || player.isBurning()) { // isInsideOfMaterial(water), isBurning
                cap.setStrength(0);
            } else if (player.isSwingInProgress || (player.posY - player.prevPosY) > 0.1f || player.isSneaking()) { // isSwingInProgress, rising, isSneaking
                cap.setStrength(cap.strength - 0.01f);
                cap.hurtTimer = 5;
                if (!client) player.setSneaking(false); // setSneaking(false)
            }
            float dYaw = MathHelper.wrapAngleTo180_float(player.rotationYaw - cap.lastYaw);
            float dPitch = MathHelper.wrapAngleTo180_float(player.rotationPitch - cap.lastPitch);
            float ddYaw = MathHelper.wrapAngleTo180_float(dYaw - cap.lastYawDelta);
            float ddPitch = MathHelper.wrapAngleTo180_float(dPitch - cap.lastPitchDelta);
            float ddRot = MathHelper.sqrt_float(ddYaw * ddYaw + ddPitch * ddPitch);
            if (ddRot > 30) cap.setStrength(cap.strength - (ddRot - 30) * 0.001f);
            cap.lastYaw = player.rotationYaw;
            cap.lastPitch = player.rotationPitch;
            cap.lastYawDelta = dYaw;
            cap.lastPitchDelta = dPitch;
        }
        if (cap.strength < 0.1f) {
            cap.setStrength(cap.strength - 0.0005f);
        } else {
            cap.damageTimer++;
            if (cap.damageTimer > 15 + (1.0f - cap.strength) * 75) {
                cap.damageTimer = 0;
                if (!client) player.attackEntityFrom(SWARM_DAMAGE, cap.damage);
            }
        }
    }
}
