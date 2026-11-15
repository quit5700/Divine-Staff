package cn.quit5700.divinestaff;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class YarnRouteTest {
    @TempDir Path temp;
    private YarnRoute.Point p(double x,double y){return new YarnRoute.Point("minecraft:overworld",x,y,0);}
    @Test void leftClickStateMachineAndRecoveryToken(){
        var r=new YarnRoute();long token=r.token();assertTrue(r.start(p(0,1)));assertFalse(r.start(p(1,1)));
        assertNotNull(r.visit(p(1,1),false));assertTrue(r.stop());assertFalse(r.stop());assertFalse(r.start(p(2,1)));
        assertNull(r.visit(p(2,1),false));assertEquals(1,r.size());assertFalse(r.recover(token+1));assertEquals(1,r.size());
        assertTrue(r.recover(token));assertEquals(0,r.size());assertTrue(r.start(p(0,1)));assertFalse(r.recover(token));
    }
    @Test void repeatedRouteIsMergedInBothDirectionsAndAirCanUpgrade(){
        var r=new YarnRoute();r.start(p(0,1));r.visit(p(1,1),true);r.visit(p(0,1),false);
        assertEquals(1,r.size());assertTrue(r.snapshot().getFirst().dashed());
        assertNotNull(r.visit(p(1,1),false));assertEquals(1,r.size());assertFalse(r.snapshot().getFirst().dashed());
        assertNull(r.visit(p(0,1),true));assertFalse(r.snapshot().getFirst().dashed());
    }
    @Test void dimensionChangeTeleportAndRespawnNeverConnect(){
        var r=new YarnRoute();r.start(p(0,1));assertNull(r.visit(p(100,1),false));
        assertNull(r.visit(new YarnRoute.Point("minecraft:the_nether",100,1,0),false));
        r.suspend();assertNull(r.visit(p(100,1),false));assertEquals(0,r.size());
    }
    @Test void jumpingOnSameSurfaceDoesNotDuplicateAndTowerIsDashed(){
        var r=new YarnRoute();r.start(p(0,1));assertNull(r.visit(p(0,1),false));
        r.visit(p(0,2),false);assertTrue(r.snapshot().getFirst().dashed());
    }
    @Test void unicodeSaveRoundTripAndInterruptedTemporaryFile() throws Exception {
        Path file=temp.resolve("中文 路线目录/玩家路线.json");var r=new YarnRoute();r.start(p(0,1));r.visit(p(1,1),false);
        YarnRouteStore.save(file,YarnRouteStore.encode(r.status(),r.token(),r.snapshot()));
        Files.writeString(file.resolveSibling(file.getFileName()+".tmp"),"incomplete");
        var loaded=YarnRouteStore.load(file);assertEquals(r.status(),loaded.status());assertEquals(r.token(),loaded.token());assertEquals(r.snapshot(),loaded.snapshot());
        assertNull(loaded.visit(p(4,1),false));assertNotNull(loaded.visit(p(5,1),false));
    }
    @Test void malformedAndUnknownFormatsFailWithoutChangingFile() throws Exception {
        Path f=temp.resolve("坏文件.json");Files.writeString(f,"{broken");assertThrows(java.io.IOException.class,()->YarnRouteStore.load(f));assertEquals("{broken",Files.readString(f));
        Files.writeString(f,"{\"format\":99}");assertThrows(java.io.IOException.class,()->YarnRouteStore.load(f));
    }
    @Test void noUnboundedGrowthAndExistingRouteSurvivesLimit(){
        var r=new YarnRoute();r.start(p(0,1));for(int i=1;i<=YarnRoute.LIMIT+1;i++)r.visit(p(i,1),false);
        assertEquals(YarnRoute.LIMIT,r.size());assertEquals(YarnRoute.Status.STOPPED,r.status());
    }
    @Test void invalidCoordinatesRejected(){
        assertThrows(IllegalArgumentException.class,()->p(Double.NaN,1));assertThrows(IllegalArgumentException.class,()->p(1,Double.POSITIVE_INFINITY));
    }
}
