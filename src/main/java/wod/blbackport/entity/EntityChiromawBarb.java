package wod.blbackport.entity;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import thebetweenlands.herblore.elixirs.ElixirEffectRegistry;

/**
 * The 1.12 EntityBLArrow of type CHIROMAW_BARB as a vanilla 1.7.10 arrow: shot by the Chiromaw Matriarch and the
 * Chirobarb Erupter, cannot be picked up, vanishes 100 ticks after sticking in a block (1.12), and petrifies a hit living
 * entity for 2 s (Petrify elixir of BL 1.7.10, strength 1), except bosses and matriarchs (see {@link Events}). Drawn
 * like an arrow with the chiromaw_barb texture.
 */
public class EntityChiromawBarb extends EntityArrow implements cpw.mods.fml.common.registry.IEntityAdditionalSpawnData {

    /** 0.55 (author): damage of a matriarch volley barb (1.12 arrow damage ceil(speed x 2), about 2 here). */
    public static final float MATRIARCH_DAMAGE = 3.0F;

    private static java.lang.reflect.Field ticksInAirField;
    private static java.lang.reflect.Field inGroundField, ticksInGroundField;

    public EntityChiromawBarb(World world) {
        super(world);
        this.canBePickedUp = 0; // canBePickedUp
    }

    public EntityChiromawBarb(World world, EntityLivingBase shooter) {
        super(world);
        this.canBePickedUp = 0;
        this.shootingEntity = shooter; // shootingEntity
        this.setLocationAndAngles(shooter.posX, shooter.posY + shooter.getEyeHeight() - 0.1D, shooter.posZ, shooter.rotationYaw, shooter.rotationPitch);
    }

    /** 1.12 EntityArrow.shoot(shooter, pitch, yaw, pitchOffset, velocity, inaccuracy). */
    public void shoot(Entity shooter, float pitch, float yaw, float pitchOffset, float velocity, float inaccuracy) {
        float f = -MathHelper.sin(yaw * 0.017453292F) * MathHelper.cos(pitch * 0.017453292F);
        float f1 = -MathHelper.sin((pitch + pitchOffset) * 0.017453292F);
        float f2 = MathHelper.cos(yaw * 0.017453292F) * MathHelper.cos(pitch * 0.017453292F);
        this.setThrowableHeading(f, f1, f2, velocity, inaccuracy); // setThrowableHeading
        this.motionX += shooter.motionX;
        this.motionZ += shooter.motionZ;
        if (!shooter.onGround) this.motionY += shooter.motionY;
    }

    /** 0.52 (author): the matriarch's slow 1.12 barbs (velocity 0.5) fell short; they fall slower (gravity 0.02 instead of 0.05); the flag goes to the client in the spawn data. */
    public boolean lowGravity;

    @Override
    public void onUpdate() {
        // 0.56: fly through the shooting matriarch. EntityArrow ignores its shooter while ticksInAir < 5; a slow 1.12 barb
        // is still inside the big matriarch then, so ticksInAir is held at 0 while the barb's path overlaps her box
        if (this.shootingEntity instanceof EntityChiromawMatriarch && !this.worldObj.isRemote) {
            Entity m = this.shootingEntity;
            if (m.boundingBox != null && this.boundingBox.addCoord(this.motionX, this.motionY, this.motionZ).expand(1.0D, 1.0D, 1.0D).intersectsWith(m.boundingBox)) {
                try {
                    if (ticksInAirField == null) ticksInAirField = ReflectionHelper.findField(EntityArrow.class, "field_70257_an", "ticksInAir");
                    ticksInAirField.setInt(this, 0);
                } catch (Exception ignored) {
                }
            }
        }
        super.onUpdate();
        if (this.lowGravity && this.ticksExisted < 60) {
            try {
                if (inGroundField == null) {
                    inGroundField = ReflectionHelper.findField(EntityArrow.class, "field_70254_i", "inGround");
                    ticksInGroundField = ReflectionHelper.findField(EntityArrow.class, "field_70252_j", "ticksInGround");
                }
                if (!inGroundField.getBoolean(this)) this.motionY += 0.03D;
            } catch (Exception ignored) {
            }
        }
        if (!this.worldObj.isRemote) {
            try {
                if (inGroundField == null) {
                    inGroundField = ReflectionHelper.findField(EntityArrow.class, "field_70254_i", "inGround");
                    ticksInGroundField = ReflectionHelper.findField(EntityArrow.class, "field_70252_j", "ticksInGround");
                }
                if (inGroundField.getBoolean(this) && ticksInGroundField.getInt(this) > 100) this.setDead();
            } catch (Exception e) {
                if (this.ticksExisted > 1200) this.setDead();
            }
        }
    }

