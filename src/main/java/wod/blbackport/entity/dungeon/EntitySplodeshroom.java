package wod.blbackport.entity.dungeon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.entities.mobs.IEntityBL;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * 1.12 EntitySplodeshroom (maze floor 5; an EntityProximitySpawner): a still mushroom. Checked every 5 ticks: a survival
 * player within 3 blocks around and 1 up or down that it sees and that is not sneaking makes the cap swell (40 ticks,
 * sound splodeshroom.windup; shrinks back without one, windown); fully swollen, or hit by a player at any time, it pops
 * (splodeshroom.pop, green-white burst) into a gas cloud 4 blocks wide and 0.5 high that narrows by 0.01 a tick and is gone
 * at 0.5 (350 ticks): every 5 ticks players in it get Blindness 3 s and Decay 2 s. Invulnerable otherwise. The 1.12 gas
 * cloud particles are mobSpell particles of the same colour (100, 100, 0) here, as for the chiromaw droppings.
 */
public class EntitySplodeshroom extends EntityCreature implements IEntityBL {

    public static final int MAX_SWELL = 40, MIN_SWELL = 0;
    private static final byte EVENT_EXPLODE_PARTICLES = 100;
    private static final int W_SWELLING = 20, W_SWELL = 21, W_EXPLODED = 22, W_AOE_XZ = 23, W_AOE_Y = 24;

