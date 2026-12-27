package cn.quit5700.divinestaff;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;

final class LocatorNetwork {
    static final int BATCH_SIZE = 32;
    static final ResourceLocation ACTION = new ResourceLocation(DivineStaffMod.MOD_ID, "locator_action_v1");
    static final ResourceLocation SYNC = new ResourceLocation(DivineStaffMod.MOD_ID, "locator_sync_v1");

    private LocatorNetwork() {}

    static void register() {
        ServerPlayNetworking.registerGlobalReceiver(ACTION, (server, player, handler, buffer, sender) -> {
            Action action = Action.read(buffer);
            server.execute(() -> PetLocator.act(player, action));
        });
    }

    static boolean canSend(ServerPlayer player) {
        return ServerPlayNetworking.canSend(player, SYNC);
    }

    static void send(ServerPlayer player, Snapshot snapshot) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        snapshot.write(buffer);
        ServerPlayNetworking.send(player, SYNC, buffer);
    }

    record Action(UUID animal, boolean recall)  {
        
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

    record Snapshot(boolean first, boolean last, boolean open, boolean close, List<Row> rows)  {
        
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
