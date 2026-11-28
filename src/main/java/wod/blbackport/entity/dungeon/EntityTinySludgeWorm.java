package wod.blbackport.entity.dungeon;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILeapAtTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.boss.EntityDragonPart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;
import thebetweenlands.items.misc.ItemGeneric;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.entity.ai.EntityAIAttackMeleeBL;

/**
 * 1.12 EntityTinySludgeWorm (hatched from a Tiny Worm Egg Sac, maze floor 3): a head and 5 parts of 0.1875, spacing 0.2.
 * 4 health, attack 0.5, speed 0.21, 1 experience, leaps at its target (the parts jump too), bites only seen targets on the
 * ground. Targets: the player that hurt it, players, any living thing (not Betweenlands creatures). A player falling onto
 * any part squashes it: Nausea 4 s, on normal Decay 4 s and on hard 8 s, splat, it dies at once. Loot 1.12
 * tiny_sludge_worm: when squashed, 1 in 51 a valonite splinter (here a valonite shard of BL 1.7.10). Sounds 1.5x higher.
 */
public class EntityTinySludgeWorm extends EntitySludgeWorm {

    public static final byte EVENT_SQUASHED = 80, EVENT_LEAP = 81;

    protected boolean isSquashed = false;

    public EntityTinySludgeWorm(World world) {
        this(world, true);
    }

    public EntityTinySludgeWorm(World world, boolean doSpawningAnimation) {
        super(world, doSpawningAnimation);
        this.setSize(0.3125F, 0.3125F);
        this.experienceValue = 1; // experienceValue
    }

    @Override
    protected EntityDragonPart[] createParts() {
        EntityDragonPart[] p = new EntityDragonPart[6];
        for (int i = 0; i < p.length; i++) p[i] = new EntityDragonPart(this, "part" + (i + 1), 0.1875F, 0.1875F);
        return p;
    }

    @Override
    protected void initAI() {
        this.tasks.addTask(1, new EntityAILeapAtTarget(this, 0.3F) {
            @Override
            public void startExecuting() { // startExecuting
                super.startExecuting();
                EntityTinySludgeWorm.this.worldObj.setEntityState(EntityTinySludgeWorm.this, EVENT_LEAP); // setEntityState
            }
        });
        this.tasks.addTask(2, new EntityAIAttackMeleeBL(this, 1.0D, false, (this.width * 2.0F) * (this.width * 2.0F)));
        this.tasks.addTask(3, new EntityAIWander(this, 0.8D));
        this.targetTasks.addTask(0, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(1, new EntityAINearestAttackableTarget(this, EntityPlayer.class, 0, true));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 0, true));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(4.0D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(20.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.21D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(0.5D);
    }

    @Override
    protected double getMaxPieceDistance() { return 0.2D; }

    @Override
    public boolean attackEntityAsMob(Entity e) { // attackEntityAsMob
        return this.canEntityBeSeen(e) && e.onGround && super.attackEntityAsMob(e);
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer player) { // onCollideWithPlayer
        if (this.worldObj.isRemote || this.isSquashed) return;
        for (EntityDragonPart part : this.parts) {
            if (player.boundingBox.intersectsWith(part.boundingBox) && player.prevPosY > player.posY) { // intersects, falling
                player.addPotionEffect(new PotionEffect(Potion.confusion.id, 80, 0)); // nausea
                EnumDifficulty d = this.worldObj.difficultySetting;
                if (d == EnumDifficulty.NORMAL) player.addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(80, 1));
                else if (d == EnumDifficulty.HARD) player.addPotionEffect(ElixirEffectRegistry.EFFECT_DECAY.createEffect(160, 1));
                this.isSquashed = true;
                break;
            }
        }
        if (this.isSquashed) {
            this.worldObj.setEntityState(this, EVENT_SQUASHED);
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":worm.splat", 1.0F, 0.5F);
            this.worldObj.playSoundEffect(this.posX, this.posY, this.posZ, WoDBetweenlandsBackport.MODID + ":worm.death", 1.0F, 0.5F);
            this.damageWorm(DamageSource.causePlayerDamage(player), this.getHealth());
        }
    }

    public boolean isSquashed() { return this.isSquashed; }

    @Override
    protected void onDeathUpdate() { // onDeathUpdate
        if (this.isSquashed) this.deathTime = 19; // deathTime
        super.onDeathUpdate();
    }

    @Override
    public void handleHealthUpdate(byte id) { // handleHealthUpdate
        super.handleHealthUpdate(id);
        if (id == EVENT_SQUASHED) {
            ItemStack ball = ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.SLUDGE_BALL, 1);
            String p = "iconcrack_" + Item.getIdFromItem(ball.getItem()) + "_" + ball.getItemDamage();
            for (int i = 0; i < 60; i++) {
                double rx = this.rand.nextFloat() - 0.5, ry = this.rand.nextFloat() - 0.5, rz = this.rand.nextFloat() - 0.5;
                double l = Math.sqrt(rx * rx + ry * ry + rz * rz) + 1.0E-4;
                this.worldObj.spawnParticle(p, this.posX + rx + 0.1, this.posY + ry + 0.1, this.posZ + rz + 0.1, rx / l * 0.4, ry / l * 0.4, rz / l * 0.4);
            }
        } else if (id == EVENT_LEAP) {
            for (EntityDragonPart part : this.parts) part.motionY += 0.3F;
        }
    }

    @Override
    protected float getSoundPitch() { return super.getSoundPitch() * 1.5F; } // getSoundPitch

    @Override
    protected void dropFewItems(boolean hitByPlayer, int looting) { // 1.12 tiny_sludge_worm: squashed 1/51 valonite splinter
        if (this.isSquashed && this.rand.nextInt(51) == 0) {
            this.entityDropItem(ItemGeneric.createStack(ItemGeneric.EnumItemGeneric.VALONITE_SHARD, 1), 0.0F);
        }
    }
}
