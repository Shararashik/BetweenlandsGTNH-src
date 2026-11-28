package thebetweenlands.client.audio.ambience.list;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import thebetweenlands.client.audio.ambience.AmbienceType;
import wod.blbackport.world.gen.mud.SludgeDungeons;

/**
 * WoD: 1.12 Sludge Worm Dungeon ambience: inside a dungeon, below its structure position, the louder the deeper (full
 * 12 blocks down), the other ambience quieter by as much. The dungeon records live on the server; this reads them from
 * the integrated server (single player and LAN host). On a dedicated server it stays silent.
 */
public class SludgeWormDungeonAmbienceType extends AmbienceType {
	private float strength;
	private int checkTicks;

	private float computeStrength() {
		EntityPlayer player = this.getPlayer();
		MinecraftServer server = MinecraftServer.getServer();
		if(server == null) return 0;
		World world = DimensionManager.getWorld(player.dimension);
		if(world == null) return 0;
		int px = (int) Math.floor(player.posX), py = (int) Math.floor(player.posY + player.getEyeHeight()), pz = (int) Math.floor(player.posZ);
		double eyeY = player.posY + player.getEyeHeight();
		for(SludgeDungeons.Dungeon d : SludgeDungeons.get(world).dungeons) {
			if(d.bounds.contains(px, py, pz) && eyeY < d.y) {
				return Math.min((float) (d.y - eyeY) / 12.0F, 1.0F);
			}
		}
		return 0;
	}

	@Override
	public boolean isActive() {
		if(this.checkTicks-- <= 0) {
			this.checkTicks = 10;
			try {
				this.strength = this.computeStrength();
			} catch(RuntimeException e) {
				this.strength = 0;
			}
		}
		return this.strength > 0.01F;
	}

	@Override
	public EnumAmbienceLayer getAmbienceLayer() {
		return EnumAmbienceLayer.LAYER1;
	}

	@Override
	public int getPriority() {
		return 5;
	}

	@Override
	public ResourceLocation getSound() {
		return new ResourceLocation("thebetweenlands:ambientSludgeWormDungeon");
	}

	@Override
	public float getVolume() {
		return this.strength;
	}

	@Override
	public float getLowerPriorityVolume() {
		return Math.max(0.0F, 1.0F - this.strength);
	}

	@Override
	public boolean stopsMusic() {
		return true;
	}
}
