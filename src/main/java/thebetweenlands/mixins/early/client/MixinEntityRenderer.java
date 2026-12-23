package thebetweenlands.mixins.early.client;

import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.EntityRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thebetweenlands.client.perspective.Perspective;
import thebetweenlands.forgeevent.BLForgeHooksClient;
import thebetweenlands.wod.EyeHeightHook;

/**
 * WoD: was transformEntityRenderer. The coremod also kept the culling frustum of renderWorld in a new field
 * {@code currentFrustum}; nothing read it, so it is gone.
 */
@Mixin(value = EntityRenderer.class, priority = 1)
public abstract class MixinEntityRenderer {
	private static final String UPDATE_RENDER_INFO = "Lnet/minecraft/client/renderer/ActiveRenderInfo;updateRenderInfo(Lnet/minecraft/entity/player/EntityPlayer;Z)V";
	private static final String SET_RENDER_PASS = "Lnet/minecraftforge/client/ForgeHooksClient;setRenderPass(I)V";

	@Shadow
	private boolean cloudFog;

	/**
	 * @author The Betweenlands
	 * @reason the camera is placed by the BL perspective
	 *
	 * The 1.62F of the vanilla body must stay a literal in this method: Mob Rewind has a required
	 * {@code @ModifyConstant} on it (eye height while clinging) and the game does not start when it is missing.
	 */
	@Overwrite
	public void orientCamera(float partialTicks) { // public: an access transformer of another mod makes the target public, an overwrite may not reduce it
		EyeHeightHook.setEyeConstant(1.62F);
		this.cloudFog = Perspective.orient(partialTicks);
	}

	// renderWorld: the viewer position (d0, d1, d2 = locals 7, 9, 11) is moved to the camera after updateRenderInfo
	@ModifyVariable(method = "renderWorld", at = @At(value = "INVOKE", target = UPDATE_RENDER_INFO, shift = At.Shift.AFTER, ordinal = 0), index = 7)
	private double thebetweenlands$cameraX(double x) {
		return x + ActiveRenderInfo.objectX;
	}

	@ModifyVariable(method = "renderWorld", at = @At(value = "INVOKE", target = UPDATE_RENDER_INFO, shift = At.Shift.AFTER, ordinal = 0), index = 9)
	private double thebetweenlands$cameraY(double y) {
		return y + ActiveRenderInfo.objectY;
	}

	@ModifyVariable(method = "renderWorld", at = @At(value = "INVOKE", target = UPDATE_RENDER_INFO, shift = At.Shift.AFTER, ordinal = 0), index = 11)
	private double thebetweenlands$cameraZ(double z) {
		return z + ActiveRenderInfo.objectZ;
	}

	@Inject(method = "renderWorld", at = @At(value = "INVOKE", target = SET_RENDER_PASS, shift = At.Shift.AFTER, ordinal = 0, remap = false))
	private void thebetweenlands$preRenderEntities(float partialTicks, long finishTime, CallbackInfo ci) {
		BLForgeHooksClient.postPreRenderEntitiesEvent();
	}

	@Inject(method = "renderWorld", at = @At(value = "INVOKE", target = SET_RENDER_PASS, shift = At.Shift.AFTER, ordinal = 1, remap = false))
	private void thebetweenlands$postRenderEntities(float partialTicks, long finishTime, CallbackInfo ci) {
		BLForgeHooksClient.postPostRenderEntitiesEvent();
	}

	/** After {@code mc.pointedEntity = null}: BL may cancel the rest of the pick. */
	@Inject(method = "getMouseOver", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;pointedEntity:Lnet/minecraft/entity/Entity;", opcode = 181, ordinal = 0, shift = At.Shift.AFTER), cancellable = true)
	private void thebetweenlands$mouseOver(float partialTicks, CallbackInfo ci) {
		if (BLForgeHooksClient.getMouseOverHook()) ci.cancel();
	}

	@Inject(method = "renderHand", at = @At("RETURN"))
	private void thebetweenlands$postRenderHand(float partialTicks, int pass, CallbackInfo ci) {
		BLForgeHooksClient.postRenderHandEvent(partialTicks, pass);
	}
}
