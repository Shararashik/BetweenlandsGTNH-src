package wod.blbackport.content;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.block.Block;
import net.minecraftforge.event.entity.player.UseHoeEvent;
import thebetweenlands.blocks.BLBlockRegistry;
import wod.blbackport.WoDBetweenlandsBackport;

/** 1.12: a hoe turns Coarse Swamp Dirt into Swamp Dirt (public named class, see BackportWoods.TarBucketReturn). */
public final class CoarseDirtHoe {

    @SubscribeEvent
    public void onHoe(UseHoeEvent event) {
        if (event.getResult() != Event.Result.DEFAULT || event.world.getBlock(event.x, event.y, event.z) != WoDBetweenlandsBackport.coarseSwampDirt)
            return;
        if (!event.world.isAirBlock(event.x, event.y + 1, event.z)) return;
        Block dirt = BLBlockRegistry.swampDirt;
        event.world.playSoundEffect(event.x + 0.5, event.y + 0.5, event.z + 0.5, dirt.stepSound.getStepResourcePath(), // step sound
                (dirt.stepSound.getVolume() + 1.0F) / 2.0F, dirt.stepSound.getPitch() * 0.8F);
        if (!event.world.isRemote) event.world.setBlock(event.x, event.y, event.z, dirt);
        event.setResult(Event.Result.ALLOW);
    }
}
