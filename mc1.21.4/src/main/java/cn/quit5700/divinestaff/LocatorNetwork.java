package cn.quit5700.divinestaff;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

final class LocatorNetwork {
    static final int BATCH_SIZE = 32;
    

    private LocatorNetwork() {}

    static void register() {
        PayloadTypeRegistry.playC2S().register(Action.ID, Action.CODEC);
        PayloadTypeRegistry.playS2C().register(Snapshot.ID, Snapshot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Action.ID,
                (action, context) -> context.server().execute(() -> PetLocator.act(context.player(), action)));
    }

    static boolean canSend(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, Snapshot.ID);
    }

    static void send(ServerPlayer player, Snapshot snapshot) {
        ServerPlayNetworking.send(player, snapshot);
    }

    record Action(UUID animal, boolean recall) implements CustomPacketPayload {
        public static final Type<Action> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "locator_action_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> CODEC = CustomPacketPayload.codec(Action::write, Action::read);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
        void write(FriendlyByteBuf buffer) {
            buffer.writeUUID(animal);
            buffer.writeBoolean(recall);
        }
        static Action read(FriendlyByteBuf buffer) {
            return new Action(buffer.readUUID(), buffer.readBoolean());
        }
    }

    record Row(UUID animal, String type, String name, String dimension, int x, int y, int z, boolean lastSeen) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeUUID(animal);
            buffer.writeUtf(type);
            buffer.writeBoolean(name != null);
            if (name != null) buffer.writeUtf(name);
            buffer.writeUtf(dimension);
            buffer.writeInt(x);
            buffer.writeInt(y);
            buffer.writeInt(z);
            buffer.writeBoolean(lastSeen);
        }
        static Row read(FriendlyByteBuf buffer) {
            return new Row(buffer.readUUID(), buffer.readUtf(), buffer.readBoolean() ? buffer.readUtf() : null,
                    buffer.readUtf(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readBoolean());
        }
    }

    record Snapshot(boolean first, boolean last, boolean open, boolean close, List<Row> rows) implements CustomPacketPayload {
        public static final Type<Snapshot> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "locator_sync_v1"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> CODEC = CustomPacketPayload.codec(Snapshot::write, Snapshot::read);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
        void write(FriendlyByteBuf buffer) {
            buffer.writeBoolean(first);
            buffer.writeBoolean(last);
            buffer.writeBoolean(open);
            buffer.writeBoolean(close);
            buffer.writeVarInt(rows.size());
            for (Row row : rows) row.write(buffer);
        }
        static Snapshot read(FriendlyByteBuf buffer) {
            boolean first = buffer.readBoolean();
            boolean last = buffer.readBoolean();
            boolean open = buffer.readBoolean();
            boolean close = buffer.readBoolean();
            int count = buffer.readVarInt();
            if (count < 0 || count > BATCH_SIZE) throw new IllegalArgumentException("Invalid locator snapshot");
            List<Row> rows = new ArrayList<>(count);
            for (int i = 0; i < count; i++) rows.add(Row.read(buffer));
            return new Snapshot(first, last, open, close, List.copyOf(rows));
        }
    }
}
