package cn.quit5700.divinestaff;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.*;

public final class RedYarnClient {
    private static final YarnView view=new YarnView();
    private static boolean attack,use;
    private RedYarnClient(){}
    public static void initialize(){
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{view.clear();attack=false;use=false;});
        ClientPlayNetworking.registerGlobalReceiver(YarnNetworking.SYNC, (c, handler, buffer, sender) -> {
            YarnNetworking.Sync update = YarnNetworking.Sync.read(buffer);
            c.execute(() -> apply(c, update));
        });
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.player==null){attack=false;use=false;return;}
            boolean left=c.options.keyAttack.isDown(),right=c.options.keyUse.isDown();
            if(c.screen==null&&RedYarn.holds(c.player)){
                if(left&&!attack)sendAction(0, 0);
                if(right&&!use)sendAction(1, 0);
            }
            attack=left;use=right;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context ->
                draw(context.matrixStack(), context.consumers(), context.camera().getPosition(), context.frustum()));
    }

    private static void draw(PoseStack stack, net.minecraft.client.renderer.MultiBufferSource buffers, Vec3 camera,
                             net.minecraft.client.renderer.culling.Frustum frustum) {
        if (stack == null || buffers == null) return;
        render(Minecraft.getInstance(), camera, frustum, (a,b,color) -> {
            VertexConsumer out = buffers.getBuffer(RenderType.lines());
            Vec3 direction = b.subtract(a).normalize();
            vertex(out, stack.last(), a.subtract(camera), direction,color);
            vertex(out, stack.last(), b.subtract(camera), direction,color);
        });
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 point, Vec3 direction,int color) {
        float x = (float) point.x, y = (float) point.y, z = (float) point.z;
        out.vertex(pose.pose(), x, y, z).color((color>>16)&255,(color>>8)&255,color&255,255)
                .normal(pose.normal(), (float) direction.x, (float) direction.y, (float) direction.z).endVertex();
    }

    static void sendAction(int action,long token){
        var p=Minecraft.getInstance().player;if(p!=null)sendAction(action,token,RedYarn.heldColor(p));
    }
    static void sendAction(int action, long token,int color) {
        if (!ClientPlayNetworking.canSend(YarnNetworking.ACTION)) return;
        var buffer = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        buffer.writeVarInt(action);
        buffer.writeLong(token);
        buffer.writeVarInt(color);
        ClientPlayNetworking.send(YarnNetworking.ACTION, buffer);
    }

    private static void apply(Minecraft c, YarnNetworking.Sync packet) {
        view.apply(packet.owner(),packet.color(),packet.reset(),packet.edges());
        if (packet.open()) c.setScreen(new YarnRecoverScreen(packet.token(),packet.color()));
    }

    @FunctionalInterface private interface LineDrawer { void accept(Vec3 a,Vec3 b,int color); }
    private static void render(Minecraft c, Vec3 pos, net.minecraft.client.renderer.culling.Frustum frustum,
                               LineDrawer draw) {
        if (c.player == null || c.level == null || pos == null || frustum == null || view.sections().isEmpty()) return;
        String dim = c.level.dimension().location().toString();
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
