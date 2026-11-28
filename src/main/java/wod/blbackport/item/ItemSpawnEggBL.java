package wod.blbackport.item;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Facing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/**
 * Spawn eggs of this mod (meta = egg id), same behaviour as the Betweenlands 1.7.10 ItemSpawnEggs: vanilla egg icons
 * coloured per mob, spawning on a block or into water. Being our own item, it shows up under this mod in NEI and WAILA.
 * Name: item.wodblbackport.spawnEgg.name with %s = entity.wodblbackport.<name>.name.
 */
public class ItemSpawnEggBL extends ItemMonsterPlacer {

    private static final Map<Integer, Egg> EGGS = new LinkedHashMap<Integer, Egg>();

    private static final class Egg {
        final String name;
        final Class<? extends EntityLiving> entity;
        final int primary;
        final int secondary;

        Egg(String name, Class<? extends EntityLiving> entity, int primary, int secondary) {
            this.name = name;
            this.entity = entity;
            this.primary = primary;
            this.secondary = secondary;
        }
    }

    public static void register(int id, Class<? extends EntityLiving> entity, String name, int primary, int secondary) {
        EGGS.put(id, new Egg(name, entity, primary, secondary));
    }

    public ItemSpawnEggBL() {
        this.setHasSubtypes(true); // setHasSubtypes
        this.setCreativeTab(CreativeTabs.tabMisc); // misc tab, like the vanilla and Betweenlands eggs
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) { // getItemStackDisplayName
        String s = StatCollector.translateToLocal(this.getUnlocalizedName() + ".name").trim(); // getUnlocalizedName
        Egg egg = EGGS.get(stack.getItemDamage());
        String mob = egg == null ? "" : StatCollector.translateToLocal("entity.wodblbackport." + egg.name + ".name");
        return String.format(s, mob);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
            float hitX, float hitY, float hitZ) { // onItemUse
        if (world.isRemote) return true;
        Block block = world.getBlock(x, y, z);
        x += Facing.offsetsXForSide[side];
        y += Facing.offsetsYForSide[side];
        z += Facing.offsetsZForSide[side];
        double offsetY = side == 1 && block != null && block.getRenderType() == 11 ? 0.5D : 0.0D; // fence render type
        if (spawn(world, stack, x + 0.5D, y + offsetY, z + 0.5D) != null && !player.capabilities.isCreativeMode) {
            --stack.stackSize;
        }
        return true;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) { // onItemRightClick
        if (world.isRemote) return stack;
        MovingObjectPosition mop = this.getMovingObjectPositionFromPlayer(world, player, true); // getMovingObjectPositionFromPlayer
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            int x = mop.blockX, y = mop.blockY, z = mop.blockZ;
            if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, mop.sideHit, stack)) return stack;
            if (world.getBlock(x, y, z).getMaterial() == Material.water // water
                    && spawn(world, stack, x, y, z) != null && !player.capabilities.isCreativeMode) {
                --stack.stackSize;
            }
        }
        return stack;
    }

    private static EntityLiving spawn(World world, ItemStack stack, double x, double y, double z) {
        Egg egg = EGGS.get(stack.getItemDamage());
        if (egg == null) return null;
        EntityLiving entity;
        try {
            entity = egg.entity.getConstructor(World.class).newInstance(world);
        } catch (ReflectiveOperationException e) {
            e.printStackTrace();
            return null;
        }
        entity.setLocationAndAngles(x, y, z, MathHelper.wrapAngleTo180_float(world.rand.nextFloat() * 360.0F), 0.0F);
        entity.rotationYawHead = entity.rotationYaw; // rotationYawHead
        entity.renderYawOffset = entity.rotationYaw; // renderYawOffset
        entity.onSpawnWithEgg(null); // onSpawnWithEgg
        if (entity instanceof wod.blbackport.entity.ISpawnLogged) ((wod.blbackport.entity.ISpawnLogged) entity).markFromEgg();
        world.spawnEntityInWorld(entity);
        entity.playLivingSound(); // playLivingSound
        if (stack.hasDisplayName()) entity.setCustomNameTag(stack.getDisplayName()); // custom name from a renamed egg
        return entity;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getColorFromItemStack(ItemStack stack, int pass) { // getColorFromItemStack
        Egg egg = EGGS.get(stack.getItemDamage());
        return egg == null ? 0xFFFFFF : pass == 0 ? egg.primary : egg.secondary;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void getSubItems(Item item, CreativeTabs tab, List list) { // getSubItems
        for (Integer id : EGGS.keySet()) list.add(new ItemStack(item, 1, id));
    }
}
