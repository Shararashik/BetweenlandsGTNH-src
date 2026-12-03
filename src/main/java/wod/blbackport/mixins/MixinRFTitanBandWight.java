package wod.blbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * WoD (wod.20, was WoDCompat 1.72; RiftFlux): ItemTitanBand.isTitanBandPassenger (LegendGear inside RiftFlux) treats on the client every living
 * entity riding a player as lifted by the Titan Band (the client does not have the TitanLift tag), and RiftFlux's
 * MixinEntity_TntCarry then places it above the player's head (updateCarriedPosition) instead of Entity's own rider
 * position. The Betweenlands wight rides the player in its possession attack and its head has to circle the face,
 * so it is never a Titan Band passenger.
 */
@Mixin(targets = "net.nmccoy.legendgear.legacy.items.ItemTitanBand", remap = false)
public abstract class MixinRFTitanBandWight {

    @Inject(method = "isTitanBandPassenger", at = @At("HEAD"), cancellable = true, remap = false)
    private static void wodblb$notWight(EntityPlayer player, Entity passenger, CallbackInfoReturnable<Boolean> cir) {
        if (passenger != null && "thebetweenlands.entities.mobs.EntityWight".equals(passenger.getClass().getName())) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }
}
