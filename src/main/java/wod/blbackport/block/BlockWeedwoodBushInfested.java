package wod.blbackport.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.blocks.plants.BlockWeedWoodBush;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.content.Silk;
import wod.blbackport.entity.EntitySwarm;
import wod.blbackport.entity.SwarmedState;

/**
 * Port of the 3.9.6 BlockWeedwoodBushInfested (stage-8 silk): a weedwood bush with silk moths in it, one block per stage
 * as in 1.12 (the 1.7.10 bush renderer reads the icons from the block fields): 1 moth infested (silk moths fly around),
 * 2 silk grubs (grubs in place of the sticks), 3 cocooned, 4 decaying (decay particles). Each stage has its own leaves
 * texture (leaves_weedwood_bush_infested_N). A random tick moves it to the next stage (1.12: every random tick; here with
 * the chance "Infested Bush Stage Chance", since there are no pheromones to make new ones); after stage 4 it becomes a
 * dead weedwood bush and a Swarm comes out. Right click with shears (vanilla, syrmorite) or a silt crab claw on stage 2
 * or 3: two grubs or cocoons drop, the bush is a healthy weedwood bush again, the tool takes 1 damage. Broken it drops
 * one grub or cocoon (1.12 getItemDropped), stages 1 and 4 nothing. Touching it makes a player a little "swarmed"
 * (+0.005 a tick, 1.12). Stage 0 (pheromone) is not ported.
 */
public class BlockWeedwoodBushInfested extends BlockWeedWoodBush {

    public final int stage;

    public BlockWeedwoodBushInfested(int stage) {
        this.stage = stage;
        this.setBlockName(WoDBetweenlandsBackport.MODID + ".weedwoodBushInfested" + stage);
        this.setTickRandomly(true); // setTickRandomly
        this.setCreativeTab(null); // no creative tab entry of its own (the "bush" item would place a healthy one)
    }

    /** The grub or cocoon this stage gives, or null. */
    public ItemStack drop() {
        if (this.stage == 2) return new ItemStack(Silk.silkGrub);
        if (this.stage == 3) return new ItemStack(Silk.silkGrubCocoon);
        return null;
    }

    public static Block forStage(int stage) {
        return Silk.infestedBushes[Math.max(1, Math.min(4, stage)) - 1];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        super.registerBlockIcons(reg); // the 1.7.10 stick icon
        this.iconFancy = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":silk/leaves_weedwood_bush_infested_" + this.stage);
        this.iconFast = this.iconFancy;
        if (this.stage == 2) this.iconStick = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":silk/silk_grub_sticks");
        if (this.stage == 3) this.iconStick = reg.registerIcon(WoDBetweenlandsBackport.MODID + ":silk/silk_grub_cocoon_sticks");
        this.blockIcon = this.iconFancy; // blockIcon: breaking particles
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) { // getItemDropped
        ItemStack d = this.drop();
        return d == null ? null : d.getItem();
    }

    @Override
    public int damageDropped(int meta) { return 0; } // damageDropped

    @Override
    public ItemStack getPickBlock(net.minecraft.util.MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(BLBlockRegistry.weedwoodBush);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) { // updateTick
        if (world.isRemote || rand.nextFloat() >= Silk.stageChance) return;
        // WoD: no infestation inside a Sludge Worm Dungeon: the bush heals instead of growing a swarm there
        if (wod.blbackport.world.gen.mud.SludgeDungeons.get(world).dungeonAt(x, y, z) != null) {
            world.setBlock(x, y, z, BLBlockRegistry.weedwoodBush, 0, 2);
            return;
        }
        if (this.stage < 4) {
            world.setBlock(x, y, z, forStage(this.stage + 1), 0, 2);
        } else {
            world.setBlock(x, y, z, BLBlockRegistry.deadWeedwoodBush, 0, 2);
            EntitySwarm swarm = new EntitySwarm(world);
            swarm.setPosition(x + 0.5D, y + 0.5D, z + 0.5D);
            world.spawnEntityInWorld(swarm);
        }
    }

    private static boolean isShears(ItemStack s) {
        if (s == null) return false;
        Item i = s.getItem();
        return i instanceof ItemShears || i == BLItemRegistry.syrmoriteShears || i == BLItemRegistry.siltCrabClaw;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy, float hz) { // onBlockActivated
        ItemStack held = player.getCurrentEquippedItem(); // getCurrentEquippedItem
        if (!isShears(held) || this.drop() == null) return false;
        if (!world.isRemote) {
            ItemStack d = this.drop();
            d.stackSize = 2;
            EntityItem e = new EntityItem(world, x + 0.5D, y + 1.0D, z + 0.5D, d);
            e.motionX = e.motionY = e.motionZ = 0;
            world.spawnEntityInWorld(e);
            world.setBlock(x, y, z, BLBlockRegistry.weedwoodBush, 0, 2);
            held.damageItem(1, player); // damageItem
            if (held.stackSize <= 0) player.destroyCurrentEquippedItem(); // destroyCurrentEquippedItem
        }
        return true;
    }

    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) { // onEntityCollidedWithBlock
        if (!world.isRemote && entity instanceof EntityPlayer) {
            SwarmedState s = SwarmedState.get((EntityPlayer) entity);
            s.setStrength(s.strength + 0.005F);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) { // randomDisplayTick
        if (rand.nextInt(10) != 0) return;
        double px = x + 0.5D, py = y + 1.2D, pz = z + 0.5D;
        if (this.stage == 1) {
            wod.blbackport.client.SilkParticles.moth(world, px, py, pz);
        } else if (this.stage == 4) {
            wod.blbackport.client.SilkParticles.decay(world, px, py, pz);
        }
    }

    // not cut by syrmorite shears or the sickle as a bush (shears take the grubs by right click)
    @Override
    public boolean isSyrmoriteShearable(ItemStack item, IBlockAccess world, int x, int y, int z) { return false; }

    @Override
    public ItemStack getSyrmoriteShearableSpecialDrops(Block block, int x, int y, int z, int meta) { return null; }

    @Override
    public boolean isHarvestable(ItemStack item, IBlockAccess world, int x, int y, int z) { return false; }

    @Override
    public ArrayList<ItemStack> getHarvestableDrops(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        return new ArrayList<ItemStack>();
    }
}
