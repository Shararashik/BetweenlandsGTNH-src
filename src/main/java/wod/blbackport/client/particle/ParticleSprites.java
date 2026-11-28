package wod.blbackport.client.particle;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;
import wod.blbackport.WoDBetweenlandsBackport;

/**
 * Particle sprites in the block atlas, like the 1.12 BL ParticleTextureStitcher (which stitches into the block atlas,
 * particle layer 1). A 1.12 animated sheet with setSplitAnimations(true) becomes one icon per frame:
 * textures/blocks/particle/<name>_<frame>.png (frames cut by tools/SplitFrames.java).
 */
@SideOnly(Side.CLIENT)
public class ParticleSprites {

    /** ember_swirl.png: 3 frames of 16x16, frametime 6. */
    public static IIcon[] emberSwirl = new IIcon[3];
    /** Boulder Sprite stalactites: the 1.7.10 stalactite block textures (registerIcon returns the existing sprite). */
    public static IIcon stalactiteBottom, stalactiteMiddle;
    /** Freshwater Urchin spike particles (1.12 entity/urchin_spike). */
    public static IIcon urchinSpike;
    /** 0.142: Heavy Rain splashes (1.12 particle/rain_1..4) and the water ripple (6 frames of 32x32, frametime 2). */
    public static IIcon[] rain = new IIcon[4];
    public static IIcon[] waterRipple = new IIcon[6];

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 0) return; // getTextureType: 0 = blocks
        wod.blbackport.client.render.RenderBLItemFrame.loadModels(event.map); // 0.103: item frame models
        for (int i = 0; i < emberSwirl.length; i++) {
            emberSwirl[i] = event.map.registerIcon(WoDBetweenlandsBackport.MODID + ":particle/ember_swirl_" + i); // registerIcon
        }
        for (int i = 1; i <= 8; i++) {
            wod.blbackport.client.WeedwoodBarkVariants.ICONS[i] = event.map.registerIcon(WoDBetweenlandsBackport.MODID + ":weedwood/log_weedwood_" + i);
        }
        stalactiteBottom = event.map.registerIcon("thebetweenlands:stalacmite_bottom");
        stalactiteMiddle = event.map.registerIcon("thebetweenlands:stalacmite_middle");
        urchinSpike = event.map.registerIcon(WoDBetweenlandsBackport.MODID + ":particle/urchin_spike");
        for (int i = 0; i < rain.length; i++) rain[i] = event.map.registerIcon(WoDBetweenlandsBackport.MODID + ":particle/rain_" + (i + 1));
        for (int i = 0; i < waterRipple.length; i++) waterRipple[i] = event.map.registerIcon(WoDBetweenlandsBackport.MODID + ":particle/water_ripple_" + i);
    }
}
