package cn.quit5700.divinestaff;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class QuickBuildPageCompatTest {
    private final List<String> items=List.of("divine_staff:divine_staff","divine_staff:veil_chestplate");
    public static class Supported {
        public static final int API_VERSION=1;
        static List<String> got; static String mod,group; static int sort;
        public static void register(String m,int o,String g,List<String> ids) { mod=m;sort=o;group=g;got=ids; }
    }
    public static class Future { public static final int API_VERSION=2; }
    public static class MissingMethod { public static final int API_VERSION=1; }
    public static class Invalid {
        public static final int API_VERSION=1;
        public static void register(String m,int o,String g,List<String> ids) { throw new IllegalArgumentException("invalid ids"); }
    }
    @Test void missingModNeverLoadsItsClasses() {
        assertFalse(QuickBuildPageCompat.register(false,()->{fail("optional class loaded without mod");return null;},"divine_staff",100,"tools",items));
    }
    @Test void olderModWithoutApiFallsBack() {
        assertFalse(QuickBuildPageCompat.register(true,()->{throw new ClassNotFoundException();},"divine_staff",100,"tools",items));
    }
    @Test void futureApiFallsBack() {
        assertFalse(QuickBuildPageCompat.register(true,()->Future.class,"divine_staff",100,"tools",items));
    }
    @Test void incompatibleSignatureFallsBack() {
        assertFalse(QuickBuildPageCompat.register(true,()->MissingMethod.class,"divine_staff",100,"tools",items));
    }
    @Test void apiReceivesBothActualIdsAndOrder() {
        assertTrue(QuickBuildPageCompat.register(true,()->Supported.class,"divine_staff",100,"tools",items));
        assertEquals(items,Supported.got);assertEquals("divine_staff",Supported.mod);assertEquals("tools",Supported.group);assertEquals(100,Supported.sort);
    }
    @Test void callerErrorsAreNotSilentlySwallowed() {
        var error=assertThrows(IllegalStateException.class,()->QuickBuildPageCompat.register(true,()->Invalid.class,"divine_staff",100,"tools",items));
        assertInstanceOf(IllegalArgumentException.class,error.getCause());
    }
}
