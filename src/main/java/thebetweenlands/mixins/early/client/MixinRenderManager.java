package thebetweenlands.mixins.early.client;

import net.minecraft.client.renderer.entity.RenderManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thebetweenlands.client.perspective.Perspective;

/** WoD: was transformRenderManager. */
@Mixin(value = RenderManager.class, priority = 1)
public abstract class MixinRenderManager {
	@Inject(method = "cacheActiveRenderInfo", at = @At("TAIL"))
	private void thebetweenlands$cache(CallbackInfo ci) {
		Perspective.cacheActiveRenderInfo();
	}
}
