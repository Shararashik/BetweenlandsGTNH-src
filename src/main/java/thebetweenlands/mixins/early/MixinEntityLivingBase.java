package thebetweenlands.mixins.early;

import net.minecraft.entity.EntityLivingBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import thebetweenlands.forgeevent.BLForgeHooks;

/** WoD: was transformEntityLivingBase: the Forge hook in setRevengeTarget is replaced by the BL one (LivingSetRevengeTargetEvent). */
@Mixin(value = EntityLivingBase.class, priority = 1)
public abstract class MixinEntityLivingBase {
	@Redirect(method = "setRevengeTarget", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingSetAttackTarget(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/entity/EntityLivingBase;)V", remap = false))
	private void thebetweenlands$setRevengeTarget(EntityLivingBase entity, EntityLivingBase target) {
		BLForgeHooks.onLivingSetRevengeTarget(entity, target);
	}
}
