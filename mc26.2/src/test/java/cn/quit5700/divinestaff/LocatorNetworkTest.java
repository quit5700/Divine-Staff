package cn.quit5700.divinestaff;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocatorNetworkTest {
    @Test void preservesLongNamesCoordinatesAndTheSelectedAnimal() {
        var animal = UUID.randomUUID();
        var action = new LocatorNetwork.Action(animal, true);
        var row = new LocatorNetwork.Row(animal, "minecraft:zombie_nautilus", "珊瑚僵尸鹦鹉螺",
                "minecraft:overworld", -29_999_996, -59, 29_999_996, true);
        var snapshot = new LocatorNetwork.Snapshot(true, true, true, false, List.of(row));
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            snapshot.write(buffer);
            action.write(buffer);
            assertEquals(snapshot, LocatorNetwork.Snapshot.read(buffer));
            assertEquals(action, LocatorNetwork.Action.read(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test void rejectsMoreRowsThanOneBatch() {
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (int i = 0; i < 4; i++) buffer.writeBoolean(false);
            buffer.writeVarInt(LocatorNetwork.BATCH_SIZE + 1);
            assertThrows(IllegalArgumentException.class, () -> LocatorNetwork.Snapshot.read(buffer));
        } finally {
            buffer.release();
        }
    }
}
