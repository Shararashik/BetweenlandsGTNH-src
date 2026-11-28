package thebetweenlands.mixins.early.client;

import net.minecraft.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import thebetweenlands.client.perspective.Perspective;

/** WoD: was transformEntity (Entity.setAngles exists only on the client in 1.7.10). */
@Mixin(value = Entity.class, priority = 1)
public abstract class MixinEntity {
	/**
	 * @author The Betweenlands
	 * @reason BL perspectives turn the camera
	 */
	@Overwrite
	public void setAngles(float yaw, float pitch) {
		Perspective.setAngles((Entity) (Object) this, yaw, pitch);
	}
}
