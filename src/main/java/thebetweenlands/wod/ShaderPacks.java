package thebetweenlands.wod;

import java.lang.reflect.Method;

/**
 * WoD: is an Angelica (Iris) shaderpack in use. Read through the public Iris API by reflection, so the mod does not
 * depend on Angelica.
 */
public final class ShaderPacks {

    private static boolean searched;
    private static Object irisApi;
    private static Method isShaderPackInUse;

    private ShaderPacks() {
    }

    public static boolean inUse() {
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
        if (irisApi == null) return false;
        try {
            return (Boolean) isShaderPackInUse.invoke(irisApi);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
