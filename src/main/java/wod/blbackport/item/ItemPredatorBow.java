package wod.blbackport.item;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import thebetweenlands.creativetabs.BLCreativeTabs;
import thebetweenlands.items.bow.ItemWeedwoodBow;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Predator Bow (3.9.6, stage 8: reward of the Crypt Crawler crypt of the Sludge Worm Dungeon). The Betweenlands 1.7.10
 * weedwood bow (draws the same arrows, BL arrows included), but as 1.12 ItemPredatorBow: arrows fly at 1.85 / 3 of the
 * speed with +1.05 damage to make up for it, and home in: every tick an arrow in flight (moving faster than 0.1) turns 15%
 * toward the eyes of the creature that it can see within 24 blocks and 20 degrees of its heading, the one with the
 * least distance x angle (1.12 EntityPredatorArrowGuide, here a server tick list instead of the guide entity). 1.12 homes
 * only on monsters (IMob); here (0.109, author) on any creature but players, villagers and the shooter's pets, monsters
 * first (other creatures count as 4 times farther). Rare.
 */
public class ItemPredatorBow extends ItemWeedwoodBow {

    private static final ThreadLocal<EntityPlayer> SHOOTER = new ThreadLocal<EntityPlayer>();
    private static final Map<EntityArrow, Boolean> HOMING = new WeakHashMap<EntityArrow, Boolean>();

    public ItemPredatorBow() {
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".predatorBow");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":predator_bow");
        this.setCreativeTab(BLCreativeTabs.gears);
    }

    /** Safety: the BL bow reads its corrosion icons, which BL fills only for items in BLItemRegistry.ITEMS. */
    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.IIcon getIconIndex(ItemStack stack) { // getIconIndex
        try {
            return super.getIconIndex(stack);
        } catch (NullPointerException e) {
            return this.itemIcon; // itemIcon
        }
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.IIcon getIcon(ItemStack stack, int pass, EntityPlayer player, ItemStack using, int useRemaining) {
        try {
            return super.getIcon(stack, pass, player, using, useRemaining);
        } catch (NullPointerException e) {
            return this.itemIcon;
        }
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { return EnumRarity.rare; }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) { // onPlayerStoppedUsing
        SHOOTER.set(player);
        try {
            super.onPlayerStoppedUsing(stack, world, player, timeLeft);
        } finally {
            SHOOTER.remove();
        }
    }

    public static class Events {
        @SubscribeEvent
        public void onJoin(EntityJoinWorldEvent event) {
            if (event.world.isRemote || !(event.entity instanceof EntityArrow)) return;
            EntityPlayer shooter = SHOOTER.get();
            EntityArrow a = (EntityArrow) event.entity;
            if (shooter == null || a.shootingEntity != shooter) return; // shootingEntity
            double k = 1.85D / 3.0D;
            a.motionX *= k;
            a.motionY *= k;
            a.motionZ *= k;
            a.setDamage(a.getDamage() + 1.05D); // setDamage(getDamage + 1.05)
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Predator Bow arrow shot by %s", shooter.getCommandSenderName());
            synchronized (HOMING) {
                HOMING.put(a, Boolean.TRUE);
            }
        }

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            List<EntityArrow> arrows;
            synchronized (HOMING) {
                arrows = new ArrayList<EntityArrow>(HOMING.keySet());
            }
            for (EntityArrow a : arrows) {
                if (a.isDead) {
                    synchronized (HOMING) { HOMING.remove(a); }
                    continue;
                }
                home(a);
            }
        }
    }

    private static void home(EntityArrow a) {
        double mx = a.motionX, my = a.motionY, mz = a.motionZ;
        double speed = Math.sqrt(mx * mx + my * my + mz * mz);
        double dx = a.prevPosX - a.posX, dy = a.prevPosY - a.posY, dz = a.prevPosZ - a.posZ;
        if (speed <= 0.1D || dx * dx + dy * dy + dz * dz <= 0.01D || a.onGround) return;
        double hx = mx / speed, hy = my / speed, hz = mz / speed;
        EntityLivingBase best = null;
        double bestScore = Double.MAX_VALUE;
        float reach = 24.0F, maxAngle = 20.0F;
        for (Object o : a.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, a.boundingBox.expand(reach, reach, reach))) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (!e.isEntityAlive() || e instanceof EntityPlayer || e == a.shootingEntity) continue;
            if (e instanceof net.minecraft.entity.IEntityOwnable && ((net.minecraft.entity.IEntityOwnable) e).getOwner() == a.shootingEntity) continue; // own pets
            if (e instanceof net.minecraft.entity.passive.EntityVillager) continue;
            double dist = e.getDistanceToEntity(a);
            if (dist >= reach) continue;
            double tx = e.posX - a.posX, ty = e.posY + e.getEyeHeight() - a.posY, tz = e.posZ - a.posZ;
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1.0E-6) continue;
            double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (hx * tx + hy * ty + hz * tz) / tl))));
            if (angle >= maxAngle) continue;
            double score = dist * Math.max(angle, 0.01D) * (e instanceof IMob ? 1.0D : 4.0D); // monsters first (1.12: monsters only)
            if (score < bestScore && e.canEntityBeSeen(a)) { // canEntityBeSeen
                best = e;
                bestScore = score;
            }
        }
        if (best == null) return;
        if (a.getEntityData().getCompoundTag("wodblb").hasNoTags()) { // first lock: to the log
            NBTTagCompound n = new NBTTagCompound();
            n.setBoolean("Locked", true);
            a.getEntityData().setTag("wodblb", n);
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Predator Bow arrow homes in on %s", best.getCommandSenderName());
        }
        double tx = best.posX - a.posX, ty = best.posY + best.getEyeHeight() - a.posY, tz = best.posZ - a.posZ;
        double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
        double c = 0.15D;
        a.motionX = tx / tl * speed * c + mx * (1 - c);
        a.motionY = ty / tl * speed * c + my * (1 - c);
        a.motionZ = tz / tl * speed * c + mz * (1 - c);
        a.velocityChanged = true; // velocityChanged
    }
}
