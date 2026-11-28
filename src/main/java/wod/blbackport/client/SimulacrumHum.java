package wod.blbackport.client;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;
import wod.blbackport.WoDBetweenlandsBackport;
import wod.blbackport.block.Simulacrum;

/**
 * 0.132 (author, instead of glowing eyes): an awake simulacrum hums, quiet and low (the 1.12 Betweenlands portal sound
 * an octave down, looped), heard within 16 blocks, fading in and out.
 */
@SideOnly(Side.CLIENT)
public class SimulacrumHum {

    private final Map<Simulacrum.Tile, Hum> playing = new HashMap<Simulacrum.Tile, Hum>();

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        Entity view = mc.renderViewEntity;
        if (view == null || mc.theWorld == null) { this.playing.clear(); return; }
        java.util.List<Simulacrum.Tile> near = Simulacrum.workingNear(view.worldObj, view.posX, view.posY, view.posZ, 20.0D);
        for (Simulacrum.Tile t : near) {
            Hum h = this.playing.get(t);
            if (h == null || h.isDonePlaying()) { // isDonePlaying
                h = new Hum(t);
                this.playing.put(t, h);
                mc.getSoundHandler().playSound(h); // getSoundHandler().playSound
            }
        }
        java.util.Iterator<Map.Entry<Simulacrum.Tile, Hum>> it = this.playing.entrySet().iterator();
        while (it.hasNext()) if (it.next().getValue().isDonePlaying()) it.remove();
    }

    static class Hum extends MovingSound {
        private final Simulacrum.Tile tile;

        Hum(Simulacrum.Tile t) {
            super(new ResourceLocation(WoDBetweenlandsBackport.MODID, "simulacrum.hum"));
            this.tile = t;
            this.repeat = true; // repeat
            this.field_147665_h = 0;
            this.volume = 0.01F;
            this.field_147663_c = 0.6F; // pitch: lower
            this.xPosF = t.xCoord + 0.5F;
            this.yPosF = t.yCoord + 0.5F;
            this.zPosF = t.zCoord + 0.5F;
        }

        @Override
        public void update() { // update
            Entity view = Minecraft.getMinecraft().renderViewEntity;
            boolean on = !this.tile.isInvalid() && this.tile.working() && view != null
                    && view.getDistanceSq(this.xPosF, this.yPosF, this.zPosF) < 20 * 20;
            float target = on ? 1.0F : 0.0F; // 0.133: louder (0.35 was not heard)
            if (this.volume < target) this.volume = Math.min(target, this.volume + 0.05F);
            else if (this.volume > target) this.volume = Math.max(0.0F, this.volume - 0.05F);
            if (!on && this.volume <= 0.0F) this.donePlaying = true; // donePlaying
        }
    }
}
