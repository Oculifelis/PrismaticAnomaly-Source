package com.oculifelis.prismaticanomaly.client.shader;

import java.lang.reflect.Method;

public final class IrisCompat {
    private static boolean initialized = false;
    private static Object irisApiInstance = null;
    private static Method isShaderPackInUseMethod = null;

    private static void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Method getInstance = apiClass.getMethod("getInstance");
            irisApiInstance = getInstance.invoke(null);
            isShaderPackInUseMethod = apiClass.getMethod("isShaderPackInUse");
        } catch (Throwable ignored) {
            irisApiInstance = null;
            isShaderPackInUseMethod = null;
        }
    }

    public static boolean isShaderPackActive() {
        init();
        if (irisApiInstance == null || isShaderPackInUseMethod == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(isShaderPackInUseMethod.invoke(irisApiInstance));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private IrisCompat() {}
}
