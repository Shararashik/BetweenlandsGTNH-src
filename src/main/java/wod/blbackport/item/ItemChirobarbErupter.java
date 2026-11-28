package wod.blbackport.item;

import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityChiromawBarb;

/**
 * Port of the 1.12 ItemChirobarbErupter (the plain one; the electric variant needs the 1.12 shock arrows): right click
 * starts a spin of 24 barbs (one every tick, 30 degrees apart, two circles; damage 6, velocity 1.1), each aimed at the
 * nearest hostile mob within 15 degrees of its direction (12 blocks around, 2 blocks of height; a mob is aimed at once
 * per 3 s). 64 uses, 3 s cooldown (1.12 cooldown tracker, here kept in the stack NBT), epic.
 */
public class ItemChirobarbErupter extends Item {

    public ItemChirobarbErupter() {
        this.maxStackSize = 1;
        this.setMaxDamage(64);
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".chirobarbErupter");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":chirobarb_erupter");
        this.setCreativeTab(BLCreativeTabs.specials);
        this.setFull3D();
    }

    private static NBTTagCompound tag(ItemStack stack) {
        if (stack.stackTagCompound == null) stack.stackTagCompound = new NBTTagCompound(); // stackTagCompound
        return stack.stackTagCompound;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity entity, int slot, boolean held) { // onUpdate
        if (world.isRemote) return;
        NBTTagCompound nbt = tag(stack);
        if (nbt.getInteger("cooldown") > 0) nbt.setInteger("cooldown", nbt.getInteger("cooldown") - 1);
        if (!nbt.getBoolean("shooting") || !(entity instanceof EntityLivingBase)) return;
        int rotation = nbt.getInteger("rotation") + 30;
        nbt.setInteger("rotation", rotation);
        if (rotation > 720) {
            nbt.setInteger("rotation", 0);
            nbt.setBoolean("shooting", false);
            return;
        }
        EntityLivingBase shooter = (EntityLivingBase) entity;
        EntityChiromawBarb barb = new EntityChiromawBarb(world, shooter);
        barb.setDamage(6); // setDamage
        double angle = Math.toRadians(entity.rotationYaw + rotation - 30F);
        double dx = -Math.sin(angle), dz = Math.cos(angle);
        barb.setPosition(entity.posX + dx * 1.5D, entity.boundingBox.minY + entity.height * 0.75D, entity.posZ + dz * 1.5D);
        List<?> nearby = world.getEntitiesWithinAABBExcludingEntity(entity, entity.boundingBox.copy().expand(12, 0, 12));
        Entity closest = null;
        double closestAngle = 0, closestDst = Double.MAX_VALUE;
        double ex = entity.posX, ey = entity.boundingBox.minY + (entity instanceof EntityPlayer ? 1.62D : entity.getEyeHeight()), ez = entity.posZ;
        String key = "thebetweenlands.chirobarb_erupter.lastTargetted";
        for (Object o : nearby) {
            Entity e = (Entity) o;
            if (!(e instanceof EntityLivingBase) || !(e instanceof IMob)) continue;
            if (Math.abs(e.getEntityData().getInteger(key) - e.ticksExisted) < 60 && e.getEntityData().hasKey(key)) continue;
            double px = e.posX, py = e.boundingBox.minY + e.height / 2, pz = e.posZ;
            double diffX = px - ex, diffY = py - ey, diffZ = pz - ez;
            double dstSq = diffX * diffX + diffY * diffY + diffZ * diffZ;
            double hl = Math.sqrt(diffX * diffX + diffZ * diffZ);
            if (hl < 1.0E-4) continue;
            double angleDiff = Math.acos(Math.max(-1, Math.min(1, (diffX / hl) * dx + (diffZ / hl) * dz)));
            if (dstSq < closestDst && Math.abs(diffY) < 2 && angleDiff <= Math.toRadians(15.0)) {
                closest = e;
                closestDst = dstSq;
                double tx = px - barb.posX, tz = pz - barb.posZ;
                closestAngle = Math.toDegrees(Math.atan2(tz, tx)) - 90;
            }
        }
        float velocity = 1.1F;
        if (closest != null) {
            closest.getEntityData().setInteger(key, closest.ticksExisted);
            barb.shoot(entity, 0F, (float) closestAngle, 1.5F, velocity, 0F);
        } else {
            barb.shoot(entity, 0F, entity.rotationYaw + rotation - 30F, 1.5F, velocity, 0F);
        }
        world.playSoundAtEntity(entity, WoDBetweenlandsBackport.MODID + ":chiromawMatriarch.barbFire", 0.25F, 1F + (itemRand.nextFloat() - itemRand.nextFloat()) * 0.8F);
        world.spawnEntityInWorld(barb);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) { // onItemRightClick
        NBTTagCompound nbt = tag(stack);
        if (nbt.getInteger("cooldown") > 0 || nbt.getBoolean("shooting")) return stack;
        if (!world.isRemote) {
            stack.damageItem(1, player); // damageItem
            nbt.setInteger("cooldown", 60);
            nbt.setBoolean("shooting", true);
            nbt.setInteger("rotation", 0);
            world.playSoundAtEntity(player, WoDBetweenlandsBackport.MODID + ":chirobarbErupter", 1F, 1F + (itemRand.nextFloat() - itemRand.nextFloat()) * 0.8F);
        }
        player.swingItem(); // swingItem
        return stack;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) { // getRarity
        return EnumRarity.epic;
    }

    @Override
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) { // addInformation
        list.add(net.minecraft.util.StatCollector.translateToLocal("tooltip.wodblbackport.chirobarbErupter.usage"));
    }
}
