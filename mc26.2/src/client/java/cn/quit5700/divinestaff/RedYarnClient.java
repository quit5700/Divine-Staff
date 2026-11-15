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
        ClientPlayNetworking.registerGlobalReceiver(YarnNetworking.Sync.ID,
                (packet, context) -> context.client().execute(() -> apply(context.client(), packet)));
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.player==null){attack=false;use=false;return;}
            boolean left=c.options.keyAttack.isDown(),right=c.options.keyUse.isDown();
            if(c.gui.screen()==null&&RedYarn.holds(c.player)){
                if(left&&!attack)sendAction(0, 0);
                if(right&&!use)sendAction(1, 0);
            }
            attack=left;use=right;
        });
        LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION.register((context, hit) -> {
            Minecraft c = Minecraft.getInstance();
            if (c.player == null) return;
            try (var collection = c.levelExtractor.collectPerFrameMainThreadGizmos()) {
                render(c, context.camera().position(), context.camera().getCullFrustum(), (a,b) -> Gizmos.line(a,b,0xFFFF2020,3f));
            }
        });
    }

    static void sendAction(int action, long token) {
        if (ClientPlayNetworking.canSend(YarnNetworking.Action.ID))
            ClientPlayNetworking.send(new YarnNetworking.Action(action, token));
    }

    private static void apply(Minecraft c, YarnNetworking.Sync packet) {
        if (packet.reset()) sections.clear();
        for (var edge : packet.edges()) {
            var key = new Section(edge.a().dimension(), floor(edge.a().x()), floor(edge.a().y()), floor(edge.a().z()));
            var section = sections.computeIfAbsent(key, ignored -> new HashMap<>());
            section.remove(new YarnRoute.Edge(edge.a(), edge.b(), !edge.dashed()));
            section.put(edge, edge);
        }
        if (packet.open()) c.setScreenAndShow(new YarnRecoverScreen(packet.token()));
    }

    private static void render(Minecraft c, Vec3 pos, net.minecraft.client.renderer.culling.Frustum frustum,
                               java.util.function.BiConsumer<Vec3,Vec3> draw) {
        if (c.player == null || c.level == null || pos == null || frustum == null || sections.isEmpty()) return;
        String dim = c.level.dimension().identifier().toString();
        int range = c.options.getEffectiveRenderDistance() * 16 + 16;
        for (var entry : sections.entrySet()) {
            var section = entry.getKey();
            if (!section.dimension.equals(dim)) continue;
            double x = section.x * 16.0, y = section.y * 16.0, z = section.z * 16.0;
            if (Math.abs(x + 8 - pos.x) > range || Math.abs(z + 8 - pos.z) > range) continue;
            if (!frustum.isVisible(new AABB(x-8,y-8,z-8,x+24,y+24,z+24))) continue;
            for (var edge : entry.getValue().values()) {
                Vec3 a = new Vec3(edge.a().x(), edge.a().y() + .035, edge.a().z());
                Vec3 b = new Vec3(edge.b().x(), edge.b().y() + .035, edge.b().z());
                if (!frustum.isVisible(new AABB(a,b).inflate(.08))) continue;
                if (!edge.dashed()) {
                    draw.accept(a,b);
                    continue;
                }
                int count = Math.max(1, (int) Math.ceil(a.distanceTo(b) / .4));
                for (int i = 0; i < count; i++)
                    draw.accept(a.lerp(b, i / (double) count), a.lerp(b, (i + .55) / count));
            }
        }
    }
    private static int floor(double coordinate) { return (int) Math.floor(coordinate / 16); }
}

