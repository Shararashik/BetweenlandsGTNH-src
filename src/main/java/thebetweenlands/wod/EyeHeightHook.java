package thebetweenlands.wod;

import cpw.mods.fml.common.FMLLog;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * WoD: from WoDCompat (EyeHeightHook + MixinPerspectiveFirstPerson), called by PerspectiveFirstPerson.orient.
 * BL replaces EntityRenderer.orientCamera, so the eye offset mixins of other mods never apply to the camera.
 * Runs the eye offset through the handlers that WitcheryExtras and AquaAcrobatics merge into
 * EntityRenderer, in the order they run on vanilla code. Their names carry a generated prefix
 * ("localvar$bdf000$aquaacrobatics$getEyeHeight"), so they are found by suffix. A missing mod is skipped.
 */
public final class EyeHeightHook {

    private static Method witcheryExtras;
    private static Method aquaAcrobatics;
    private static float eyeConstant = 1.62F;
    private static boolean searched;

    private EyeHeightHook() {}

    /**
     * The 1.62 in "viewer.yOffset - 1.62F". The overwritten orientCamera passes it in before the perspective runs, so a
     * &#64;ModifyConstant on orientCamera (Mob Rewind: eye height while the player clings to a ceiling) still applies.
     */
    public static void setEyeConstant(float value) {
        eyeConstant = value;
    }

    public static float eyeConstant() {
        return eyeConstant;
    }

    private static void search(Object renderer) {
        if (!searched) {
            searched = true;
            witcheryExtras = find(renderer, "$WitcheryExtras$applyOffset");
            aquaAcrobatics = find(renderer, "$aquaacrobatics$getEyeHeight");
        }
    }

    public static float adjust(float eye) {
        Object renderer = Minecraft.getMinecraft().entityRenderer;
        if (renderer == null) {
            return eye;
        }
        search(renderer);
        if (witcheryExtras != null) {
            try {
                eye = (Float) witcheryExtras.invoke(renderer, eye);
            } catch (Exception e) {
                FMLLog.warning("[Betweenlands] WitcheryExtras eye handler failed: %s", e);
                witcheryExtras = null;
            }
        }
        if (aquaAcrobatics != null) {
            try {
                eye = (Float) aquaAcrobatics.invoke(renderer, eye);
            } catch (Exception e) {
                FMLLog.warning("[Betweenlands] AquaAcrobatics eye handler failed: %s", e);
                aquaAcrobatics = null;
            }
        }
        return eye;
    }

    private static Method find(Object renderer, String suffix) {
        for (Method method : renderer.getClass().getDeclaredMethods()) {
            Class<?>[] params = method.getParameterTypes();
            if (method.getName().endsWith(suffix) && params.length == 1
                    && params[0] == float.class && method.getReturnType() == float.class) {
                method.setAccessible(true);
                FMLLog.info("[Betweenlands] Eye handler found: %s", method.getName());
                return method;
            }
        }
        FMLLog.info("[Betweenlands] No eye handler ending in %s", suffix);
        return null;
    }
}
