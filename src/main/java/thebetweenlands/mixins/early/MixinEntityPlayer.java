package thebetweenlands.mixins.early;

import net.minecraft.entity.player.EntityPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import thebetweenlands.forgeevent.BLForgeHooks;

/** WoD: was TheBetweenlandsClassTransformer.transformEntityPlayer (body replaced by the BL hook). */
@Mixin(value = EntityPlayer.class, priority = 1)
public abstract class MixinEntityPlayer {
	/**
	 * @author The Betweenlands
	 * @reason PlayerEventGetHurtSound
	 */
	@Overwrite
	protected String getHurtSound() {
		return BLForgeHooks.onPlayerGetHurtSound((EntityPlayer) (Object) this);
	}
}
