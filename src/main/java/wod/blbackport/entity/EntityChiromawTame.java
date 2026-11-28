package wod.blbackport.entity;

import cpw.mods.fml.relauncher.ReflectionHelper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtByTarget;
import net.minecraft.entity.ai.EntityAIOwnerHurtTarget;
import net.minecraft.entity.ai.EntityAISit;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.items.BLItemRegistry;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;
import wod.blbackport.entity.ai.EntityAIFlyingWander;
import wod.blbackport.entity.flying.FlightMoveHelper;
import wod.blbackport.entity.flying.FlyingNavigator;

/**
 * 3.9.6 tame chiromaw (EntityChiromawTame, 1.12-dev source). Grows from a hatchling fed by its owner. 50 health,
 * attack 2, speed 0.2, follow range 32; flies (FlightMoveHelper / FlyingNavigator of the submod), no fall damage.
 * AI 1.12: swims up, sits (perched under a solid block), shoots barbs at the attack target 5..24 blocks away
 * (EntityChiromawBarb of the matriarch here, the 1.12 barb arrow of the BL bows does not exist; a lob arc as 1.12),
 * follows the owner (teleports to him past 12 blocks), avoids monsters in 4 blocks, bites, wanders, looks at players;
 * targets: the owner's attacker, what the owner attacks, its own attacker, monsters. Raw snail flesh heals 5.
 * The owner's right click (main hand, not sneaking) puts it on his head (it rides the player) or takes it off: then,
 * if a solid block is 3..5 above the player, it perches under it, else it flies off. While riding: the player jumps a
 * second time in the air (once until he lands, 1.12 InputUpdateEvent; here a client tick checks the jump key and
 * sends BLBNetwork.DoubleJump), no damage in walls or water. Lightning variant (from a hatchling struck by lightning in
 * its egg): its own textures and name; the 1.12 shock barbs need shock arrows that are not ported, its barbs are
 * ordinary. Not ported: Ring of Gathering, amulet slot items. Draeton puller: with the Draeton (stage 7b).
 */
public class EntityChiromawTame extends EntityTameable implements IEntityBL {

    private static final byte EVENT_DOUBLE_JUMP = 80;
    private static final int DW_ATTACKING = 18, DW_ELECTRIC = 19;

    public int doubleJumpTicks;
    public int prevWingFlapTicks, wingFlapTicks;
    public int prevRaiseWingTicks, raiseWingsTicks;
    public volatile boolean pendingDoubleJump;

    private final FlyingNavigator flyingNavigator;

    public EntityChiromawTame(World world) {
        super(world);
        this.setSize(0.7F, 0.9F);
        this.flyingNavigator = new FlyingNavigator(this, world);
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, this.flyingNavigator, "field_70699_by", "navigator");
        ReflectionHelper.setPrivateValue(EntityLiving.class, this, new FlightMoveHelper(this), "field_70765_h", "moveHelper");

