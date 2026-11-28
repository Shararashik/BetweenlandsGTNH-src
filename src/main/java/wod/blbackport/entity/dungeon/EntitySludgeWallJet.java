package wod.blbackport.entity.dungeon;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import thebetweenlands.blocks.BLBlockRegistry;

/**
 * 1.12 EntitySludgeWallJet (Wall Lamprey spit; floor 4's triggered wall jets will shoot it too): a throwable glob of mud
 * that hits living things for 2 (not its shooter) and is gone on any block. Not drawn, only a trail of mud brick
 * crumbs (1.12 item breaking particles of the decayed mud brick stairs) and a burst on hitting. Splash sound on impact.
 */
public class EntitySludgeWallJet extends EntityThrowable {

    private boolean playedSound = false;
    private static final byte EVENT_HIT_PARTICLES = 106;

    public EntitySludgeWallJet(World world) {
        super(world);
        this.setSize(0.2F, 0.2F);
    }

    public EntitySludgeWallJet(World world, EntityLivingBase thrower) {
        super(world, thrower);
    }

    private String crumbs() {
        return "blockcrack_" + Block.getIdFromBlock(BLBlockRegistry.mudBrick) + "_0";
    }

    @Override
    public void onUpdate() { // onUpdate
        super.onUpdate();
        if (this.worldObj.isRemote) {
            for (int i = 0; i < 8; i++) {
                int mx = this.rand.nextInt(2) * 2 - 1, mz = this.rand.nextInt(2) * 2 - 1;
                this.worldObj.spawnParticle(this.crumbs(), this.posX, this.posY, this.posZ,
                        this.rand.nextFloat() * 0.1F * mx, (this.rand.nextFloat() - 0.5D) * 0.125D, this.rand.nextFloat() * 0.1F * mz);
            }
        }
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_HIT_PARTICLES) {
            for (int i = 0; i < 16; i++) {
                this.worldObj.spawnParticle(this.crumbs(), this.posX + (this.rand.nextDouble() - 0.5D),
                        this.posY + 2D + this.rand.nextDouble(), this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0, 0);
            }
        }
    }

    @Override
    protected void onImpact(MovingObjectPosition mop) { // onImpact
        if (this.worldObj.isRemote) return;
        if (!this.playedSound) {
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, "random.splash", 0.25F, 2.0F);
            this.playedSound = true;
        }
        if (mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) this.setDead();
        if (mop.entityHit != null && mop.entityHit != this.getThrower()) { // entityHit, getThrower
            mop.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, this.getThrower()), 2.0F); // causeThrownDamage
            this.worldObj.setEntityState(this, EVENT_HIT_PARTICLES);
            this.setDead();
        }
    }

    @Override
    public boolean canBeCollidedWith() { return false; } // canBeCollidedWith
}
