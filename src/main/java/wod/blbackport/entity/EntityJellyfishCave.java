package wod.blbackport.entity;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntityJellyfishCave: the cave jellyfish hunts players (nearest player target, swims toward it at 0.5, no melee).
 * Within 6 blocks it crackles (1 in 20 ticks); within 3, seeing the target and the target in water, it shocks once a
 * second (1.12 EntityShock): 0.75 x attack (1.5) to the target and to every other non-Betweenlands creature in water
 * within 4 blocks of it. The 1.12 Shocked elixir effect and the arc particles of the chain are not ported (crit
 * sparks instead). Its texture is fixed (cave), the glow light is blue-white.
 */
public class EntityJellyfishCave extends EntityJellyfish {

    public static final byte EVENT_SPARK = 80;

    public EntityJellyfishCave(World world) {
        super(world);
    }

    @Override
    protected void initAI() {
        this.tasks.addTask(0, new AIChase(this));
        this.tasks.addTask(2, new wod.blbackport.entity.ai.SwimMoveHelper.AIWander(this, this.swim, 0.5D, 20));
        this.targetTasks.addTask(0, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 10, true));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (this.worldObj.isRemote || this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        EntityLivingBase target = this.getAttackTarget();
        if (target == null) return;
        double dst = this.getDistanceToEntity(target);
        if (dst < 6.0D && this.worldObj.rand.nextInt(20) == 0) this.worldObj.setEntityState(this, EVENT_SPARK);
        if (dst < 3.0D && this.ticksExisted % 20 == 0 && this.canEntityBeSeen(target) && target.isInWater()) {
            float damage = (float) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue() * 0.75F;
            target.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
            List<?> near = this.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, target.boundingBox.copy().expand(4.0D, 4.0D, 4.0D));
            for (Object o : near) {
                EntityLivingBase e = (EntityLivingBase) o;
                if (e != target && !(e instanceof IEntityBL) && e.isInWater()) e.attackEntityFrom(DamageSource.causeMobDamage(this), damage);
            }
            this.worldObj.playSoundAtEntity(this, WoDBetweenlandsBackport.MODID + ":jellyfish.zap", 1.0F, 0.8F + this.rand.nextFloat());
            this.worldObj.setEntityState(this, EVENT_SPARK);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_SPARK) {
            for (int i = 0; i < 6; i++) {
                this.worldObj.spawnParticle("magicCrit", this.posX + (this.rand.nextFloat() - 0.5F),
                        this.posY + this.height * 0.5D + (this.rand.nextFloat() - 0.5F),
                        this.posZ + (this.rand.nextFloat() - 0.5F), 0, 0, 0);
            }
        }
    }

    /** 1.12 EntityAIAttackMelee(0.5) without the melee hit: swims toward the target. */
    static final class AIChase extends EntityAIBase {
        private final EntityJellyfishCave jelly;
        private int recalc;

        AIChase(EntityJellyfishCave jelly) {
            this.jelly = jelly;
            this.setMutexBits(1);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase t = this.jelly.getAttackTarget();
            return t != null && t.isEntityAlive() && this.jelly.isInWater();
        }

        @Override
        public void updateTask() {
            EntityLivingBase t = this.jelly.getAttackTarget();
            if (t != null && --this.recalc <= 0) {
                this.recalc = 4 + this.jelly.getRNG().nextInt(7);
                this.jelly.swim.moveTo(t.posX, t.posY + t.height * 0.5D, t.posZ, 0.5D);
            }
        }
    }
}
