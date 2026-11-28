package wod.blbackport.item;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.EntityBetweenstonePebble;

/**
 * Port of the 1.12 ItemSimpleSlingshot: drawn like a bow (pull up to 1 s), shoots a betweenstone pebble (ammo: the
 * submod's betweenstone pebble item, from the inventory; creative or Infinity need none) at 3 x strength, critical at
 * full pull; Power/Punch/Flame/Infinity work as on a bow if the slingshot has them. 64 uses. Corrosion of 1.12 is not
 * ported (BL 1.7.10 has none). Recipe 1.12: rope _ rope / _ stick _.
 */
public class ItemSimpleSlingshot extends Item {

    public ItemSimpleSlingshot() {
        this.maxStackSize = 1; // maxStackSize
        this.setMaxDamage(64); // setMaxDamage
        this.setUnlocalizedName(WoDBetweenlandsBackport.MODID + ".simpleSlingshot");
        this.setTextureName(WoDBetweenlandsBackport.MODID + ":simple_slingshot");
        this.setCreativeTab(BLCreativeTabs.gears);
        this.setFull3D(); // setFull3D
    }

    private static boolean isAmmo(ItemStack s) {
        return s != null && s.getItem() == WoDBetweenlandsBackport.betweenstonePebble;
    }

    private static int findAmmo(EntityPlayer player) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) if (isAmmo(player.inventory.getStackInSlot(i))) return i;
        return -1;
    }

    public static float getAmmoVelocity(int charge) {
        float s = charge / 20.0F;
        s = (s * s + s * 2.0F) / 3.0F * 1.15F;
        return Math.min(s, 1.0F);
    }

    @Override
    public void onPlayerStoppedUsing(ItemStack stack, World world, EntityPlayer player, int timeLeft) { // onPlayerStoppedUsing
        boolean infinite = player.capabilities.isCreativeMode || EnchantmentHelper.getEnchantmentLevel(Enchantment.infinity.effectId, stack) > 0;
        int slot = findAmmo(player);
        if (slot < 0 && !infinite) return;
        int used = this.getMaxItemUseDuration(stack) - timeLeft;
        float strength = getAmmoVelocity(used);
        if (strength < 0.1F) return;
        if (!world.isRemote) {
            EntityBetweenstonePebble pebble = new EntityBetweenstonePebble(world, player);
            pebble.shoot(player, player.rotationPitch, player.rotationYaw, strength * 3.0F, 1.0F);
            if (strength == 1.0F) pebble.setIsCritical(true);
            int power = EnchantmentHelper.getEnchantmentLevel(Enchantment.power.effectId, stack);
            if (power > 0) pebble.setDamage(pebble.getDamage() + power * 0.5D + 0.5D);
            int punch = EnchantmentHelper.getEnchantmentLevel(Enchantment.punch.effectId, stack);
            if (punch > 0) pebble.setKnockbackStrength(punch);
            if (EnchantmentHelper.getEnchantmentLevel(Enchantment.flame.effectId, stack) > 0) pebble.setFire(100);
            stack.damageItem(1, player); // damageItem
            world.spawnEntityInWorld(pebble);
        }
        world.playSoundAtEntity(player, WoDBetweenlandsBackport.MODID + ":slingshot.shoot", 1.0F, 1.0F / (itemRand.nextFloat() * 0.4F + 1.2F) + strength * 0.5F);
        if (!infinite && slot >= 0) player.inventory.decrStackSize(slot, 1); // decrStackSize
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) { // getMaxItemUseDuration
        return 72000;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) { // getItemUseAction
        return EnumAction.bow;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) { // onItemRightClick
        if (player.capabilities.isCreativeMode || findAmmo(player) >= 0) {
            player.setItemInUse(stack, this.getMaxItemUseDuration(stack)); // setItemInUse
        }
        return stack;
    }

    @Override
    public int getItemEnchantability() { // getItemEnchantability
        return 1;
    }
}
