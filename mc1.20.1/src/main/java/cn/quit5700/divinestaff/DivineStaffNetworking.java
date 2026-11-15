package cn.quit5700.divinestaff;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DivineStaffNetworking {
    public static final ResourceLocation OPEN = new ResourceLocation(DivineStaffMod.MOD_ID, "open");
    public static final ResourceLocation EDIT = new ResourceLocation(DivineStaffMod.MOD_ID, "edit");
    public static final ResourceLocation CHARGE = new ResourceLocation(DivineStaffMod.MOD_ID, "charge");
    private static final ConcurrentHashMap<UUID, Long> CHARGE_START = new ConcurrentHashMap<>();
    private DivineStaffNetworking() {}

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(EDIT, (server, player, handler, buf, sender) -> {
            EditPayload payload = new EditPayload(buf.readBoolean(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
            server.execute(() -> edit(player, payload));
        });
        ServerPlayNetworking.registerGlobalReceiver(CHARGE, (server, player, handler, buf, sender) -> {
            boolean pressed = buf.readBoolean(); server.execute(() -> charge(player, pressed));
        });
    }

    public static void open(ServerPlayer player, InteractionHand hand) {
        ItemStack staff = player.getItemInHand(hand); if (!staff.is(DivineStaffMod.DIVINE_STAFF)) return;
        List<ItemStack> modes = DivineStaffData.modes(staff);
        FriendlyByteBuf b = PacketByteBufs.create(); b.writeBoolean(hand == InteractionHand.MAIN_HAND);
        b.writeVarInt(DivineStaffData.selected(staff)); b.writeVarInt(modes.size());
        for (ItemStack mode : modes) b.writeItem(mode);
        ServerPlayNetworking.send(player, OPEN, b);
    }

    private static void edit(ServerPlayer player, EditPayload p) {
        InteractionHand hand = p.mainHand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack staff = player.getItemInHand(hand); if (!staff.is(DivineStaffMod.DIVINE_STAFF)) return;
        if (p.action == 0 && !DivineStaffData.selectedTemplate(staff).isEmpty() && DivineStaffData.addMode(staff))
            DivineStaffData.select(staff, DivineStaffData.modes(staff).size() - 1);
        else if (p.action == 1) DivineStaffData.select(staff, p.mode);
        else if (p.action == 3 && p.inventorySlot >= 0 && p.inventorySlot < player.getInventory().getContainerSize()) {
            ItemStack source = player.getInventory().getItem(p.inventorySlot);
            if (!source.isEmpty() && !source.is(DivineStaffMod.DIVINE_STAFF) && DivineStaffData.lockTemplate(staff, p.mode, source)) {
                source.shrink(1); player.getInventory().setChanged();
            }
        }
        open(player, hand);
    }

    private static void charge(ServerPlayer player, boolean pressed) {
        if (RedYarn.holds(player)) { CHARGE_START.remove(player.getUUID()); return; }
        if (pressed) { if (holdsStaff(player)) CHARGE_START.putIfAbsent(player.getUUID(), player.level().getGameTime()); return; }
        Long start = CHARGE_START.remove(player.getUUID()); if (start == null || !holdsStaff(player)) return;
        DivineStaffFiring.fire(player, ChargeRules.requestedShots(Math.max(0L, player.level().getGameTime() - start)));
    }
    private static boolean holdsStaff(ServerPlayer p) { return p.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF) || p.getOffhandItem().is(DivineStaffMod.DIVINE_STAFF); }
    public record EditPayload(boolean mainHand, int action, int mode, int inventorySlot) {}
    public record OpenPayload(boolean mainHand, int selected, List<ItemStack> modes) {}
}
