package cn.quit5700.divinestaff;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class YarnSyncQueueTest {
    private final UUID owner=UUID.randomUUID();
    private YarnNetworking.Sync packet(int color,boolean reset,int count){
        var a=new YarnRoute.Point("minecraft:overworld",.25,65,.25);var b=new YarnRoute.Point(a.dimension(),.75,65,.25);
        return new YarnNetworking.Sync(reset,false,1,1,Collections.nCopies(count,new YarnRoute.Edge(a,b,false)),owner,color);
    }
    @Test void sevenSimultaneousColorsStayWithinTheSendBudget(){
        Deque<YarnNetworking.Sync> q=new ArrayDeque<>();
        for(int tick=0;tick<1000;tick++){
            for(int color=0;color<7;color++)YarnSyncQueue.add(q,packet(color,false,1));
            for(int i=0;i<4&&!q.isEmpty();i++)q.removeFirst();
            assertTrue(q.size()<=7);for(var p:q)assertTrue(p.edges().size()<=256);
        }
    }
    @Test void recoveryInvalidatesOnlyItsOwnPendingPackets(){
        Deque<YarnNetworking.Sync> q=new ArrayDeque<>();
        YarnSyncQueue.add(q,packet(0,false,1));YarnSyncQueue.add(q,packet(5,false,1));
        YarnSyncQueue.add(q,packet(0,true,0));assertEquals(2,q.size());
        assertEquals(5,q.getFirst().color());assertTrue(q.getLast().reset());
    }
    @Test void continuousUpdatesDoNotStarveLaterColors(){
        Deque<YarnNetworking.Sync> q=new ArrayDeque<>();int[] last=new int[7];Arrays.fill(last,-1);
        for(int tick=0;tick<1000;tick++){
            for(int color=0;color<7;color++)YarnSyncQueue.add(q,packet(color,false,1));
            for(int i=0;i<4&&!q.isEmpty();i++)last[q.removeFirst().color()]=tick;
            for(int color=0;color<7;color++)if(tick>2)assertTrue(tick-last[color]<=2,"Every color must make progress");
        }
    }
    @Test void fullPacketsAreNotOverfilledAndOpenWindowsStayFirst(){
        Deque<YarnNetworking.Sync> q=new ArrayDeque<>();
        YarnSyncQueue.add(q,packet(0,false,256));YarnSyncQueue.add(q,packet(0,false,1));assertEquals(2,q.size());
        YarnSyncQueue.add(q,new YarnNetworking.Sync(false,true,1,1,List.of(),owner,0));assertTrue(q.getFirst().open());
        assertEquals(3,q.size());
    }
}
