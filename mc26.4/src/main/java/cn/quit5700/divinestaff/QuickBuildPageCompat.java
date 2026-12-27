package cn.quit5700.divinestaff;

import java.lang.reflect.InvocationTargetException;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/** Optional API v1 bridge; never bundles or directly links Quick Build classes. */
public final class QuickBuildPageCompat {
    private QuickBuildPageCompat() {}
    public static boolean register(String modId, int order, String groupId, List<String> itemIds) {
        return register(FabricLoader.getInstance().isModLoaded("quick_build"),
            () -> Class.forName("cn.quit5700.quickbuild.api.Q5ItemPage"), modId, order, groupId, itemIds);
    }
    @FunctionalInterface interface ApiLookup { Class<?> load() throws ClassNotFoundException; }
    static boolean register(boolean loaded, ApiLookup lookup, String modId, int order, String groupId, List<String> itemIds) {
        if (!loaded) return false;
        final Class<?> api;
        try { api = lookup.load(); }
        catch (ClassNotFoundException missingApi) { return false; }
        try {
            if (api.getField("API_VERSION").getInt(null) != 1) return false;
            api.getMethod("register", String.class, int.class, String.class, List.class)
                .invoke(null, modId, order, groupId, itemIds);
            return true;
        } catch (InvocationTargetException failedRegistration) {
            throw new IllegalStateException("Quick Build item page registration failed", failedRegistration.getCause());
        } catch (ReflectiveOperationException unsupportedApi) {
            // A missing or incompatible optional interface must preserve the normal item tab.
            return false;
        }
    }
}
