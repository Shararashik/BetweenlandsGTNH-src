package thebetweenlands.mixins.early;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import com.mojang.authlib.GameProfile;

import thebetweenlands.forgeevent.BLForgeHooks;

/** WoD: was transformServerConfigurationManager. */
@Mixin(value = ServerConfigurationManager.class, priority = 1)
public abstract class MixinServerConfigurationManager {
	/**
	 * @author The Betweenlands
	 * @reason BL player creation
	 */
	@Overwrite
	public EntityPlayerMP createPlayerForUser(GameProfile profile) {
		return BLForgeHooks.createPlayerForUser((ServerConfigurationManager) (Object) this, profile);
	}
}
