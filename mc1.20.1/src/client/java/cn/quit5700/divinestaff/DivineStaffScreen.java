package cn.quit5700.divinestaff;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class DivineStaffScreen extends Screen {
    private final boolean mainHand;
    private final List<ItemStack> modes;
    private int selected;

    public DivineStaffScreen(DivineStaffNetworking.OpenPayload payload) {
        super(Component.translatable("screen.divine_staff.title"));
        mainHand = payload.mainHand(); modes = payload.modes(); selected = Math.max(0, Math.min(payload.selected(), modes.size() - 1));
    }

    @Override protected void init() {
        clearWidgets();
        int cx = width / 2;
        java.util.List<Integer> modeNumbers = java.util.stream.IntStream.range(0, modes.size()).boxed().toList();
        addRenderableWidget(CycleButton.<Integer>builder(this::modeLabel)
                .withValues(modeNumbers).withInitialValue(selected).displayOnlyValue()
                .create(cx - 58, height / 2 - 86, 116, 20, Component.translatable("screen.divine_staff.mode_menu"),
                        (button, value) -> select(value)));
        addRenderableWidget(Button.builder(Component.literal("<"), b -> select(selected - 1)).bounds(cx - 94, height / 2 - 62, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> select(selected + 1)).bounds(cx + 74, height / 2 - 62, 20, 20).build());
        Button plus = Button.builder(Component.literal("+"), b -> edit(0, selected, -1)).bounds(cx + 42, height / 2 - 62, 24, 20).build();
        plus.active = modes.size() < 32 && !modes.get(selected).isEmpty(); addRenderableWidget(plus);
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            int slot = row * 9 + col + 9;
            addRenderableWidget(Button.builder(Component.literal(""), b -> confirm(slot))
                    .bounds(cx - 90 + col * 20, height / 2 + 12 + row * 20, 18, 18).build());
        }
        for (int col = 0; col < 9; col++) {
            int slot = col;
            addRenderableWidget(Button.builder(Component.literal(""), b -> confirm(slot))
                    .bounds(cx - 90 + col * 20, height / 2 + 78, 18, 18).build());
        }
    }

    private Component modeLabel(int index) {
        Component label = Component.translatable("screen.divine_staff.mode", index + 1);
        ItemStack template = modes.get(index);
        if (!template.isEmpty()) label = label.copy().append(" ").append(template.getHoverName());
        return Component.literal(font.plainSubstrByWidth(label.getString(), 108));
    }

    private void confirm(int slot) {
        if (!modes.get(selected).isEmpty()) return;
        minecraft.setScreen(new ConfirmScreen(ok -> {
            if (ok) edit(3, selected, slot); else minecraft.setScreen(this);
        }, Component.translatable("screen.divine_staff.confirm_title"),
                Component.translatable("screen.divine_staff.confirm_message")));
    }

    private void select(int index) {
        selected = Math.floorMod(index, modes.size());
        edit(1, selected, -1);
    }

    private void edit(int action, int mode, int slot) {
        var buf = net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        buf.writeBoolean(mainHand); buf.writeVarInt(action); buf.writeVarInt(mode); buf.writeVarInt(slot);
        ClientPlayNetworking.send(DivineStaffNetworking.EDIT, buf);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        int cx = width / 2;
        graphics.fill(cx - 20, height / 2 - 66, cx + 20, height / 2 - 26, 0xFF303030);
        ItemStack mode = modes.get(selected);
        if (!mode.isEmpty()) {
            graphics.renderItem(mode, cx - 8, height / 2 - 54);
            graphics.renderItemDecorations(font, mode, cx - 8, height / 2 - 54);
        }
        graphics.drawCenteredString(font, Component.translatable("screen.divine_staff.inventory"), cx, height / 2 - 2, 0xFFFFFF);
        if (minecraft.player != null) {
            for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
                graphics.renderItem(minecraft.player.getInventory().getItem(row * 9 + col + 9), cx - 89 + col * 20, height / 2 + 13 + row * 20);
            for (int col = 0; col < 9; col++)
                graphics.renderItem(minecraft.player.getInventory().getItem(col), cx - 89 + col * 20, height / 2 + 79);
        }
    }
}
