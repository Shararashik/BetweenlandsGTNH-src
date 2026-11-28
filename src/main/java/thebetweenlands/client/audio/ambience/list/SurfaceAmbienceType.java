package thebetweenlands.client.audio.ambience.list;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import thebetweenlands.client.audio.ambience.AmbienceType;
import thebetweenlands.world.WorldProviderBetweenlands;

public class SurfaceAmbienceType extends AmbienceType {
	@Override
	public boolean isActive() {
		// WoD: in dense fog the 1.12 dense fog loop plays instead (DenseFogSurfaceAmbienceType)
		return this.isActiveIgnoringFog() && !thebetweenlands.event.render.FogHandler.INSTANCE.hasDenseFog();
	}

	protected boolean isActiveIgnoringFog() {
		return this.getPlayer().posY > WorldProviderBetweenlands.CAVE_START;
	}

	@Override
	public EnumAmbienceLayer getAmbienceLayer() {
		return EnumAmbienceLayer.LAYER1;
	}

	@Override
	public int getPriority() {
		return 0;
	}

	@Override
	public ResourceLocation getSound() {
		return new ResourceLocation("thebetweenlands:ambientSwamp");
	}
}
