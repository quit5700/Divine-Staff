package cn.quit5700.divinestaff;
import java.util.*;

/** Coalesce live updates by track so simultaneous colors do not outgrow the packet budget. */
final class YarnSyncQueue {
    private YarnSyncQueue(){}
    static void add(Deque<YarnNetworking.Sync> queue,YarnNetworking.Sync packet){
        if(packet.reset()){
            queue.removeIf(p->p.owner().equals(packet.owner())&&p.color()==packet.color());
            queue.add(packet);return;
        }
        if(packet.open()){queue.addFirst(packet);return;}
        var iterator=queue.descendingIterator();
        while(iterator.hasNext()){
            var prior=iterator.next();
            if(!prior.owner().equals(packet.owner())||prior.color()!=packet.color())continue;
            if(prior.open()||prior.token()!=packet.token()||prior.status()!=packet.status()||prior.edges().size()+packet.edges().size()>256)break;
            var edges=new ArrayList<>(prior.edges());edges.addAll(packet.edges());
            var replacement=new YarnNetworking.Sync(prior.reset(),false,packet.token(),packet.status(),List.copyOf(edges),packet.owner(),packet.color());
            // Keep its place in the queue; moving it to the tail starves later colors.
            var updated=new ArrayList<YarnNetworking.Sync>(queue.size());
            for(var pending:queue)updated.add(pending==prior?replacement:pending);
            queue.clear();queue.addAll(updated);return;
        }
        queue.add(packet);
    }
}
