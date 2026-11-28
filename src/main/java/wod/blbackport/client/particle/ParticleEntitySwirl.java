package wod.blbackport.client.particle;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.Entity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

/**
 * Port of ParticleEntitySwirl + FactoryEmberSwirl (1.12 BLParticles.EMBER_SWIRL): ParticleSwirl that follows an
 * entity, starting 1.6 blocks below it and ending at half its eye height. Sprite frames cycle like the 1.12
 * TextureAnimation: random start frame, each frame FRAME_TICKS ticks (ember_swirl.png.mcmeta frametime 6).
 */
@SideOnly(Side.CLIENT)
public class ParticleEntitySwirl extends ParticleSwirl {

    private static final int FRAME_TICKS = 6;

    protected final Entity target;
    protected double targetOffsetX, targetOffsetY, targetOffsetZ;
    private final IIcon[] frames;
    private int frame;
    private int frameTicks;

    public ParticleEntitySwirl(World world, double x, double y, double z, int maxAge, float scale, float progress,
            Entity target, IIcon[] frames) {
        super(world, x, y, z, maxAge, scale, progress);
        this.target = target;
        this.frames = frames;
        this.frame = this.rand.nextInt(frames.length);
        this.setParticleIcon(frames[this.frame]); // setParticleIcon
        this.setOffset(0.0D, -1.6D, 0.0D);
        this.updateTarget();
    }

    public void updateTarget() {
        Entity t = this.target;
        this.setTargetMotion(t.posX - t.lastTickPosX, t.posY - t.lastTickPosY, t.posZ - t.lastTickPosZ);
        this.setTarget(t.posX + this.targetOffsetX, t.posY + t.getEyeHeight() / 2.0D + this.targetOffsetY,
                t.posZ + this.targetOffsetZ);
    }

    @Override
    public void onUpdate() {
        if (!this.target.isEntityAlive()) this.setDead(); // isEntityAlive
        this.updateTarget();
        if (++this.frameTicks >= FRAME_TICKS) {
            this.frame = (this.frame + 1) % this.frames.length;
            this.frameTicks = 0;
        }
        this.setParticleIcon(this.frames[this.frame]);
        super.onUpdate();
    }

    @Override
    public int getFXLayer() { // getFXLayer: 1 = block atlas
        return 1;
    }
}
