package cn.quit5700.divinestaff;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.*;

public final class RedYarnClient {
    private record Section(String dimension,int x,int y,int z){}
    private static final Map<Section,Map<YarnRoute.Edge,YarnRoute.Edge>> sections=new HashMap<>();
    private static boolean attack,use;
    private RedYarnClient(){}
    public static void initialize(){
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{sections.clear();attack=false;use=false;});
        ClientPlayNetworking.registerGlobalReceiver(YarnNetworking.Sync.ID,(packet,context)->context.client().execute(()->{
            if(packet.reset())sections.clear();
            for(var e:packet.edges()){
                var key=new Section(e.a().dimension(),floor(e.a().x()),floor(e.a().y()),floor(e.a().z()));
                var map=sections.computeIfAbsent(key,k->new HashMap<>());
                map.remove(new YarnRoute.Edge(e.a(),e.b(),true));map.remove(new YarnRoute.Edge(e.a(),e.b(),false));map.put(e,e);
            }
            if(packet.open())context.client().setScreenAndShow(new YarnRecoverScreen(packet.token()));
        }));
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.player==null){attack=false;use=false;return;}
            boolean left=c.options.keyAttack.isDown(),right=c.options.keyUse.isDown();
            if(c.gui.screen()==null&&RedYarn.holds(c.player)){
                if(left&&!attack)ClientPlayNetworking.send(new YarnNetworking.Action(0,0));
                if(right&&!use)ClientPlayNetworking.send(new YarnNetworking.Action(1,0));
            }
            attack=left;use=right;
        });
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context,hit)->{
            var c=Minecraft.getInstance();if(c.player==null)return;
            String dim=context.level().dimension().identifier().toString();var camera=context.camera();Vec3 pos=camera.position();
            int range=c.options.getEffectiveRenderDistance()*16+16;var frustum=camera.getCullFrustum();
            try(var collector=c.levelExtractor.collectPerFrameMainThreadGizmos()){
                for(var entry:sections.entrySet()){
                    var s=entry.getKey();if(!s.dimension.equals(dim))continue;
                    double x=s.x*16.0,y=s.y*16.0,z=s.z*16.0;
                    if(Math.abs(x+8-pos.x)>range||Math.abs(z+8-pos.z)>range)continue;
                    if(!frustum.isVisible(new AABB(x-8,y-8,z-8,x+24,y+24,z+24)))continue;
                    for(var e:entry.getValue().values()){
                        Vec3 a=new Vec3(e.a().x(),e.a().y()+.035,e.a().z()),b=new Vec3(e.b().x(),e.b().y()+.035,e.b().z());
                        if(!frustum.isVisible(new AABB(a,b).inflate(.08)))continue;
                        if(e.dashed()){
                            double length=a.distanceTo(b);int n=Math.max(1,(int)Math.ceil(length/.4));
                            for(int i=0;i<n;i++)Gizmos.line(a.lerp(b,i/(double)n),a.lerp(b,(i+.55)/n),0xFFFF2020,3f);
                        }else Gizmos.line(a,b,0xFFFF2020,3f);
                    }
                }
            }
        });
    }
    private static int floor(double v){return (int)Math.floor(v/16);}
}

