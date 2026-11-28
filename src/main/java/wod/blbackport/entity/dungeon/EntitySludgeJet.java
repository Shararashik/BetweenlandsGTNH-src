package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;
import thebetweenlands.decay.DecayManager;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;

/**
 * 1.12 EntitySludgeJet: a sludge spurt out of the decay pit floor (1 x 2.5, lives 20 ticks, invulnerable). A player
 * touching it is thrown up (client motion +0.2) and gets decay exhaustion 0.1 a tick (1.12 decay acceleration 0.1); one
 * already under Decay gets Decay IV for 3 s. Particles: mud block pieces spurting up in five columns (1.12 TAR_BEAST_DRIP
 * in the mud colour).
 */
public class EntitySludgeJet extends Entity {

    public EntitySludgeJet(World world) {
        super(world);
        this.setSize(1.0F, 2.5F);
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!this.worldObj.isRemote) {
            if (this.ticksExisted > 20) this.setDead();
        } else if (this.ticksExisted == 1) {
            this.particles(0.0F);
            this.particles(0.125F);
            this.particles(0.25F);
        }
    }

    private void particles(float yOffset) {
        String name = "blockcrack_" + Block.getIdFromBlock(BLBlockRegistry.mud) + "_0";
        double[][] cols = {{-0.075, 0.075}, {0.075, -0.075}, {0.075, 0.075}, {-0.075, -0.075}, {0, yOffset}};
        for (double yy = this.posY + yOffset; yy < this.posY + yOffset + 2.5D; yy += 0.5D) {
            double h = yy - this.posY;
            for (double[] c : cols) {
                double mx = 0.5D * h * (this.rand.nextFloat() - 0.5F), my = 0.25D * h, mz = 0.5D * h * (this.rand.nextFloat() - 0.5F);
                this.worldObj.spawnParticle(name, this.posX + c[0], yy, this.posZ + c[1], mx, my, mz);
            }
        }
    }

    @Override
    public boolean isEntityInvulnerable() { return true; } // isEntityInvulnerable

    @Override
    public boolean attackEntityFrom(DamageSource s, float d) { return false; }

    @Override
    public void onCollideWithPlayer(EntityPlayer p) { // onCollideWithPlayer
        if (!p.boundingBox.intersectsWith(this.boundingBox)) return;
        if (!this.worldObj.isRemote) {
            if (ElixirEffectRegistry.EFFECT_DECAY.isActive(p)) p.addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(60, 3));
            if (DecayManager.isDecayEnabled(p)) DecayManager.getDecayStats(p).addExhaustion(0.1F);
        } else {
            p.addVelocity(0, 0.2D, 0); // addVelocity
        }
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound n) {}

    @Override
    protected void writeEntityToNBT(NBTTagCompound n) {}
}
