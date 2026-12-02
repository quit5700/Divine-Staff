package cn.quit5700.divinestaff;

import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public final class YarnNetworking {
    private YarnNetworking(){}
    public static boolean canSend(net.minecraft.server.level.ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, Sync.ID);
    }
    public static void send(net.minecraft.server.level.ServerPlayer player, Sync update) {
        ServerPlayNetworking.send(player, update);
    }
    public static void register(){
        PayloadTypeRegistry.playC2S().register(Action.ID,Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Sync.ID,Sync.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.ID,(p,c)->c.server().execute(()->RedYarn.action(c.player(),p)));
    }
    public record Action(int action,long token,int color) implements CustomPacketPayload {
        public Action(int action,long token){this(action,token,0);}
        public static final Type<Action> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID,"yarn_action_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Action> CODEC=CustomPacketPayload.codec(
            (p,b)->{b.writeVarInt(p.action);b.writeLong(p.token);b.writeVarInt(p.color);},b->new Action(b.readVarInt(),b.readLong(),b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type(){return ID;}
    }
    public record Sync(boolean reset,boolean open,long token,int status,List<YarnRoute.Edge> edges,UUID owner,int color) implements CustomPacketPayload {
        public static final Type<Sync> ID=new Type<>(ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID,"yarn_sync_v2"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Sync> CODEC=CustomPacketPayload.codec(Sync::write,Sync::read);
        private void write(RegistryFriendlyByteBuf b){
            b.writeUUID(owner);b.writeVarInt(color);b.writeBoolean(reset);b.writeBoolean(open);b.writeLong(token);b.writeVarInt(status);b.writeVarInt(edges.size());
            for(var e:edges){b.writeUtf(e.a().dimension(),128);b.writeDouble(e.a().x());b.writeDouble(e.a().y());b.writeDouble(e.a().z());
                b.writeDouble(e.b().x());b.writeDouble(e.b().y());b.writeDouble(e.b().z());b.writeBoolean(e.dashed());}
        }
        private static Sync read(RegistryFriendlyByteBuf b){
            UUID owner=b.readUUID();int color=b.readVarInt();YarnColor.at(color);
            boolean reset=b.readBoolean(),open=b.readBoolean();long token=b.readLong();int status=b.readVarInt(),count=b.readVarInt();
            if(count<0||count>256||status<0||status>2)throw new IllegalArgumentException("Invalid route packet");
            List<YarnRoute.Edge> list=new ArrayList<>();
            for(int i=0;i<count;i++){String dim=b.readUtf(128);var a=new YarnRoute.Point(dim,b.readDouble(),b.readDouble(),b.readDouble());
                var end=new YarnRoute.Point(dim,b.readDouble(),b.readDouble(),b.readDouble());if(a.distance2(end)>64)throw new IllegalArgumentException("Invalid route edge");list.add(new YarnRoute.Edge(a,end,b.readBoolean()));}
            return new Sync(reset,open,token,status,List.copyOf(list),owner,color);
        }
        @Override public Type<? extends CustomPacketPayload> type(){return ID;}
    }
}
