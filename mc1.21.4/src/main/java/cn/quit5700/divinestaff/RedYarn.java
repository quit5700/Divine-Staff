package cn.quit5700.divinestaff;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;

public final class RedYarn {
    public static final ResourceLocation ID=ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID,"red_yarn");
    public static final Item ITEM=Registry.register(BuiltInRegistries.ITEM,ID,new RedYarnItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, ID)).stacksTo(1)));
    private static final Map<UUID,Session> sessions=new HashMap<>();
    private static ExecutorService writer;
    private static final Map<Path,Future<?>> pendingSaves=new ConcurrentHashMap<>();
    private static MinecraftServer server;
    private static final System.Logger LOG=System.getLogger("divine_staff.red_yarn");
    private static final class Session {
        YarnRoute route;Path file;boolean dirty,failed;long lastAction=-100;int ticks;
        java.util.concurrent.atomic.AtomicBoolean retry=new java.util.concurrent.atomic.AtomicBoolean();
        Deque<YarnNetworking.Sync> outgoing=new ArrayDeque<>();
    }
    public static boolean holds(net.minecraft.world.entity.player.Player p){return p.getMainHandItem().is(ITEM)||p.getOffhandItem().is(ITEM);}
    public static void initialize(){
        YarnNetworking.register();
        ServerLifecycleEvents.SERVER_STARTED.register(s->{server=s;sessions.clear();pendingSaves.clear();writer=Executors.newSingleThreadExecutor(task -> { Thread thread = new Thread(task, "red-yarn-save"); thread.setDaemon(true); return thread; });});
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{for(var v:sessions.values())save(v);if(writer!=null){writer.shutdown();try{writer.awaitTermination(30,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{sessions.clear();server=null;});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,s)->session(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,s)->{Session v=sessions.remove(handler.player.getUUID());if(v!=null)save(v);});
        ServerTickEvents.END_SERVER_TICK.register(s->{for(ServerPlayer p:s.getPlayerList().getPlayers())tick(p);});
        AttackBlockCallback.EVENT.register((p,l,h,pos,dir)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((p,l,h,e,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p,l,h,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p,l,h,e,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
    }
    private static Session session(ServerPlayer p){
        return sessions.computeIfAbsent(p.getUUID(),id->{Session v=new Session();v.file=server.getWorldPath(LevelResource.ROOT).resolve("data/divine_staff/red_yarn/"+id+".json");
            try{var pending=pendingSaves.remove(v.file);if(pending!=null)pending.get();v.route=YarnRouteStore.load(v.file);}catch(Exception e){v.failed=true;v.route=new YarnRoute();LOG.log(System.Logger.Level.ERROR,"Route load failed; original retained: "+v.file,e);message(p,"load_error");}
            queue(v,true,false,List.of());var edges=v.route.snapshot();
            for(int i=0;i<edges.size();i+=256)queue(v,false,false,edges.subList(i,Math.min(i+256,edges.size())));return v;});
    }
    private static void queue(Session v,boolean reset,boolean open,List<YarnRoute.Edge> edges){v.outgoing.add(new YarnNetworking.Sync(reset,open,v.route.token(),v.route.status().ordinal(),List.copyOf(edges)));}
    public static void action(ServerPlayer p,YarnNetworking.Action action){
        if(server==null||!holds(p)||p.isSpectator()||!p.isAlive())return;
        Session v=session(p);if(v.failed){message(p,"load_error");return;}
        long now=p.level().getGameTime();if(action.action()!=2 && now-v.lastAction<5)return;v.lastAction=now;
        if(action.action()==1){queue(v,false,true,List.of());return;}
        if(action.action()==2){if(v.route.recover(action.token())){v.dirty=true;v.outgoing.clear();queue(v,true,false,List.of());save(v);message(p,"recovered");}return;}
        if(action.action()!=0)return;
        if(v.route.status()==YarnRoute.Status.READY){
            HitResult hit=p.pick(6.0,0,false);if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK||block.getDirection()!=net.minecraft.core.Direction.UP){message(p,"ground");return;}
            v.route.start(sample(p).point());message(p,"started");
        }else if(v.route.stop())message(p,"stopped");else return;
        v.dirty=true;queue(v,false,false,List.of());save(v);
    }
    private static String dimension(ServerPlayer p){return p.level().dimension().location().toString();}
    private static void tick(ServerPlayer p){
        Session v=session(p);
        if(!v.failed&&v.route.status()==YarnRoute.Status.RECORDING){
            if(!p.isAlive()||p.isSpectator())v.route.suspend();
            else {
                var sample=sample(p);
                var e=v.route.visit(sample.point(),sample.dashed());
                if(e!=null){v.dirty=true;queue(v,false,false,List.of(e));}
                if(v.route.status()==YarnRoute.Status.STOPPED){v.dirty=true;queue(v,false,false,List.of());message(p,"limit");}
            }
        }
        // Bound login sync to at most four small packets per tick.
        for(int i=0;i<4&&!v.outgoing.isEmpty()&&YarnNetworking.canSend(p);i++)YarnNetworking.send(p,v.outgoing.removeFirst());
        if(++v.ticks%200==0)save(v);
    }
    public record Sample(YarnRoute.Point point,boolean dashed){}
    public static Sample sample(ServerPlayer p){
        Vec3 feet=p.position();
        BlockHitResult hit=p.level().clip(new ClipContext(feet.add(0,.15,0),feet.add(0,-2.0,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p));
        boolean ground=hit.getType()==HitResult.Type.BLOCK;
        return new Sample(YarnRoute.Point.snap(dimension(p),feet.x,ground?hit.getLocation().y:feet.y,feet.z),!ground);
    }
    private static void save(Session v){
        if((!v.dirty&&!v.retry.getAndSet(false))||v.failed||writer==null)return;v.dirty=false;
        var status=v.route.status();long token=v.route.token();var edges=v.route.snapshot();Path file=v.file;
        pendingSaves.put(file,writer.submit(()->{try{YarnRouteStore.save(file,YarnRouteStore.encode(status,token,edges));}
            catch(Exception e){v.retry.set(true);LOG.log(System.Logger.Level.ERROR,"Route save failed: "+file,e);}}));
    }
    private static void message(ServerPlayer p,String key){p.displayClientMessage(Component.translatable("message.divine_staff.yarn."+key), true);}
}

