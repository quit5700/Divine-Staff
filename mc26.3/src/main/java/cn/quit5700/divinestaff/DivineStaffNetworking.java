package cn.quit5700.divinestaff;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DivineStaffNetworking {
    private static final ConcurrentHashMap<UUID, Long> CHARGE_START = new ConcurrentHashMap<>();
    private DivineStaffNetworking() {}

    public static void registerServer() {
        PayloadTypeRegistry.clientboundPlay().register(OpenPayload.ID, OpenPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(EditPayload.ID, EditPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChargePayload.ID, ChargePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EditPayload.ID, (payload, context) ->
                context.server().execute(() -> edit(context.player(), payload)));
        ServerPlayNetworking.registerGlobalReceiver(ChargePayload.ID, (payload, context) ->
                context.server().execute(() -> charge(context.player(), payload)));
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand);
        if (!staff.is(DivineStaffMod.DIVINE_STAFF)) return;
        List<ItemStack> modes = DivineStaffData.modes(staff).stream().map(ItemStack::copy).toList();
        ServerPlayNetworking.send(player, new OpenPayload(hand == InteractionHand.MAIN_HAND, DivineStaffData.selected(staff), modes));
    }

    private static void edit(ServerPlayer player, EditPayload payload) {
        InteractionHand hand = payload.mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack staff = player.getItemInHand(hand);
        if (!staff.is(DivineStaffMod.DIVINE_STAFF)) return;
        switch (payload.action) {
            case 0 -> {
                int empty = DivineStaffData.firstEmptyMode(DivineStaffData.modes(staff));
                if (empty >= 0) {
                    DivineStaffData.select(staff, empty);
                } else if (DivineStaffData.addMode(staff)) {
                    DivineStaffData.select(staff, DivineStaffData.modes(staff).size() - 1);
                }
            }
            case 1 -> DivineStaffData.select(staff, payload.mode);
            case 3 -> lockFromInventory(player, staff, payload.mode, payload.inventorySlot);
            default -> { return; }
        }
        open(player, hand);
    }

    private static void lockFromInventory(ServerPlayer player, ItemStack staff, int mode, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return;
        ItemStack source = player.getInventory().getItem(slot);
        if (source.isEmpty() || source.is(DivineStaffMod.DIVINE_STAFF)) return;
        if (DivineStaffData.lockTemplate(staff, mode, source)) {
            source.shrink(1);
            player.getInventory().setChanged();
        }
    }

    private static void charge(ServerPlayer player, ChargePayload payload) {
        if (RedYarn.holds(player)) { CHARGE_START.remove(player.getUUID()); return; }
        if (payload.pressed) {
            if (holdsStaff(player)) CHARGE_START.putIfAbsent(player.getUUID(), player.level().getGameTime());
            return;
        }
        Long start = CHARGE_START.remove(player.getUUID());
        if (start == null || !holdsStaff(player)) return;
        long ticks = Math.max(0L, player.level().getGameTime() - start);
        DivineStaffFiring.fire(player, ChargeRules.requestedShots(ticks));
    }

    private static boolean holdsStaff(ServerPlayer player) {
        return player.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF)
                || player.getOffhandItem().is(DivineStaffMod.DIVINE_STAFF);
    }

    public record ChargePayload(boolean pressed) implements CustomPacketPayload {
        public static final Type<ChargePayload> ID = new Type<>(net.minecraft.resources.Identifier.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "charge"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ChargePayload> CODEC = CustomPacketPayload.codec(
                (p, b) -> b.writeBoolean(p.pressed), b -> new ChargePayload(b.readBoolean()));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record EditPayload(boolean mainHand, int action, int mode, int inventorySlot) implements CustomPacketPayload {
        public static final Type<EditPayload> ID = new Type<>(net.minecraft.resources.Identifier.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "edit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, EditPayload> CODEC = CustomPacketPayload.codec(
                (p, b) -> { b.writeBoolean(p.mainHand); b.writeVarInt(p.action); b.writeVarInt(p.mode); b.writeVarInt(p.inventorySlot); },
                b -> new EditPayload(b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt()));
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record OpenPayload(boolean mainHand, int selected, List<ItemStack> modes) implements CustomPacketPayload {
        public static final Type<OpenPayload> ID = new Type<>(net.minecraft.resources.Identifier.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenPayload> CODEC = CustomPacketPayload.codec(OpenPayload::write, OpenPayload::read);
        private void write(RegistryFriendlyByteBuf b) {
            b.writeBoolean(mainHand); b.writeVarInt(selected); b.writeVarInt(modes.size());
            for (ItemStack mode : modes) ItemStack.OPTIONAL_STREAM_CODEC.encode(b, mode);
        }
        private static OpenPayload read(RegistryFriendlyByteBuf b) {
            boolean main = b.readBoolean(); int selected = b.readVarInt(); int count = Math.clamp(b.readVarInt(), 1, 32);
            java.util.ArrayList<ItemStack> modes = new java.util.ArrayList<>(count);
            for (int i = 0; i < count; i++) modes.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(b));
            return new OpenPayload(main, selected, List.copyOf(modes));
        }
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }
}
