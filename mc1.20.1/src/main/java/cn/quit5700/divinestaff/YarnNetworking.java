package cn.quit5700.divinestaff;

import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class YarnNetworking {
    public static final ResourceLocation ACTION = new ResourceLocation(DivineStaffMod.MOD_ID, "yarn_action");
    public static final ResourceLocation SYNC = new ResourceLocation(DivineStaffMod.MOD_ID, "yarn_sync");

    private YarnNetworking() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buffer, sender) -> {
            Action action = new Action(buffer.readVarInt(), buffer.readLong());
            server.execute(() -> RedYarn.action(player, action));
        });
    }

    public static boolean canSend(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, SYNC);
    }

    public static void send(ServerPlayer player, Sync update) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        update.write(buffer);
        ServerPlayNetworking.send(player, SYNC, buffer);
    }

    public record Action(int action, long token) {}

    public record Sync(boolean reset, boolean open, long token, int status, List<YarnRoute.Edge> edges) {
        private void write(FriendlyByteBuf b){
            b.writeBoolean(reset);b.writeBoolean(open);b.writeLong(token);b.writeVarInt(status);b.writeVarInt(edges.size());
            for(var e:edges){b.writeUtf(e.a().dimension(),128);b.writeDouble(e.a().x());b.writeDouble(e.a().y());b.writeDouble(e.a().z());
                b.writeDouble(e.b().x());b.writeDouble(e.b().y());b.writeDouble(e.b().z());b.writeBoolean(e.dashed());}
        }
        static Sync read(FriendlyByteBuf b){
            boolean reset=b.readBoolean(),open=b.readBoolean();long token=b.readLong();int status=b.readVarInt(),count=b.readVarInt();
            if(count<0||count>256||status<0||status>2)throw new IllegalArgumentException("Invalid route packet");
            List<YarnRoute.Edge> list=new ArrayList<>();
            for(int i=0;i<count;i++){String dim=b.readUtf(128);var a=new YarnRoute.Point(dim,b.readDouble(),b.readDouble(),b.readDouble());
                var end=new YarnRoute.Point(dim,b.readDouble(),b.readDouble(),b.readDouble());list.add(new YarnRoute.Edge(a,end,b.readBoolean()));}
            return new Sync(reset,open,token,status,List.copyOf(list));
        }
    }
}