        this.tasks.addTask(0, new EntityAISwimming(this));
        this.aiSit = new EntityAISit(this);
        this.tasks.addTask(1, this.aiSit);
        this.tasks.addTask(2, new AIBarbAttack(this));
        this.tasks.addTask(3, new AIFollowOwner(this, 1.0D, 10.0F, 2.0F));
        this.tasks.addTask(4, new EntityAIAvoidEntity(this, EntityMob.class, 4.0F, 0.75D, 0.75D));
        this.tasks.addTask(5, new EntityAIAttackMeleeBL(this, 0.5D, true, (this.width * 2) * (this.width * 2)));
        this.tasks.addTask(6, new EntityAIFlyingWander(this, 0.5D, 120));
        this.tasks.addTask(7, new EntityAIWatchClosest(this, EntityPlayer.class, 6.0F));
        this.tasks.addTask(8, new EntityAILookIdle(this));
        this.targetTasks.addTask(1, new EntityAIOwnerHurtByTarget(this));
        this.targetTasks.addTask(2, new EntityAIOwnerHurtTarget(this));
        this.targetTasks.addTask(3, new EntityAIHurtByTarget(this, true));
        this.targetTasks.addTask(4, new EntityAINearestAttackableTarget(this, EntityMob.class, 10, true));
    }

    @Override
    protected void entityInit() { // entityInit
        super.entityInit();
        this.dataWatcher.addObject(DW_ATTACKING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(DW_ELECTRIC, Byte.valueOf((byte) 0));
    }

    @Override
    public boolean isAIEnabled() { return true; } // isAIEnabled

    @Override
    public String pageName() { return null; }

    // ------------------------------------------------------------------------------------------- 1.12 names

    public EntityLivingBase getOwner() { return this.getOwner(); }

    public boolean isSitting() { return this.isSitting(); }

    public boolean isRiding() { return this.ridingEntity != null; }

    public boolean isOwner(EntityLivingBase e) {
        EntityLivingBase o = this.getOwner();
        return o != null && o == e;
    }

    public void setOwnerId(String uuid) {
        this.func_152115_b(uuid); // setOwner (UUID string in 1.7.10)
        this.setTamed(true); // setTamed
    }

    public boolean isAttacking() { return this.dataWatcher.getWatchableObjectByte(DW_ATTACKING) != 0; }

    public void setAttacking(boolean b) { this.dataWatcher.updateObject(DW_ATTACKING, Byte.valueOf((byte) (b ? 1 : 0))); }

    public boolean getElectricBoogaloo() { return this.dataWatcher.getWatchableObjectByte(DW_ELECTRIC) != 0; }

    public void setElectricBoogaloo(boolean b) { this.dataWatcher.updateObject(DW_ELECTRIC, Byte.valueOf((byte) (b ? 1 : 0))); }

    @Override
    public String getCommandSenderName() { // getCommandSenderName
        if (!this.hasCustomNameTag() && this.getElectricBoogaloo()) return StatCollector.translateToLocal("entity.wodblbackport.chiromawTameLightning.name");
        return super.getCommandSenderName();
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setBoolean("Electric", this.getElectricBoogaloo());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.setElectricBoogaloo(nbt.getBoolean("Electric"));
    }

    @Override
    protected void applyEntityAttributes() { // applyEntityAttributes
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(50.0D);
        this.getAttributeMap().registerAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.2D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(32.0D);
    }

    @Override
    protected boolean canDespawn() { return false; } // canDespawn

    @Override
    protected String getLivingSound() { return "thebetweenlands:flyingFiendLiving"; }

    @Override
    protected String getHurtSound() { return "thebetweenlands:flyingFiendHurt"; }

    @Override
    protected String getDeathSound() { return "thebetweenlands:flyingFiendDeath"; }

    @Override
    public boolean isBreedingItem(ItemStack stack) { return false; } // isBreedingItem

    @Override
    public EntityAgeable createChild(EntityAgeable other) { return null; } // createChild

    // ------------------------------------------------------------------------------------------- update

    @Override
    public void onUpdate() {
        if (this.aiSit != null) this.aiSit.setSitting(this.isSitting());
        super.onUpdate();

        Entity riding = this.ridingEntity;
        if (!this.worldObj.isRemote && this.pendingDoubleJump) {
            this.pendingDoubleJump = false;
            if (riding instanceof EntityPlayer) this.performDoubleJump((EntityPlayer) riding);
        }

        if (this.doubleJumpTicks > 1) this.doubleJumpTicks--;
        this.prevWingFlapTicks = this.wingFlapTicks;
        if (this.wingFlapTicks > 1) this.wingFlapTicks--;
        if (riding == null || riding.onGround) this.doubleJumpTicks = 0;

        if (riding == null) {
            if (this.isJumping && this.isInWater()) {
                this.getMoveHelper().setMoveTo(this.posX, this.posY + 1, this.posZ, 1.0D);
                this.setSitting(false);
            }
            int bx = MathHelper.floor_double(this.posX), by = MathHelper.floor_double(this.posY), bz = MathHelper.floor_double(this.posZ);
            if (this.isSitting()) {
                this.motionX = this.motionY = this.motionZ = 0.0D;
                if (!this.worldObj.isRemote && !this.solidBelowFace(bx, by + 1, bz)) this.setSitting(false);
            } else if (this.worldObj.getBlock(bx, by - 1, bz).isSideSolid(this.worldObj, bx, by - 1, bz, ForgeDirection.UP)) {
                this.getMoveHelper().setMoveTo(this.posX, this.posY + 1, this.posZ, 1.0D);
            }
            if (this.motionY < 0.0D && this.getAttackTarget() == null) this.motionY *= 0.25D;
            this.prevRaiseWingTicks = this.raiseWingsTicks;
            if (this.raiseWingsTicks > 0) this.raiseWingsTicks--;
        } else {
            this.prevRaiseWingTicks = this.raiseWingsTicks;
            if (!riding.onGround && this.raiseWingsTicks < 3) {
                this.raiseWingsTicks++;
            } else if (riding.onGround && this.raiseWingsTicks > 0) {
                this.raiseWingsTicks--;
                if (this.raiseWingsTicks == 0) this.wingFlapTicks = 0;
            }
        }
    }

    /** 1.12 BlockFaceShape.SOLID / MIDDLE_POLE_THICK of the bottom face. */
    private boolean solidBelowFace(int x, int y, int z) {
        Block b = this.worldObj.getBlock(x, y, z);
        return b.isSideSolid(this.worldObj, x, y, z, ForgeDirection.DOWN);
    }

    @Override
    public boolean func_142018_a(EntityLivingBase target, EntityLivingBase owner) { // shouldAttackEntity
        if (this.isSitting()) return false;
        if (target instanceof EntityCreeper || target instanceof EntityGhast) return false;
        if (target instanceof EntityTameable && ((EntityTameable) target).getOwner() != null && ((EntityTameable) target).getOwner() == owner) return false;
        if (target instanceof EntityPlayer && owner instanceof EntityPlayer && !((EntityPlayer) owner).canAttackPlayer((EntityPlayer) target)) return false; // canAttackPlayer
        return !(target instanceof EntityHorse) || !((EntityHorse) target).isTame(); // isTame
    }

    @Override
    public void setRevengeTarget(EntityLivingBase e) { // setRevengeTarget
        super.setRevengeTarget(e);
        if (e instanceof EntityChiromawTame && ((EntityTameable) e).getOwner() != null && this.getOwner() != null && ((EntityTameable) e).getOwner() == this.getOwner()) {
            super.setRevengeTarget(null);
        }
    }

    @Override
    public boolean attackEntityAsMob(Entity entity) { // attackEntityAsMob
        return entity.attackEntityFrom(DamageSource.causeMobDamage(this), (float) (int) this.getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue());
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (this.isRiding() && (source == DamageSource.inWall || source == DamageSource.drown)) return false; // inWall, drown
        if (source.getEntity() == this) return false;
        if (source.getSourceOfDamage() instanceof EntityChiromawBarb && ((EntityChiromawBarb) source.getSourceOfDamage()).shootingEntity instanceof EntityChiromawTame) return false;
        if (this.ridingEntity != null && source.getEntity() == this.ridingEntity && !this.ridingEntity.isSneaking()) return false;
        if (super.attackEntityFrom(source, damage)) {
            if (this.isSitting()) this.setSitting(false);
            return true;
        }
        return false;
    }

    @Override
    protected void fall(float distance) {} // fall

    @Override
    protected void updateFallState(double y, boolean onGround) {} // updateFallState

    @Override
    public boolean isOnLadder() { return false; } // isOnLadder

    /** 1.12 travel (moveEntityWithHeading). */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (this.isSitting() && !this.worldObj.isRemote) return; // don't wander around when sitting
        if (this.isInWater()) {
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.8D;
            this.motionY *= 0.8D;
            this.motionZ *= 0.8D;
        } else if (this.handleLavaMovement()) {
            this.moveFlying(strafe, forward, 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.5D;
            this.motionY *= 0.5D;
            this.motionZ *= 0.5D;
        } else {
            float f = 0.91F;
            if (this.onGround) {
                Block under = this.worldObj.getBlock(MathHelper.floor_double(this.posX), MathHelper.floor_double(this.boundingBox.minY) - 1, MathHelper.floor_double(this.posZ));
                f = under.slipperiness * 0.91F; // slipperiness
            }
            float f1 = 0.16277136F / (f * f * f);
            this.moveFlying(strafe, forward, this.onGround ? 0.1F * f1 : 0.02F);
            this.moveEntity(this.motionX, this.motionY, this.motionZ);
            this.motionX *= f;
            this.motionY *= f;
            this.motionZ *= f;
        }
        this.prevLimbSwingAmount = this.limbSwingAmount; // prevLimbSwingAmount
        double dx = this.posX - this.prevPosX, dz = this.posZ - this.prevPosZ;
        float f2 = Math.min(1.0F, MathHelper.sqrt_double(dx * dx + dz * dz) * 4.0F);
        this.limbSwingAmount += (f2 - this.limbSwingAmount) * 0.4F;
        this.limbSwing += this.limbSwingAmount; // limbSwing
    }

    // ------------------------------------------------------------------------------------------- interaction

    @Override
    public boolean interact(EntityPlayer player) { // interact
        ItemStack stack = player.getCurrentEquippedItem();
        if (stack != null && stack.getItem() == BLItemRegistry.snailFleshRaw && this.getHealth() < this.getMaxHealth()) {
            if (!this.worldObj.isRemote) {
                this.heal(5.0F); // heal
                if (!player.capabilities.isCreativeMode && --stack.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            } else {
                this.playTameEffect(true); // playTameEffect
            }
            return true;
        }
        if (stack != null && stack.getItem() == BLItemRegistry.net) return false; // ChiromawCapture handles the net
        if (this.isOwner(player)) {
            this.rotationYaw = player.rotationYaw;
            if (!this.worldObj.isRemote) {
                this.setAttackTarget(null); // setAttackTarget
                Entity riding = this.ridingEntity;
                if (riding == null) {
                    if (player.riddenByEntity == null) { // stops multiple mounting you
                        if (this.isSitting()) this.setSitting(false);
                        this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawMatriarch.land", 0.25F, 1.5F);
                        this.mountEntity(player); // mountEntity
                    }
                } else {
                    boolean canUnmount = this.worldObj.getCollidingBoundingBoxes(this, this.boundingBox).isEmpty(); // getCollidingBoundingBoxes
                    if (canUnmount) {
                        this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawMatriarch.release", 0.5F, 1F);
                        this.mountEntity(null);
                    } else if (player instanceof EntityPlayerMP) {
                        player.addChatMessage(new ChatComponentTranslation("chat.wodblbackport.chiromawTame.obstructed"));
                    }
                    if (!this.isSitting()) {
                        if (canUnmount) this.perchNear(riding);
                    } else {
                        this.setSitting(false);
                    }
                }
            }
            return true;
        }
        return super.interact(player);
    }

    /** 1.12: sit under the nearest solid block 2..4 above the rider (3x3 around). */
    private void perchNear(Entity riding) {
        List<int[]> sit = new ArrayList<int[]>();
        int px = MathHelper.floor_double(riding.posX), py = MathHelper.floor_double(riding.boundingBox.minY), pz = MathHelper.floor_double(riding.posZ);
        for (int yo = 2; yo <= 4; yo++) for (int xo = -1; xo <= 1; xo++) for (int zo = -1; zo <= 1; zo++) {
            int x = px + xo, y = py + yo, z = pz + zo;
            if (this.worldObj.isAirBlock(x, y, z) && this.solidBelowFace(x, y + 1, z)) sit.add(new int[]{x, y, z});
        }
        if (sit.isEmpty()) return;
        int[] best = null;
        double bd = Double.MAX_VALUE;
        for (int[] p : sit) {
            double d = this.getDistanceSq(p[0] + 0.5D, p[1] + 0.5D, p[2] + 0.5D);
            if (d < bd) { bd = d; best = p; }
        }
        this.setSitting(true);
        this.isJumping = false;
        this.setPosition(best[0] + 0.5D, best[1] + 1 - this.height, best[2] + 0.5D);
        this.getNavigator().clearPathEntity(); // clearPathEntity
        this.motionX = this.motionY = this.motionZ = 0;
        this.velocityChanged = true;
        this.setMoveForward(0); // setMoveForward
        this.moveStrafing = 0; // moveStrafing
    }

    /** Sits on top of the player's head (1.12 getYOffset height * 0.5); the own client player's posY is at his eyes. */
    @Override
    public double getYOffset() { // getYOffset
        if (this.ridingEntity instanceof EntityPlayer) {
            return this.height * 0.5D - this.ridingEntity.yOffset; // mount posY + mountedYOffset (height 0.75) + this
        }
        return 0.0D;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_DOUBLE_JUMP) this.prevWingFlapTicks = this.wingFlapTicks = this.doubleJumpTicks = 20;
    }

    public void performDoubleJump(EntityPlayer player) {
        if (this.doubleJumpTicks == 0 && (!this.worldObj.isRemote || !player.onGround)) {
            if (!this.worldObj.isRemote) {
                player.fallDistance = -2; // fallDistance
                this.worldObj.setEntityState(this, EVENT_DOUBLE_JUMP);
                this.worldObj.playSoundAtEntity(this, "wodblbackport:chiromawMatriarch.flap", 1, 1);
            } else {
                player.jump(); // jump (the client moves its own player)
                player.fallDistance = -2;
                wod.blbackport.network.BLBNetwork.channel.sendToServer(new wod.blbackport.network.BLBNetwork.DoubleJump(this));
            }
            this.prevWingFlapTicks = this.wingFlapTicks = this.doubleJumpTicks = 20;
        }
    }

    // ------------------------------------------------------------------------------------------- AI

    static class AIFollowOwner extends EntityAIBase {
        private final EntityChiromawTame chiromaw;
        private EntityLivingBase owner;
        private final double followSpeed;
        private int timeToRecalcPath;
        private final float maxDist, minDist;

        AIFollowOwner(EntityChiromawTame c, double speed, float minDist, float maxDist) {
            this.chiromaw = c;
            this.followSpeed = speed;
            this.minDist = minDist;
            this.maxDist = maxDist;
            this.setMutexBits(3); // setMutexBits
        }

        @Override
        public boolean shouldExecute() { // shouldExecute
            if (this.chiromaw.isSitting() || this.chiromaw.isRiding()) return false;
            EntityLivingBase o = this.chiromaw.getOwner();
            if (o == null || this.chiromaw.getDistanceSqToEntity(o) < this.minDist * this.minDist) return false;
            this.owner = o;
            return true;
        }

        @Override
        public boolean continueExecuting() { // continueExecuting
            return !this.chiromaw.getNavigator().noPath() && this.chiromaw.getDistanceSqToEntity(this.owner) > this.maxDist * this.maxDist && !this.chiromaw.isSitting();
        }

        @Override
        public void startExecuting() { this.timeToRecalcPath = 0; } // startExecuting

        @Override
        public void resetTask() { // resetTask
            this.owner = null;
            this.chiromaw.getNavigator().clearPathEntity();
        }

        @Override
        public void updateTask() { // updateTask
            this.chiromaw.getLookHelper().setLookPositionWithEntity(this.owner, 10.0F, this.chiromaw.getVerticalFaceSpeed()); // lookHelper
            if (--this.timeToRecalcPath > 0) return;
            this.timeToRecalcPath = 10;
            if (this.chiromaw.getNavigator().tryMoveToEntityLiving(this.owner, this.followSpeed)) return; // tryMoveToEntityLiving
            if (this.chiromaw.getLeashed() || this.chiromaw.getDistanceSqToEntity(this.owner) < 144.0D) return; // leashed
            World w = this.chiromaw.worldObj;
            int i = MathHelper.floor_double(this.owner.posX) - 2, j = MathHelper.floor_double(this.owner.posZ) - 2, k = MathHelper.floor_double(this.owner.boundingBox.minY);
            for (int l = 0; l <= 4; ++l) for (int i1 = 0; i1 <= 4; ++i1) {
                if ((l < 1 || i1 < 1 || l > 3 || i1 > 3) && w.getBlock(i + l, k - 1, j + i1).isSideSolid(w, i + l, k - 1, j + i1, ForgeDirection.UP)
                        && w.isAirBlock(i + l, k, j + i1) && w.isAirBlock(i + l, k + 1, j + i1)) {
                    this.chiromaw.setLocationAndAngles(i + l + 0.5F, k, j + i1 + 0.5F, this.chiromaw.rotationYaw, this.chiromaw.rotationPitch);
                    this.chiromaw.getNavigator().clearPathEntity();
                    return;
                }
            }
        }
    }

    /** 1.12 AIBarbAttack: a barb every 40 ticks while the target is 5..24 blocks away and visible, thrown in a lob. */
    static class AIBarbAttack extends EntityAIBase {
        private final EntityChiromawTame chiromaw;
        private int attackTimer;

        AIBarbAttack(EntityChiromawTame c) { this.chiromaw = c; }

        @Override
        public boolean shouldExecute() { return this.chiromaw.getAttackTarget() != null && !this.chiromaw.isSitting(); }

        @Override
        public void startExecuting() { this.attackTimer = 0; }

        @Override
        public void resetTask() { this.chiromaw.setAttacking(false); }

        @Override
        public void updateTask() {
            EntityLivingBase target = this.chiromaw.getAttackTarget();
            if (this.chiromaw.worldObj.isRemote || target == null) return;
            World world = this.chiromaw.worldObj;
            double d2 = target.getDistanceSqToEntity(this.chiromaw);
            if (d2 < 576 && d2 > 25 && this.chiromaw.canEntityBeSeen(target)) {
                if (++this.attackTimer == 20) {
                    EntityChiromawBarb arrow = new EntityChiromawBarb(world, this.chiromaw);
                    double tx = target.posX + target.motionX - this.chiromaw.posX;
                    double ty = target.posY + target.getEyeHeight() - this.chiromaw.posY + this.chiromaw.getEyeHeight();
                    double tz = target.posZ + target.motionZ - this.chiromaw.posZ;
                    arrow.setThrowableHeading(tx, ty, tz, 1.2F, 0.0F); // setThrowableHeading
                    float g = -0.03F, vy0 = 0.35F, tmax = -vy0 / g;
                    float s = vy0 * tmax + 0.5F * g * tmax * tmax;
                    float h = (float) (target.posY + 0.5F - this.chiromaw.posY);
                    float fall = h - s;
                    if (fall < 0) {
                        float tmin = MathHelper.sqrt_float(fall * 2 / g);
                        float t = tmax + tmin;
                        float dx = (float) (target.posX + (this.chiromaw.rand.nextFloat() - 0.5F) * 2.2F - this.chiromaw.posX) + (float) target.motionX * t * 0.75F;
                        float dz = (float) (target.posZ + (this.chiromaw.rand.nextFloat() - 0.5F) * 2.2F - this.chiromaw.posZ) + (float) target.motionZ * t * 0.75F;
                        float len = MathHelper.sqrt_float(dx * dx + dz * dz);
                        dx /= len;
                        dz /= len;
                        float speed = len / t * 1.5F; // constant adjustment for MC physics (1.12)
                        arrow.motionX = dx * speed;
                        arrow.motionY = vy0;
                        arrow.motionZ = dz * speed;
                    }
                    world.spawnEntityInWorld(arrow);
                    world.playSoundAtEntity(this.chiromaw, "wodblbackport:chiromawMatriarch.barbFire", 0.5F, 1F + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8F);
                    this.attackTimer = -20;
                }
            } else if (this.attackTimer > 0) {
                --this.attackTimer;
            }
            this.chiromaw.setAttacking(this.attackTimer > 10);
        }
    }
}
