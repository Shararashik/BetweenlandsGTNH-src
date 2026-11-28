package thebetweenlands.client.audio.ambience.list;

import net.minecraft.util.ResourceLocation;
import thebetweenlands.event.render.FogHandler;

/** WoD: 1.12 surface ambience during dense fog (replaces the normal swamp loop while the fog lasts). */
public class DenseFogSurfaceAmbienceType extends SurfaceAmbienceType {
	@Override
	public boolean isActive() {
		return super.isActiveIgnoringFog() && FogHandler.INSTANCE.hasDenseFog();
	}

	@Override
	public ResourceLocation getSound() {
		return new ResourceLocation("thebetweenlands:ambientSwampDenseFog");
	}
}
