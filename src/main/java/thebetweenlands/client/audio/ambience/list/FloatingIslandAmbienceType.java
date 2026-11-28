package thebetweenlands.client.audio.ambience.list;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import thebetweenlands.client.audio.ambience.AmbienceType;
import wod.blbackport.world.BiomeRaisedIsles;
import wod.blbackport.world.gen.FloatingIslands;

/**
 * WoD: 1.12 floating island ambience, louder closer to an island (full at it, silent 8 blocks away). 1.12 keeps island
 * locations; here islands are not stored, so the blocks around the player are scanned instead: in Raised Isles, any
 * block at island height (FloatingIslands.ISLAND_MIN_Y - 10 and up) within 8 blocks counts.
 */
public class FloatingIslandAmbienceType extends AmbienceType {
	private float strength;
	private int checkTicks;

	private float computeStrength() {
		EntityPlayer player = this.getPlayer();
		World world = player.worldObj;
		int px = MathHelper.floor_double(player.posX), py = MathHelper.floor_double(player.posY), pz = MathHelper.floor_double(player.posZ);
		if(BiomeRaisedIsles.instance == null || world.getBiomeGenForCoords(px, pz) != BiomeRaisedIsles.instance) return 0;
		int minY = Math.max(FloatingIslands.ISLAND_MIN_Y - 10, py - 8);
		if(py + 8 < minY) return 0;
		double best = Double.MAX_VALUE;
		for(int dx = -8; dx <= 8; dx += 2) {
			for(int dz = -8; dz <= 8; dz += 2) {
				for(int y = minY; y <= py + 8; y += 2) {
					if(!world.isAirBlock(px + dx, y, pz + dz)) {
						double dy = y - py;
						double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
						if(d < best) best = d;
					}
				}
			}
		}
		return best == Double.MAX_VALUE ? 0 : 1.0F - Math.min(1.0F, (float) best / 8.0F);
	}

	@Override
	public boolean isActive() {
		if(this.checkTicks-- <= 0) {
			this.checkTicks = 10;
			this.strength = this.computeStrength();
		}
		return this.strength > 0.01F;
	}

	@Override
	public float getVolume() {
		return this.strength;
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
		return new ResourceLocation("thebetweenlands:ambientFloatingIsland");
	}
}
