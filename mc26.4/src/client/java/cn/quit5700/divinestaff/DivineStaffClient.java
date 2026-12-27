package cn.quit5700.divinestaff;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public final class DivineStaffClient implements ClientModInitializer {
    private static boolean attacking;

    @Override
    public void onInitializeClient() {
        RedYarnClient.initialize();
        LocatorListScreen.register();
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER,
                DivineStaffEntities.STAFF_PROJECTILE, ThrownItemRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(DivineStaffNetworking.OpenPayload.ID, (payload, context) ->
                Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreenAndShow(new DivineStaffScreen(payload))));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) { releaseIfNeeded(); return; }
            boolean holds = client.player.getMainHandItem().is(DivineStaffMod.DIVINE_STAFF)
                    || client.player.getOffhandItem().is(DivineStaffMod.DIVINE_STAFF);
            boolean down = holds && !RedYarn.holds(client.player) && client.options.keyAttack.isDown();
            if (down != attacking) {
                attacking = down;
                ClientPlayNetworking.send(new DivineStaffNetworking.ChargePayload(down));
            }
        });
    }

    private static void releaseIfNeeded() {
        if (!attacking) return;
        attacking = false;
        ClientPlayNetworking.send(new DivineStaffNetworking.ChargePayload(false));
    }
}
