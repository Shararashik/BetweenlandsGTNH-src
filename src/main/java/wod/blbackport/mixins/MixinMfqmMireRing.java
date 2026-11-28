package wod.blbackport.mixins;

import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import wod.blbackport.compat.MfqmMireRing;

/**
 * Ring of Mire Walking against the More Fun Quicksand Mod (WoDCompat 1.60, in the submod since 0.128; added only with MFQM): the sinking blocks of MFQM hold and pull
 * down an entity in their onEntityCollidedWithBlock (web effect, damped motion, sinking depth, muddy state). For a player
 * wearing the ring with power this handler does not run; the ring carries him up to the top of the sinking mass instead
 * (MfqmMireRing.carry), where he can walk and jump, only a little slowed. Stronger than the MFQM wading boots and life
 * jacket, which only lessen the sinking.
 */
@Mixin(targets = {
        "MoreFunQuicksandMod.main.blocks.BlockBrownClay", "MoreFunQuicksandMod.main.blocks.BlockCorruptedSand",
        "MoreFunQuicksandMod.main.blocks.BlockDenseWeb", "MoreFunQuicksandMod.main.blocks.BlockLarvae",
        "MoreFunQuicksandMod.main.blocks.BlockMeatHole", "MoreFunQuicksandMod.main.blocks.BlockMire",
        "MoreFunQuicksandMod.main.blocks.BlockMoor", "MoreFunQuicksandMod.main.blocks.BlockMorass",
        "MoreFunQuicksandMod.main.blocks.BlockMoss", "MoreFunQuicksandMod.main.blocks.BlockMud",
        "MoreFunQuicksandMod.main.blocks.BlockQuicksand", "MoreFunQuicksandMod.main.blocks.BlockSinkingClay",
        "MoreFunQuicksandMod.main.blocks.BlockSinkingWool", "MoreFunQuicksandMod.main.blocks.BlockSoftGravel",
        "MoreFunQuicksandMod.main.blocks.BlockSoftQuicksand", "MoreFunQuicksandMod.main.blocks.BlockSoftSnow",
        "MoreFunQuicksandMod.main.blocks.BlockSolidHoney", "MoreFunQuicksandMod.main.blocks.BlockSwallowingFlesh",
        "MoreFunQuicksandMod.main.blocks.BlockVoreHole", "MoreFunQuicksandMod.main.blocks.BlockWax",
        "MoreFunQuicksandMod.main.blocks.BlockWetPeat"}, remap = false)
public abstract class MixinMfqmMireRing {

    @Inject(method = "func_149670_a(Lnet/minecraft/world/World;IIILnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true, require = 1, remap = false)
    private void wodblb$ring(World w, int x, int y, int z, Entity e, CallbackInfo ci) {
        if (MfqmMireRing.carry(w, x, y, z, e)) ci.cancel();
    }
}
