package thebetweenlands.mixins.early.client;

import net.minecraft.client.gui.GuiScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thebetweenlands.event.debugging.DebugHandlerClient;

/** WoD: was transformGuiScreen (BL debug keys also work with a GUI open). */
@Mixin(value = GuiScreen.class, priority = 1)
public abstract class MixinGuiScreen {
	@Inject(method = "handleInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;handleKeyboardInput()V", shift = At.Shift.AFTER))
	private void thebetweenlands$debugKeys(CallbackInfo ci) {
		DebugHandlerClient.INSTANCE.onKeyInput(null);
	}
}
