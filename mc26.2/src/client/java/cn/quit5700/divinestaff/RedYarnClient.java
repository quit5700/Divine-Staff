package cn.quit5700.divinestaff;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.*;

public final class RedYarnClient {
    private static final YarnView view=new YarnView();
    private static boolean attack,use;
    private RedYarnClient(){}
    public static void initialize(){
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{view.clear();attack=false;use=false;});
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
                render(c, context.camera().position(), context.camera().getCullFrustum(), (a,b,color) -> Gizmos.line(a,b,color,3f));
            }
        });
    }

    static void sendAction(int action,long token){
        var p=Minecraft.getInstance().player;if(p!=null)sendAction(action,token,RedYarn.heldColor(p));
    }
    static void sendAction(int action, long token,int color) {
        if (ClientPlayNetworking.canSend(YarnNetworking.Action.ID))
            ClientPlayNetworking.send(new YarnNetworking.Action(action, token,color));
    }

    private static void apply(Minecraft c, YarnNetworking.Sync packet) {
        view.apply(packet.owner(),packet.color(),packet.reset(),packet.edges());
        if (packet.open()) c.setScreenAndShow(new YarnRecoverScreen(packet.token(),packet.color()));
    }

    @FunctionalInterface private interface LineDrawer { void accept(Vec3 a,Vec3 b,int color); }
    private static void render(Minecraft c, Vec3 pos, net.minecraft.client.renderer.culling.Frustum frustum,
                               LineDrawer draw) {
        if (c.player == null || c.level == null || pos == null || frustum == null || view.sections().isEmpty()) return;
        String dim = c.level.dimension().identifier().toString();
        int range = c.options.getEffectiveRenderDistance() * 16 + 16;
        for (var entry : view.sections().entrySet()) {
            var section = entry.getKey();
            if (!section.dimension().equals(dim)) continue;
            double x = section.x() * 16.0, y = section.y() * 16.0, z = section.z() * 16.0;
            if (Math.abs(x + 8 - pos.x) > range || Math.abs(z + 8 - pos.z) > range) continue;
            if (!frustum.isVisible(new AABB(x-8,y-8,z-8,x+24,y+24,z+24))) continue;
            for (var edge : entry.getValue().values()) {
                if(!view.visible(edge,c.level.getGameTime()))continue;
                Vec3 a = new Vec3(edge.a().x(), edge.a().y() + .035, edge.a().z());
                Vec3 b = new Vec3(edge.b().x(), edge.b().y() + .035, edge.b().z());
                if (!frustum.isVisible(new AABB(a,b).inflate(.08))) continue;
                if (!edge.dashed()) {
                    draw.accept(a,b,YarnColor.at(edge.color()).argb);
                    continue;
                }
                int count = Math.max(1, (int) Math.ceil(a.distanceTo(b) / .4));
                for (int i = 0; i < count; i++)
                    draw.accept(a.lerp(b, i / (double) count), a.lerp(b, (i + .55) / count),YarnColor.at(edge.color()).argb);
            }
        }
    }
    private static int floor(double coordinate) { return (int) Math.floor(coordinate / 16); }
}

