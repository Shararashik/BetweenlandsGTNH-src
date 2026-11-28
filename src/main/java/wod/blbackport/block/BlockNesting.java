package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.blocks.plants.BlockWeedWoodBush;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Port of the 1.12 BlockNesting (nesting block of sticks / of bones in chiromaw matriarch nests): a weedwood bush (the
 * 1.7.10 bush renderer and its connections) drawn with thorny leaves and weedwood sticks or slimy bones, pricks (1 damage,
 * like a cactus) living entities that are not Betweenlands mobs unless they have the Toughskin elixir. Drops the stick or
 * the bone; not shearable or harvestable with the sickle like the bush.
 */
public class BlockNesting extends BlockWeedWoodBush {

    private final boolean bones;

    public BlockNesting(boolean bones) {
        this.bones = bones;
        this.setBlockName(WoDBetweenlandsBackport.MODID + (bones ? ".nestingBlockBones" : ".nestingBlockSticks"));
    }

    private ItemStack drop() {
        return ItemGeneric.createStack(bones ? ItemGeneric.EnumItemGeneric.SLIMY_BONE : ItemGeneric.EnumItemGeneric.WEEDWOOD_STICK, 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        this.iconFancy = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":nest/thorns");
        this.iconFast = this.iconFancy;
        this.iconStick = reg.registerIcon(WoDBetweenlandsBackport.MODID + (bones ? ":nest/slimy_bone" : ":nest/weedwood_stick"));
        this.blockIcon = this.iconFancy; // blockIcon (breaking particles, item)
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) { // getItemDropped
        return this.drop().getItem();
    }

    @Override
    public int damageDropped(int meta) { // damageDropped
        return this.drop().getItemDamage();
    }

    @Override
    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(this);
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) { // onEntityCollidedWithBlock
        if (!world.isRemote && !(entity instanceof IEntityBL) && entity instanceof EntityLivingBase
                && !ElixirEffectRegistry.EFFECT_TOUGHSKIN.isActive((EntityLivingBase) entity)) {
            entity.attackEntityFrom(DamageSource.cactus, 1.0F); // cactus
        }
    }

    @Override
    public boolean isSyrmoriteShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public ItemStack getSyrmoriteShearableSpecialDrops(Block block, int x, int y, int z, int meta) {
        return null;
    }

    @Override
    public boolean isHarvestable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public ArrayList<ItemStack> getHarvestableDrops(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        return new ArrayList<ItemStack>();
    }
}
