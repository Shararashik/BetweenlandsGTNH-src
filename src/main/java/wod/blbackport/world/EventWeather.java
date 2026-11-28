package wod.blbackport.world;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import thebetweenlands.decay.DecayManager;
import thebetweenlands.entities.mobs.EntitySporeling;
import thebetweenlands.world.WorldProviderBetweenlands;
import wod.blbackport.entity.dungeon.EntitySplodeshroom;

/**
 * 0.141, what 1.12 adds to the Betweenlands events (1.7.10 already has the events themselves, the Blood Sky sky, fog,
 * ambience and roar, the Heavy Rain puddles and their spawn entries):
 * - Blood Sky: a naturally spawned Sporeling carries a Splodeshroom on its back (1.12 EntitySporeling.onInitialSpawn), if
 *   the shroom fits there (no liquid, no blocks). The 1.7.10 Betweenlands spawner fires Forge's SpecialSpawn after adding
 *   the mob to the world.
 * - Heavy Rain: a player under the open sky decays faster (1.12 PlayerDecayHandler: + the decay base speed a tick, as much
 *   as walking 0.25 blocks a tick; water adds 2.75 times that). 1.7.10 decay is an exhaustion of 0.0024 a tick, 0.0038 in
 *   water, so the 1.12 rain share is 0.0014 / 2.75 = 0.0005 a tick (Heavy Rain Decay).
 */
public class EventWeather {

    public static boolean sporelingShrooms = true;
    public static float rainDecay = 0.0005F;

    public static void loadConfig(Configuration config) {
        sporelingShrooms = config.getBoolean("Blood Sky Sporeling Splodeshrooms", "spawning", true,
                "During the Blood Sky, naturally spawned Sporelings carry a Splodeshroom (1.12).");
        rainDecay = config.getFloat("Heavy Rain Decay", "general", 0.0005F, 0.0F, 0.1F,
                "Extra decay exhaustion a tick for a player under the open sky during Heavy Rain (1.12). Betweenlands 1.7.10 adds 0.0024 a tick, 0.0038 in water. 0 = off.");
    }

    @SubscribeEvent
    public void onSpecialSpawn(LivingSpawnEvent.SpecialSpawn event) {
        World w = event.world;
        if (!sporelingShrooms || w.isRemote || !(event.entityLiving instanceof EntitySporeling) || !(w.provider instanceof WorldProviderBetweenlands)) return;
        if (!wod.blbackport.block.Simulacrum.eventActive(w, "bloodSky")) return;
        EntitySporeling s = (EntitySporeling) event.entityLiving;
        EntitySplodeshroom shroom = new EntitySplodeshroom(w);
        shroom.setLocationAndAngles(s.posX, s.posY, s.posZ, w.rand.nextFloat() * 360.0F, 0.0F);
        if (w.isAnyLiquid(shroom.boundingBox) || !w.getCollidingBoundingBoxes(shroom, shroom.boundingBox).isEmpty()) return; // isAnyLiquid, getCollidingBoundingBoxes
        shroom.onSpawnWithEgg(null);
        w.spawnEntityInWorld(shroom);
        shroom.mountEntity(s); // mountEntity
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        EntityPlayer p = event.player;
        if (rainDecay <= 0.0F || event.phase != TickEvent.Phase.END || p.worldObj.isRemote || p.ridingEntity != null) return;
        World w = p.worldObj;
        if (!(w.provider instanceof WorldProviderBetweenlands) || !DecayManager.isDecayEnabled(p)) return;
        if (!wod.blbackport.block.Simulacrum.eventActive(w, "heavyRain")) return;
        if (!w.canBlockSeeTheSky(MathHelper.floor_double(p.posX), MathHelper.floor_double(p.posY), MathHelper.floor_double(p.posZ))) return; // canBlockSeeTheSky
        DecayManager.getDecayStats(p).addExhaustion(rainDecay);
    }
}
