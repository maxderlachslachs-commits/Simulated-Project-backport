package foundry.veil.api.compat;

import java.lang.reflect.Method;

/**
 * Minimal backport shim for Veil's Iris compatibility hook.
 *
 * <p>On Forge 1.20.1 Iris is shipped as Oculus, which keeps Iris' public API
 * ({@code net.irisshaders.iris.api.v0.IrisApi}). Neither Oculus nor Iris is a compile dependency of
 * the common module, so the API is reached reflectively and every lookup failure reads as "no Iris".
 * Callers that only ever see {@code false} take the plain-render branch, which is the pre-shim
 * behaviour.</p>
 */
public final class IrisCompat {

    private static final String IRIS_API = "net.irisshaders.iris.api.v0.IrisApi";

    private static final Class<?> API_CLASS = findApi();

    private static volatile Method isShaderPackInUse;

    private IrisCompat() {
    }

    private static Class<?> findApi() {
        try {
            return Class.forName(IRIS_API, false, IrisCompat.class.getClassLoader());
        } catch (final ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    /**
     * @return whether Iris (Oculus) is installed
     */
    public static boolean isLoaded() {
        return API_CLASS != null;
    }

    /**
     * @return whether Iris (Oculus) is installed and currently rendering with a shader pack
     */
    public static boolean isPackInUse() {
        if (API_CLASS == null) {
            return false;
        }

        try {
            Method method = isShaderPackInUse;
            if (method == null) {
                method = API_CLASS.getMethod("isShaderPackInUse");
                isShaderPackInUse = method;
            }
            return (boolean) method.invoke(API_CLASS.getMethod("getInstance").invoke(null));
        } catch (final ReflectiveOperationException | RuntimeException | LinkageError e) {
            return false;
        }
    }
}
