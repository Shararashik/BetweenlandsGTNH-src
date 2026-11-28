package thebetweenlands.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTracker;
import net.minecraft.entity.EntityTrackerEntry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import thebetweenlands.entities.SuperbEntityTrackerEntry;

/** WoD: was transformEntityTracker (every tracker entry is a SuperbEntityTrackerEntry). */
@Mixin(value = EntityTracker.class, priority = 1)
public abstract class MixinEntityTracker {
	@Redirect(method = "addEntityToTracker(Lnet/minecraft/entity/Entity;IIZ)V", at = @At(value = "NEW", target = "net/minecraft/entity/EntityTrackerEntry"))
	private EntityTrackerEntry thebetweenlands$newEntry(Entity entity, int range, int frequency, boolean velocity) {
		return new SuperbEntityTrackerEntry(entity, range, frequency, velocity);
	}
}
