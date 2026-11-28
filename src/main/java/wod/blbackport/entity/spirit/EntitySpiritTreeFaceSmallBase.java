package wod.blbackport.entity.spirit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.world.gen.SpiritTrees;

/**
 * Port of the 1.12 EntitySpiritTreeFaceSmallBase: what the wild small faces ({@link EntitySpiritTreeFaceSmall}) and
 * the tamed face ({@link EntityTamedSpiritTreeFace}) share: two models (variant 0/1, DataWatcher 26, random on spawn),
 * speed 2, attack 4, size 0.9 (0.2 high when not anchored), small-face sounds. Not an IMob (the wild one is).
 */
public abstract class EntitySpiritTreeFaceSmallBase extends EntitySpiritTreeFace {

    private static final int VARIANT = 26;
    protected boolean noDrops;

    public EntitySpiritTreeFaceSmallBase(World world) {
        super(world);
        this.initAI();
    }

    /** AI tasks, set up in the constructor. */
    protected abstract void initAI();

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataWatcher.addObject(VARIANT, Byte.valueOf((byte) 0));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(2.0D);
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(4.0D);
    }

    public int getVariant() { return this.dataWatcher.getWatchableObjectByte(VARIANT); }

    public void setVariant(int v) { this.dataWatcher.updateObject(VARIANT, Byte.valueOf((byte) v)); }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData data) {
        this.setVariant(this.rand.nextInt(2));
        return super.onSpawnWithEgg(data);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        this.setSize(0.9F, this.isAnchored() ? 0.9F : 0.2F);
    }

    /** Removed by the dying large face (1.12 setDropItemsWhenDead(false) + setDead). */
    public void despawnQuietly() {
        this.noDrops = true;
        this.setDead();
    }

    @Override
    protected void playSpitSound() {
        this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallSpit", 1, 0.8F + this.rand.nextFloat() * 0.3F);
    }

    @Override
    protected void playEmergeSound() {
        this.playSound(WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallEmerge", 1, 0.8F + this.rand.nextFloat() * 0.3F);
    }

    @Override
    protected String getLivingSound() { return WoDBetweenlandsBackport.MODID + ":spiritTreeFace.smallLiving"; }

    @Override
    public void playLivingSound() { // playLivingSound: quieter and higher
        String s = this.getLivingSound();
        if (s != null) this.playSound(s, this.getSoundVolume() * 0.5F, this.getSoundPitch() * 1.3F);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        nbt.setInteger("variant", this.getVariant());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        this.setVariant(nbt.getInteger("variant"));
    }
}
