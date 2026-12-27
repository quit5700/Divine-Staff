package cn.quit5700.divinestaff;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class QuickBuildHelpCompatTest {
    static final List<List<String>> PAGES=List.of(List.of("help.divine_staff.staff.craft"));
    public static class Supported {
        public static final int API_VERSION=1;
        static List<List<String>> pages; static String mod,entry,icon,title; static int order;
        public static void register(String m,int o,String e,String i,String t,List<List<String>> p) {mod=m;order=o;entry=e;icon=i;title=t;pages=p;}
    }
    public static class Future { public static final int API_VERSION=2; }
    public static class MissingMethod { public static final int API_VERSION=1; }
    public static class BadCaller {
        public static final int API_VERSION=1;
        public static void register(String m,int o,String e,String i,String t,List<List<String>> p) {throw new IllegalArgumentException("bad input");}
    }
    boolean call(boolean loaded,QuickBuildHelpCompat.ApiLookup lookup) {
        return QuickBuildHelpCompat.register(loaded,lookup,"divine_staff",100,"divine_staff","divine_staff:divine_staff","help.divine_staff.staff.title",PAGES);
    }
    @Test void absentDoesNotLoadClass() {assertFalse(call(false,()->{fail("class loaded");return null;}));}
    @Test void oldVersionWithoutHelp() {assertFalse(call(true,()->{throw new ClassNotFoundException();}));}
    @Test void futureVersion() {assertFalse(call(true,()->Future.class));}
    @Test void missingSignature() {assertFalse(call(true,()->MissingMethod.class));}
    @Test void correctRegistration() {
        assertTrue(call(true,()->Supported.class));assertEquals("divine_staff",Supported.mod);assertEquals(100,Supported.order);
        assertEquals("divine_staff",Supported.entry);assertEquals("divine_staff:divine_staff",Supported.icon);
        assertEquals("help.divine_staff.staff.title",Supported.title);assertEquals(PAGES,Supported.pages);
    }
    @Test void errorsRetainTheirCause() {assertInstanceOf(IllegalArgumentException.class,assertThrows(IllegalStateException.class,()->call(true,()->BadCaller.class)).getCause());}
    @Test void helpKeysAreResolvedInEveryLanguage() throws Exception {
        for(String lang:List.of("en_us","zh_cn","zh_tw","ja_jp","ko_kr","de_de","fr_fr","es_es")) {
            var data=com.google.gson.JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/assets/divine_staff/lang/"+lang+".json"),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for(var entry:List.of("staff.title","staff.craft","staff.open","staff.lock","staff.switch","staff.fire","staff.charge","staff.ammo","staff.bucket","armor.title","armor.craft","armor.stats","armor.enchant","armor.wear","armor.remove","armor.damage")) {
                String value=data.get("help.divine_staff."+entry).getAsString();assertFalse(value.isBlank());assertFalse(value.contains("\uFFFD"));
            }
        }
    }
}
