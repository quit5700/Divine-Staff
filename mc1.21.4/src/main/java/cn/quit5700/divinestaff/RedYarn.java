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
    public static final java.util.List<Item> ITEMS=registerColors();
    private static java.util.List<Item> registerColors(){
        var list=new java.util.ArrayList<Item>();list.add(ITEM);
        for(var color:YarnColor.values())if(color!=YarnColor.RED){
            var id=ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID,color.itemId());list.add(Registry.register(BuiltInRegistries.ITEM,id,new RedYarnItem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM,id)).stacksTo(1))));
        }return java.util.List.copyOf(list);
    }
    private record Track(UUID owner,int color){}
    private static final Map<Track,Session> sessions=new LinkedHashMap<>();
    private static final Map<UUID,Deque<YarnNetworking.Sync>> outgoing=new HashMap<>();
    private static ExecutorService writer;
    private static final Map<Path,Future<?>> pendingSaves=new ConcurrentHashMap<>();
    private static MinecraftServer server;
    private static final System.Logger LOG=System.getLogger("divine_staff.yarn");
    private static final class Session {
        YarnRoute route;Path file;Track track;boolean dirty,failed;long lastAction=-100;int ticks;
        java.util.concurrent.atomic.AtomicBoolean retry=new java.util.concurrent.atomic.AtomicBoolean();
    }
    public static boolean holds(net.minecraft.world.entity.player.Player p){return heldColor(p)>=0;}
    public static int heldColor(net.minecraft.world.entity.player.Player p){
        for(int i=0;i<ITEMS.size();i++)if(p.getMainHandItem().is(ITEMS.get(i)))return i;
        for(int i=0;i<ITEMS.size();i++)if(p.getOffhandItem().is(ITEMS.get(i)))return i;
        return -1;
    }
    public static void initialize(){
        YarnNetworking.register();
        ServerLifecycleEvents.SERVER_STARTED.register(s->{server=s;sessions.clear();outgoing.clear();pendingSaves.clear();
            writer=Executors.newSingleThreadExecutor(task->{Thread t=new Thread(task,"yarn-save");t.setDaemon(true);return t;});loadAll();});
        ServerLifecycleEvents.SERVER_STOPPING.register(s->{for(var v:sessions.values())save(v);if(writer!=null){writer.shutdown();try{writer.awaitTermination(30,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{sessions.clear();outgoing.clear();server=null;});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,s)->{
            var p=handler.player;if(!YarnNetworking.canSend(p))return;for(int color=0;color<7;color++)session(p,color);
            var q=outgoing.computeIfAbsent(p.getUUID(),k->new ArrayDeque<>());
            for(var v:sessions.values())snapshot(q,v);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,s)->{
            outgoing.remove(handler.player.getUUID());
            for(var v:sessions.values())if(v.track.owner.equals(handler.player.getUUID())){v.route.suspend();save(v);}
        });
        ServerTickEvents.END_SERVER_TICK.register(s->{for(ServerPlayer p:s.getPlayerList().getPlayers())tick(p);});
        AttackBlockCallback.EVENT.register((p,l,h,pos,dir)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        AttackEntityCallback.EVENT.register((p,l,h,e,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p,l,h,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p,l,h,e,hit)->holds(p)?InteractionResult.FAIL:InteractionResult.PASS);
    }
    private static Path directory(){return server.getWorldPath(LevelResource.ROOT).resolve("data/divine_staff/red_yarn");}
    private static Path file(Track track){return directory().resolve(track.owner+(track.color==0?"":"_"+YarnColor.at(track.color).name)+".json");}
    private static Session load(Track key){
        return sessions.computeIfAbsent(key,id->{Session v=new Session();v.track=id;v.file=file(id);
            try{var pending=pendingSaves.remove(v.file);if(pending!=null)pending.get();v.route=YarnRouteStore.load(v.file);}
            catch(Exception e){v.failed=true;v.route=new YarnRoute();LOG.log(System.Logger.Level.ERROR,"Route load failed; original retained: "+v.file,e);}
            return v;});
    }
    private static void loadAll(){
        if(!Files.isDirectory(directory()))return;
        try(var files=Files.list(directory())){
            files.filter(p->p.getFileName().toString().endsWith(".json")).sorted().forEach(p->{
                String stem=p.getFileName().toString().replaceFirst("\\.json$","");
                try{String[] parts=stem.split("_",2);UUID owner=UUID.fromString(parts[0]);int color=0;
                    if(parts.length==2){color=-1;for(var c:YarnColor.values())if(c.name.equals(parts[1]))color=c.ordinal();if(color<0)return;}
                    load(new Track(owner,color));
                }catch(IllegalArgumentException ignored){/* Not one of this mod's route filenames. */}
            });
        }catch(Exception e){LOG.log(System.Logger.Level.ERROR,"Unable to enumerate saved yarn routes",e);}
    }
    private static Session session(ServerPlayer p,int color){return load(new Track(p.getUUID(),color));}
    private static YarnNetworking.Sync packet(Session v,boolean reset,boolean open,List<YarnRoute.Edge> edges){
        return new YarnNetworking.Sync(reset,open,v.route.token(),v.route.status().ordinal(),List.copyOf(edges),v.track.owner,v.track.color);
    }
    private static void snapshot(Deque<YarnNetworking.Sync> q,Session v){
        q.add(packet(v,true,false,List.of()));var edges=v.route.snapshot();
        for(int i=0;i<edges.size();i+=256)q.add(packet(v,false,false,edges.subList(i,Math.min(i+256,edges.size()))));
    }
    private static void broadcast(Session v,boolean reset,List<YarnRoute.Edge> edges){
        for(var p:server.getPlayerList().getPlayers()){
            if(!YarnNetworking.canSend(p))continue;
            var q=outgoing.computeIfAbsent(p.getUUID(),k->new ArrayDeque<>());
            YarnSyncQueue.add(q,packet(v,reset,false,edges));
        }
    }
    public static void action(ServerPlayer p,YarnNetworking.Action action){
        if(server==null||!holds(p)||p.isSpectator()||!p.isAlive())return;
        int color=action.color();if(color<0||color>=7||color!=heldColor(p))return;
        Session v=session(p,color);if(v.failed){message(p,"load_error");return;}
        long now=p.level().getGameTime();if(action.action()!=2&&now-v.lastAction<5)return;v.lastAction=now;
        if(action.action()==1){outgoing.computeIfAbsent(p.getUUID(),k->new ArrayDeque<>()).addFirst(packet(v,false,true,List.of()));return;}
        if(action.action()==2){if(v.route.recover(action.token())){v.dirty=true;broadcast(v,true,List.of());save(v);message(p,"recovered");}return;}
        if(action.action()!=0)return;
        if(v.route.status()==YarnRoute.Status.READY){
            HitResult hit=p.pick(6.0,0,false);if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK||block.getDirection()!=net.minecraft.core.Direction.UP){message(p,"ground");return;}
            v.route.start(sample(p).point());message(p,"started");
        }else if(v.route.stop())message(p,"stopped");else return;
        v.dirty=true;broadcast(v,false,List.of());save(v);
    }
    private static String dimension(ServerPlayer p){return p.level().dimension().location().toString();}
    private static void tick(ServerPlayer p){
        for(int color=0;color<7;color++){
            Session v=session(p,color);
            if(!v.failed&&v.route.status()==YarnRoute.Status.RECORDING){
                if(!p.isAlive()||p.isSpectator())v.route.suspend();
                else{var sample=sample(p);var edge=v.route.visit(sample.point(),sample.dashed());
                    if(edge!=null){v.dirty=true;broadcast(v,false,List.of(edge));}
                    if(v.route.status()==YarnRoute.Status.STOPPED){v.dirty=true;broadcast(v,false,List.of());message(p,"limit");}
                }
            }
            if(++v.ticks%200==0)save(v);
        }
        var q=outgoing.get(p.getUUID());
        if(q!=null)for(int i=0;i<4&&!q.isEmpty()&&YarnNetworking.canSend(p);i++)YarnNetworking.send(p,q.removeFirst());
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
    private static void message(ServerPlayer p,String key){p.displayClientMessage(Component.translatable("message.divine_staff.yarn."+key),true);}
}
