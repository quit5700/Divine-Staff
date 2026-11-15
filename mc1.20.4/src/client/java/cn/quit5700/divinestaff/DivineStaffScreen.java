package cn.quit5700.divinestaff;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class DivineStaffScreen extends Screen {
    private final boolean mainHand;
    private final List<ItemStack> modes;
    private int selected;
    private StaffUiLayout layout;
    private boolean choosingMode;
    private int page;
    private int pendingSlot = -1;
    private boolean awaitingServer;

    public DivineStaffScreen(DivineStaffNetworking.OpenPayload payload) {
        super(Component.translatable("screen.divine_staff.title"));
        mainHand = payload.mainHand();
        modes = payload.modes();
        selected = CompatMath.clamp(payload.selected(), 0, modes.size() - 1);
        page = selected / StaffUiLayout.MODES_PER_PAGE;
    }

    @Override protected void init() {
        clearWidgets();
        layout = pendingSlot >= 0
                ? StaffUiLayout.confirmation(width, height, font.split(tr("confirm_message"), 160).size(), font.lineHeight)
                : StaffUiLayout.centered(width, height);
        int x = layout.left(), y = layout.top();
        if (pendingSlot >= 0) {
            button(16, layout.panelHeight() - 30, 74, 20, Component.translatable("gui.yes"), () -> edit(3, selected, pendingSlot));
            button(100, layout.panelHeight() - 30, 74, 20, Component.translatable("gui.no"), () -> { pendingSlot = -1; init(); });
            return;
        }
        if (choosingMode) {
            int first = StaffUiLayout.pageStart(page, modes.size());
            for (int i = first; i < Math.min(first + StaffUiLayout.MODES_PER_PAGE, modes.size()); i++) {
                final int mode = i;
                button(10, 30 + (i - first) * 24, 170, 22, modeLabel(i), () -> select(mode));
            }
            var previous = button(10, 160, 44, 18, tr("previous"), () -> { page--; init(); }).singleLine();
            previous.active &= page > 0;
            var next = button(136, 160, 44, 18, tr("next"), () -> { page++; init(); }).singleLine();
            next.active &= page + 1 < StaffUiLayout.pageCount(modes.size());
            button(68, layout.closeY() - y, 54, 18, tr("back"), () -> { choosingMode = false; init(); });
            return;
        }
        button(126, 32, 56, 18, tr("mode_menu"), () -> { choosingMode = true; init(); });
        button(10, 55, 36, 20, tr("previous"), () -> select(selected - 1)).singleLine();
        button(78, 55, 36, 20, tr("next"), () -> select(selected + 1)).singleLine();
        var plus = button(120, 55, 60, 20, tr("add"), () -> edit(0, selected, -1));
        int emptyMode = DivineStaffData.firstEmptyMode(modes);
        plus.active &= modes.size() < 32 && !modes.get(selected).isEmpty() && emptyMode < 0;
        if (emptyMode >= 0) {
            plus.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                    Component.translatable("screen.divine_staff.empty_before_add", emptyMode + 1)));
        }
        for (int cell = 0; cell < 36; cell++) {
            int slot = layout.inventorySlot(cell);
            var widget = new StaffUiStyle.GrayButton(layout.inventoryX(cell), layout.inventoryY(cell), 18, 18,
                    tr("inventory"), b -> confirm(slot), true);
            widget.active = !awaitingServer && modes.get(selected).isEmpty();
            addRenderableWidget(widget);
        }
        var close = button(68, layout.closeY() - y, 54, 18, tr("close"), this::onClose);
        close.active = true;
    }

    private Component tr(String key) { return Component.translatable("screen.divine_staff." + key); }

    private StaffUiStyle.GrayButton button(int x, int y, int w, int h, Component text, Runnable action) {
        var button = new StaffUiStyle.GrayButton(layout.left() + x, layout.top() + y, w, h, text, b -> action.run(), false);
        button.active = !awaitingServer;
        return addRenderableWidget(button);
    }

    private Component modeLabel(int index) {
        Component label = Component.translatable("screen.divine_staff.mode", index + 1);
        ItemStack template = modes.get(index);
        if (!template.isEmpty()) label = label.copy().append(" ").append(template.getHoverName());
        return label;
    }

    private void confirm(int slot) {
        if (awaitingServer || !modes.get(selected).isEmpty() || minecraft.player == null) return;
        ItemStack item = minecraft.player.getInventory().getItem(slot);
        if (item.isEmpty() || item.is(DivineStaffMod.DIVINE_STAFF)) return;
        pendingSlot = slot;
        init();
    }

    private void select(int index) { edit(1, Math.floorMod(index, modes.size()), -1); }

    private void edit(int action, int mode, int slot) {
        if (awaitingServer) return;
        awaitingServer = true;
        var buffer=net.fabricmc.fabric.api.networking.v1.PacketByteBufs.create();
        buffer.writeBoolean(mainHand);buffer.writeVarInt(action);buffer.writeVarInt(mode);buffer.writeVarInt(slot);
        ClientPlayNetworking.send(DivineStaffNetworking.EDIT,buffer);
        // The unchanged server handler sends a fresh authoritative screen snapshot.
        init();
    }

    @Override public void onClose() {
        if (pendingSlot >= 0 && !awaitingServer) { pendingSlot = -1; init(); }
        else if (choosingMode && !awaitingServer) { choosingMode = false; init(); }
        else super.onClose();
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        int x = layout.left(), y = layout.top();
        StaffUiStyle.sprite(graphics, "settings_background", x, y, 190, layout.panelHeight());
        StaffUiStyle.label(graphics, font, pendingSlot >= 0 ? tr("confirm_title") : choosingMode ? tr("mode_menu") : title,
                x + 8, y + 8, 174, 18);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int x = layout.left(), y = layout.top();
        super.render(graphics, mouseX, mouseY, delta);
        if (pendingSlot >= 0) {
            StaffUiStyle.label(graphics, font, tr("confirm_message"), x + 12, y + 30, 166, layout.panelHeight() - 90);
            if (minecraft.player != null) drawItem(graphics, minecraft.player.getInventory().getItem(pendingSlot), x + 87, y + layout.panelHeight() - 54, mouseX, mouseY);
            return;
        }
        if (choosingMode) {
            StaffUiStyle.label(graphics, font, Component.translatable("screen.divine_staff.page", page + 1,
                    StaffUiLayout.pageCount(modes.size())), x + 55, y + 160, 80, 18);
            return;
        }
        Component name = modeLabel(selected);
        // Measure before drawing, without ever replacing the full label with its clipped prefix.
        boolean longName = !font.plainSubstrByWidth(name.getString(), 112).equals(name.getString());
        StaffUiStyle.label(graphics, font, name, x + 6, y + 30, 118, 22);
        if (longName && mouseX >= x + 6 && mouseX < x + 124 && mouseY >= y + 30 && mouseY < y + 52)
            graphics.renderTooltip(font, name, mouseX, mouseY);
        StaffUiStyle.sprite(graphics, "inventory_slot", x + 52, y + 55, 20, 20);
        drawItem(graphics, modes.get(selected), x + 54, y + 57, mouseX, mouseY);
        StaffUiStyle.label(graphics, font, tr("inventory"), x + 10, y + 74, 170, 11);
        if (minecraft.player != null) {
            for (int cell = 0; cell < 36; cell++) {
                drawItem(graphics, minecraft.player.getInventory().getItem(layout.inventorySlot(cell)),
                        layout.inventoryX(cell) + 1, layout.inventoryY(cell) + 1, mouseX, mouseY);
            }
        }
    }

    private void drawItem(GuiGraphics graphics, ItemStack item, int x, int y, int mouseX, int mouseY) {
        if (item.isEmpty()) return;
        graphics.renderItem(item, x, y);
        graphics.renderItemDecorations(font, item, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16)
            graphics.renderTooltip(font, item, mouseX, mouseY);
    }
}
