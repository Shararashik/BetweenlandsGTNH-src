package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.client.particle.BLParticle;
import thebetweenlands.creativetabs.BLCreativeTabs;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 BlockLyestone: looks like limestone (same texture, the 1.12 blockstate uses the limestone model) but fizzes,
 * bubbles and drips, and burns whoever stands on it without boots (1 damage like magma; 1.12 marks the boots
 * "corrosive" instead, that mechanic does not exist in BL 1.7.10).
 */
public class BlockLyestone extends Block {

    public BlockLyestone() {
        super(Material.rock); // rock
        this.setCreativeTab(BLCreativeTabs.blocks);
        this.setStepSound(Block.soundTypeStone);
        this.setHardness(1.2F);
        this.setResistance(8.0F);
        this.setHarvestLevel("pickaxe", 0);
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".lyestone");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        // the limestone icon is registered by BL; nothing of our own
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return BLBlockRegistry.limestone.getIcon(side, 0);
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) { // onEntityWalking
        if (!world.isRemote && world.getTotalWorldTime() % 40L == 0L) { // getTotalWorldTime
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, WoDBetweenlandsBackport.MODID + ":lyestone.fizz", 1.0F, 1.0F);
        }
        boolean boots = entity instanceof EntityPlayer && ((EntityPlayer) entity).inventory.armorItemInSlot(0) != null; // armorItemInSlot(0) = boots
        if (!boots && !entity.isImmuneToFire() && entity instanceof EntityLivingBase) { // isImmuneToFire
            entity.attackEntityFrom(DamageSource.inFire, 1.0F); // inFire
        }
        super.onEntityWalking(world, x, y, z, entity);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) { // randomDisplayTick
        if (rand.nextInt(10) == 0 && world.isAirBlock(x, y - 1, z)) {
            BLParticle.CAVE_WATER_DRIP.spawn(world, x + rand.nextFloat(), y - 0.05, z + rand.nextFloat());
        }
        BLParticle.BUBBLE_PRUIFIER.spawn(world, x + 0.5, y + 0.5, z + 0.5);
    }
}
