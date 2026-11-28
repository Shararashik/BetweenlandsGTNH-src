package thebetweenlands.mixins.early.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.GameSettings;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thebetweenlands.client.perspective.Perspective;
import thebetweenlands.event.debugging.DebugHandlerClient;
import thebetweenlands.forgeevent.BLForgeHooksClient;

/** WoD: was transformMinecraft. Priority 1: applied before every other mixin, as the coremod ran before them. */
@Mixin(value = Minecraft.class, priority = 1)
public abstract class MixinMinecraft {
	@Shadow
	private int leftClickCounter;

	@Inject(method = "startGame", at = @At("TAIL"))
	private void thebetweenlands$finishedStarting(CallbackInfo ci) {
		DebugHandlerClient.onMinecraftFinishedStarting();
	}

	/** {@code if (insideOpaqueBlock) thirdPersonView = 0} -> the BL perspective for that case. */
	@Redirect(method = "runGameLoop", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;thirdPersonView:I", opcode = 181 /* PUTFIELD */))
	private void thebetweenlands$insideOpaque(GameSettings settings, int value) {
		settings.thirdPersonView = Perspective.getInsideOpaqueBlockView();
	}

	/** F5: {@code ++thirdPersonView} -> the BL perspective cycle. */
	@Redirect(method = "runTick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;thirdPersonView:I", opcode = 181, ordinal = 0))
	private void thebetweenlands$cyclePerspective(GameSettings settings, int value) {
		settings.thirdPersonView = Perspective.cyclePerspective();
	}

	/** F5: {@code if (thirdPersonView > 2) thirdPersonView = 0} is dropped, as the coremod did (BL may have more perspectives). */
	@Redirect(method = "runTick", at = @At(value = "FIELD", target = "Lnet/minecraft/client/settings/GameSettings;thirdPersonView:I", opcode = 181, ordinal = 1))
	private void thebetweenlands$noPerspectiveWrap(GameSettings settings, int value) {
	}

	/**
	 * @author The Betweenlands
	 * @reason BL attack input (handlePlayerAttackInput)
	 */
	@Overwrite
	public void func_147116_af() { // public: other mods may widen the target, an overwrite may not reduce it
		this.leftClickCounter = BLForgeHooksClient.handlePlayerAttackInput(this.leftClickCounter);
	}

	/**
	 * @author The Betweenlands
	 * @reason BL block breaking input
	 */
	@Overwrite
	public void func_147115_a(boolean leftClick) {
		this.leftClickCounter = BLForgeHooksClient.handleBlockBreakingInput(leftClick, this.leftClickCounter);
	}
}
