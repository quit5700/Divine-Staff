package cn.quit5700.divinestaff;
import java.lang.reflect.InvocationTargetException;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/** Optional help API: absence or incompatible versions preserve normal operation. */
public final class QuickBuildHelpCompat {
    private QuickBuildHelpCompat() {}
    @FunctionalInterface interface ApiLookup { Class<?> load() throws ClassNotFoundException; }
    public static boolean register(String mod, int order, String entry, String icon, String title, List<List<String>> pages) {
        return register(FabricLoader.getInstance().isModLoaded("quick_build"),
            () -> Class.forName("cn.quit5700.quickbuild.api.Q5HelpPage"), mod, order, entry, icon, title, pages);
    }
    static boolean register(boolean loaded, ApiLookup lookup, String mod, int order, String entry, String icon, String title, List<List<String>> pages) {
        if (!loaded) return false;
        try {
            Class<?> api=lookup.load();
            if (api.getField("API_VERSION").getInt(null)!=1) return false;
            api.getMethod("register",String.class,int.class,String.class,String.class,String.class,List.class)
                .invoke(null,mod,order,entry,icon,title,pages);
            return true;
        } catch (InvocationTargetException error) {
            throw new IllegalStateException("Quick Build help registration failed",error.getCause());
        } catch (ReflectiveOperationException unsupported) {
            return false;
        }
    }
}