    @Override
    public void writeSpawnData(io.netty.buffer.ByteBuf buf) {
        buf.writeBoolean(this.lowGravity);
        // 0.58: FML spawn packets carry no velocity (only IThrowableEntity); without it the client barb flew its own way
        // until the next tracker update (every 20 ticks) and seemed to pass through the player it had hit on the server
        buf.writeDouble(this.motionX);
        buf.writeDouble(this.motionY);
        buf.writeDouble(this.motionZ);
    }

    @Override
    public void readSpawnData(io.netty.buffer.ByteBuf buf) {
        this.lowGravity = buf.readBoolean();
        this.motionX = buf.readDouble();
        this.motionY = buf.readDouble();
        this.motionZ = buf.readDouble();
        float h = net.minecraft.util.MathHelper.sqrt_double(this.motionX * this.motionX + this.motionZ * this.motionZ);
        this.prevRotationYaw = this.rotationYaw = (float) (Math.atan2(this.motionX, this.motionZ) * 180.0D / Math.PI);
        this.prevRotationPitch = this.rotationPitch = (float) (Math.atan2(this.motionY, h) * 180.0D / Math.PI);
    }

    /** 0.54 diagnostics: every barb hit on a living entity (the matriarch's barbs went through the player in game). */
    public static class HitLog {
        private static final java.util.Map<EntityLivingBase, Long> LAST_BARB_HIT = new java.util.WeakHashMap<EntityLivingBase, Long>();

        @SubscribeEvent
        public void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
            if (event.entityLiving.worldObj.isRemote) return;
            if (event.entityLiving instanceof EntityChiromawMatriarch) { // 0.57 diagnostics: what hurts the matriarch
                net.minecraft.entity.Entity im = event.source.getSourceOfDamage(), at = event.source.getEntity();
                cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Chiromaw matriarch attacked: %s (%s, by %s) for %.1f", event.source.getDamageType(),
                        im == null ? "-" : im.getClass().getSimpleName(), at == null ? "-" : at.getCommandSenderName(), event.ammount);
            }
            if (!(event.source.getSourceOfDamage() instanceof EntityChiromawBarb)) return;
            EntityChiromawBarb b = (EntityChiromawBarb) event.source.getSourceOfDamage();
            // 0.55 (author): the matriarch's barbs do not hurt matriarchs; each barb lands even right after another one
            // (the volley fires two barbs in the same direction at once, the second was eaten by the hurt invulnerability)
            boolean matriarchBarb = b.shootingEntity instanceof EntityChiromawMatriarch || b.shootingEntity == null;
            if (event.entityLiving instanceof EntityChiromawMatriarch && matriarchBarb) {
                event.setCanceled(true);
                return;
            }
            // only the pair: invulnerability is dropped only when the entity's last hit was a matriarch barb at most 1 tick ago;
            // the hit itself sets it to 20 again, so nothing stays switched off
            if (b.shootingEntity instanceof EntityChiromawMatriarch) {
                long now = event.entityLiving.worldObj.getTotalWorldTime(); // getTotalWorldTime
                Long last = LAST_BARB_HIT.get(event.entityLiving);
                if (last != null && now - last <= 1 && event.entityLiving.hurtResistantTime > 0) event.entityLiving.hurtResistantTime = 0; // hurtResistantTime
                LAST_BARB_HIT.put(event.entityLiving, now);
            }
            cpw.mods.fml.common.FMLLog.info("[WoDBLBackport] Chiromaw barb (age %d, shooter %s) hit %s for %.1f, hurtResistantTime %d", b.ticksExisted,
                    b.shootingEntity == null ? "none" : b.shootingEntity.getCommandSenderName(), event.entityLiving.getCommandSenderName(), event.ammount, event.entityLiving.hurtResistantTime);
        }
    }

    /** Petrify on a hit (1.12 EntityBLArrow.arrowHit, CHIROMAW_BARB). */
    public static class Events {
        @SubscribeEvent
        public void onHurt(LivingHurtEvent event) {
            if (event.entityLiving.worldObj.isRemote || !(event.source.getSourceOfDamage() instanceof EntityChiromawBarb)) return; // getSourceOfDamage
            EntityLivingBase living = event.entityLiving;
            Entity shooter = ((EntityChiromawBarb) event.source.getSourceOfDamage()).shootingEntity;
            if (shooter instanceof EntityChiromawMatriarch) event.ammount = Math.max(event.ammount, MATRIARCH_DAMAGE); // 0.55: 4 instead of ~2
            if (living instanceof IBossDisplayData || living instanceof EntityChiromawMatriarch) return;
            // 0.46 (author): instead of 1.12 Petrify, strong Slowness (III) and Weakness for 3 s
            living.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.moveSlowdown.id, 60, 2));
            living.addPotionEffect(new net.minecraft.potion.PotionEffect(net.minecraft.potion.Potion.weakness.id, 60, 0));
        }
    }
}
