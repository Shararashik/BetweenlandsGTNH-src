package wod.blbackport.compat;

import java.lang.reflect.Method;
import net.minecraftforge.common.config.Configuration;

/**
 * Client only. Brightness of Betweenlands effects while an Angelica shaderpack is in use; without a shaderpack
 * everything stays as the mod draws it.
 * - Wisp light: the mod's post shader multiplies the scene around a wisp by up to 1 + 3.5 * wisp colour
 *   (MixinBLWorldRenderHandler). Over the darker, tonemapped image of the pack this glows far too strongly.
 * - Fullbright parts (spawner crystal and other glowing models): the mod draws them with
 *   LightingUtil.setLighting(255), i.e. lightmap 238/238. Without shaders that only means "texture colour as is",
 *   but the pack treats it as block light 15 and boosts it heavily (MixinBLLightingUtil).
 */
public final class BetweenlandsShaderTweaks {

    private static float wispLight = 3.5F;
    public static float fireflyGlow = 1.0F;
    private static int fullbright = 255;

    private static boolean searched;
    private static Object irisApi;
    private static Method isShaderPackInUse;

    private BetweenlandsShaderTweaks() {}

    public static void init(Configuration config) {
        wispLight = (float) config.get("client", "Betweenlands Wisp Light With Shaderpack", 1.4D,
                "Strength of the Betweenlands wisp light while an Angelica shaderpack is in use (the mod uses 3.5). "
                        + "Lower = dimmer glow around wisps.", 0.0D, 10.0D).getDouble(1.4D);
        fireflyGlow = (float) config.get("client", "Betweenlands Firefly Light With Shaderpack", 0.3D,
                "Multiplier of the Betweenlands firefly light (the mod's post shader light, colour 3.76/2.82/1.88, radius 7) "
                        + "while an Angelica shaderpack is in use. 1.0 = as the mod. The block light of fireflies "
                        + "(\"Betweenlands Firefly Light Level\") is only used when the mod's own shaders are off.", 0.0D, 1.0D).getDouble(0.3D);
        fullbright = config.get("client", "Betweenlands Fullbright With Shaderpack", 150,
                "Light level (0-255) the Betweenlands uses for its glowing models (spawner crystal and others) while an "
                        + "Angelica shaderpack is in use. The mod uses 255 = full block and sky light, which the pack "
                        + "turns into a very bright glow.", 0, 255).getInt(150);
    }

    /** Called from MixinBLWorldRenderHandler instead of the constant 3.5. */
    /** Firefly LightSource colour component in WorldRenderHandler.renderWorld. */
    public static float fireflyGlow(float original) {
        return shaderPackInUse() ? original * fireflyGlow : original;
    }

    public static float wispLight(float original) {
        return shaderPackInUse() ? wispLight : original;
    }

    /** Called from MixinBLLightingUtil for the argument of setLighting. */
    public static int fullbright(int light) {
        return light > fullbright && shaderPackInUse() ? fullbright : light;
    }

    /**
     * Lightmap coordinate for the glowing overlays of backported mobs (1.12 LayerOverlay uses 240/240). Under a
     * shaderpack it follows the same cap as LightingUtil.setLighting: 0.9333 * fullbright.
     */
    public static float glowLightmap() {
        return shaderPackInUse() ? Math.min(240.0F, fullbright * 0.93333334F) : 240.0F;
    }

    /** True while an Angelica (Iris) shaderpack is in use. */
    public static boolean shaderPackInUse() {
        if (!searched) {
            searched = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApi = api.getMethod("getInstance").invoke(null);
                isShaderPackInUse = api.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                irisApi = null;
            }
        }
        if (irisApi == null) {
            return false;
        }
        try {
            return (Boolean) isShaderPackInUse.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