    public EntitySplodeshroom(World world) {
        super(world);
        this.setSize(0.5F, 1.0F);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(W_SWELLING, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_SWELL, Integer.valueOf(0));
        this.dataWatcher.addObject(W_EXPLODED, Byte.valueOf((byte) 0));
        this.dataWatcher.addObject(W_AOE_XZ, Float.valueOf(4.0F));
        this.dataWatcher.addObject(W_AOE_Y, Float.valueOf(0.5F));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.0D);
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(5.0D);
    }

    @Override
    public String pageName() { return null; }

    public boolean getSwelling() { return this.dataWatcher.getWatchableObjectByte(W_SWELLING) != 0; }
    public int getSwellCount() { return this.dataWatcher.getWatchableObjectInt(W_SWELL); }
    public boolean getHasExploded() { return this.dataWatcher.getWatchableObjectByte(W_EXPLODED) != 0; }
    public float getAOESizeXZ() { return this.dataWatcher.getWatchableObjectFloat(W_AOE_XZ); }
    public float getAOESizeY() { return this.dataWatcher.getWatchableObjectFloat(W_AOE_Y); }

    private void setSwelling(boolean swell) {
        this.dataWatcher.updateObject(W_SWELLING, Byte.valueOf((byte) (swell ? 1 : 0)));
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + (swell ? ":splodeshroom.windup" : ":splodeshroom.winddown"),
                0.5F, 1F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.8F);
    }

    @Override
    public void onUpdate() { // onUpdate: no physics, no AI (1.12 does not call super either)
        World w = this.worldObj;
        this.prevPosX = this.lastTickPosX = this.posX;
        this.prevPosY = this.lastTickPosY = this.posY;
        this.prevPosZ = this.lastTickPosZ = this.posZ;
        this.ticksExisted++;
        if (!w.isRemote && w.getTotalWorldTime() % 5 == 0) {
            if (!this.getHasExploded()) this.checkArea();
            else this.checkAreaOfEffect();
        }
        if (!w.isRemote) {
            int swell = this.getSwellCount();
            if (!this.getSwelling() && swell > MIN_SWELL) this.dataWatcher.updateObject(W_SWELL, Integer.valueOf(swell - 1));
            if (this.getSwelling() && swell < MAX_SWELL) this.dataWatcher.updateObject(W_SWELL, Integer.valueOf(swell + 1));
            if (this.getHasExploded()) {
                if (this.getSwellCount() < MAX_SWELL) this.dataWatcher.updateObject(W_SWELL, Integer.valueOf(MAX_SWELL));
                float aoe = this.getAOESizeXZ();
                if (aoe > 0.5F) this.dataWatcher.updateObject(W_AOE_XZ, Float.valueOf(aoe - 0.01F));
                if (this.getAOESizeXZ() <= 0.5F) this.setDead();
            }
        }
        if (this.getHasExploded()) {
            float xz = this.getAOESizeXZ() * 0.5F;
            this.boundingBox.setBounds(this.posX - xz, this.posY, this.posZ - xz, this.posX + xz, this.posY + this.getAOESizeY(), this.posZ + xz);
            if (w.isRemote) {
                for (int i = 0; i < 2; i++) {
                    double a = this.rand.nextDouble() * Math.PI * 2, r = this.rand.nextDouble() * xz;
                    w.spawnParticle("mobSpell", this.posX + Math.cos(a) * r, this.posY + 0.1D + this.rand.nextDouble() * 0.3D,
                            this.posZ + Math.sin(a) * r, 100 / 255.0D, 100 / 255.0D, 0.0D);
                }
            }
        }
    }

    protected void checkArea() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        EntityPlayer found = null;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox.expand(3.0D, 1.0D, 3.0D))) {
            EntityPlayer p = (EntityPlayer) o;
            found = p;
            if (p.capabilities.isCreativeMode) continue;
            if (p.isSneaking() || !this.canEntityBeSeen(p)) return;
            if (!this.getSwelling()) this.setSwelling(true);
            if (!this.isDead && this.getSwellCount() >= MAX_SWELL) this.explode();
        }
        if (found == null && this.getSwelling()) this.setSwelling(false);
    }

    protected void checkAreaOfEffect() {
        if (this.worldObj.difficultySetting == EnumDifficulty.PEACEFUL) return;
        for (Object o : this.worldObj.getEntitiesWithinAABB(EntityPlayer.class, this.boundingBox)) {
            EntityPlayer p = (EntityPlayer) o;
            if (p.capabilities.isCreativeMode || wod.blbackport.item.ItemSilkMask.isWorn(p)) continue; // silk mask (stage 8): gas filter
            p.addPotionEffect(new PotionEffect(Potion.blindness.id, 60)); // blindness
            p.addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(40, 1));
        }
    }

    private void explode() {
        this.worldObj.setEntityState(this, EVENT_EXPLODE_PARTICLES);
        this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":splodeshroom.pop",
                0.5F, 1F + (this.rand.nextFloat() - this.rand.nextFloat()) * 0.8F);
        this.dataWatcher.updateObject(W_EXPLODED, Byte.valueOf((byte) 1));
    }

    @Override
    public void handleHealthUpdate(byte id) {
        super.handleHealthUpdate(id);
        if (id == EVENT_EXPLODE_PARTICLES) {
            for (int i = 0; i <= 200; i++) {
                this.worldObj.spawnParticle("snowballpoof", this.posX + (this.rand.nextDouble() - 0.5D),
                        this.posY + 0.25F + this.rand.nextDouble(), this.posZ + (this.rand.nextDouble() - 0.5D), 0, 0, 0);
            }
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float damage) {
        if (source == DamageSource.outOfWorld) return true; // outOfWorld
        if (source instanceof EntityDamageSource) {
            Entity e = source.getEntity();
            if (e instanceof EntityPlayer && !this.worldObj.isRemote && !this.getHasExploded()) this.explode();
            return true;
        }
        return false;
    }

    @Override
    protected boolean isMovementBlocked() { return true; }

    @Override
    public boolean canBePushed() { return false; }

    @Override
    public boolean canBeCollidedWith() { return !this.getHasExploded(); } // canBeCollidedWith

    @Override
    public void addVelocity(double x, double y, double z) { }

    @Override
    protected boolean canDespawn() { return false; }

    @Override
    public boolean shouldRenderInPass(int pass) { return pass == 1; }
}
