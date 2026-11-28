package wod.blbackport;

import net.minecraft.entity.Entity;
import net.minecraftforge.common.config.Configuration;

public class CommonProxy {

    public void preInit(Configuration config) {
    }

    public void init() {
    }

    /** Client only: the 1.12 BLParticles.EMBER_SWIRL around an entity. */
    public void spawnEmberSwirl(Entity entity, float scale) {
    }

    public boolean isLocalPlayer(net.minecraft.entity.player.EntityPlayer player) {
        return false;
    }

    public void updateSwarmClient(wod.blbackport.entity.EntitySwarm swarm) {
    }

    public void playGreeblingFall(wod.blbackport.entity.EntityGreeblingVolarpadFloater floater) {
    }

    public void spawnDroppingsDrips(wod.blbackport.entity.EntityChiromawDroppings e) {
    }

    public void spawnDroppingsCloud(wod.blbackport.entity.EntityChiromawDroppings e) {
    }

    public void spawnSonicScream(net.minecraft.entity.EntityLivingBase stalker, int screechingTicks) {
    }
}
