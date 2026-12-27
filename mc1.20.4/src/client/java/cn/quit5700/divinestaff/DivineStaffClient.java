package cn.quit5700.divinestaff;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public final class DivineStaffClient implements ClientModInitializer {
    private static boolean attacking;

    @Override
    public void onInitializeClient() {
        RedYarnClient.initialize();
        LocatorListScreen.register();
        EntityRendererRegistry.register(DivineStaffEntities.STAFF_PROJECTILE, ThrownItemRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(DivineStaffNetworking.OPEN, (client, handler, buf, sender) -> {
            boolean main = buf.readBoolean(); int selected = buf.readVarInt(); int count = Math.max(1, Math.min(32, buf.readVarInt()));
            java.util.ArrayList<net.minecraft.world.item.ItemStack> modes = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) modes.add(buf.readItem());
            var payload = new DivineStaffNetworking.OpenPayload(main, selected, java.util.List.copyOf(modes));
            client.execute(() -> client.setScreen(new DivineStaffScreen(payload)));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) { releaseIfNeeded(); return; }
            boolean holds = client.player.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF)
                    || client.player.getOffhandItem().is(DivineStaffMod.DIVINE_STAFF);
            boolean down = holds && !RedYarn.holds(client.player) && client.options.keyAttack.isDown();
            if (down != attacking) {
                attacking = down;
                var buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create(); buf.writeBoolean(down);
                ClientPlayNetworking.send(DivineStaffNetworking.CHARGE, buf);
            }
        });
    }

    private static void releaseIfNeeded() {
        if (!attacking) return;
        attacking = false;
        var buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create(); buf.writeBoolean(false);
        ClientPlayNetworking.send(DivineStaffNetworking.CHARGE, buf);
    }
}
