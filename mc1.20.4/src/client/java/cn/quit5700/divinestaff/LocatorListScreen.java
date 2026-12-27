package cn.quit5700.divinestaff;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class LocatorListScreen extends Screen {
    private static final int ROW_HEIGHT = 25;
    private static final List<LocatorNetwork.Row> INCOMING = new ArrayList<>();
    private static final java.util.Map<String, Item> ICONS = new java.util.HashMap<>();
    private List<LocatorNetwork.Row> animals;
    private int offset, visible, panelX, panelY, panelWidth, panelHeight;
    private int rowTop, trackX, goX, callX, actionWidth, nameX, positionX;
    private boolean dragging;
    private double grab;

    static void register() {
        ClientPlayNetworking.registerGlobalReceiver(LocatorNetwork.SYNC, (client, handler, buffer, sender) -> {
            LocatorNetwork.Snapshot snapshot = LocatorNetwork.Snapshot.read(buffer);
            client.execute(() -> receive(client, snapshot));
        });
    }

    private static void receive(Minecraft client, LocatorNetwork.Snapshot snapshot) {
        if (snapshot.close()) {
            if (client.screen instanceof LocatorListScreen screen) screen.onClose();
            INCOMING.clear();
            return;
        }
        if (snapshot.first()) INCOMING.clear();
        INCOMING.addAll(snapshot.rows());
        if (!snapshot.last()) return;
        List<LocatorNetwork.Row> animals = List.copyOf(INCOMING);
        INCOMING.clear();
        if (snapshot.open()) client.setScreen(new LocatorListScreen(animals));
        else if (client.screen instanceof LocatorListScreen screen) {
            screen.animals = animals;
            screen.rebuild();
        }
    }

    private LocatorListScreen(List<LocatorNetwork.Row> animals) {
        super(PetLocator.tr("title"));
        this.animals = animals;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        visible = Math.max(1, Math.min(5, (height - 78) / ROW_HEIGHT));
        panelWidth = Math.min(width - 12, 368);
        panelHeight = 66 + visible * ROW_HEIGHT;
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        rowTop = panelY + 37;
        trackX = panelX + panelWidth - 21;
        actionWidth = Math.min(36, panelWidth / 10);
        callX = trackX - 9 - actionWidth;
        goX = callX - 7 - actionWidth;
        nameX = panelX + 39;
        positionX = nameX + Math.max(14, (goX - nameX) * 45 / 100);
        dragging = false;
        rebuild();
    }

    private void rebuild() {
        setFocused(null);
        clearWidgets();
        offset = Math.min(offset, maxOffset());
        for (int row = 0; row < visible && offset + row < animals.size(); row++) {
            LocatorNetwork.Row animal = animals.get(offset + row);
            int y = rowTop + row * ROW_HEIGHT + 4;
            addRenderableWidget(new StaffUiStyle.GrayButton(goX, y, actionWidth, 18, PetLocator.tr("go"),
                    b -> act(animal, false), false));
            addRenderableWidget(new StaffUiStyle.GrayButton(callX, y, actionWidth, 18, PetLocator.tr("call"),
                    b -> act(animal, true), false));
        }
        addRenderableWidget(new StaffUiStyle.GrayButton(panelX + (panelWidth - 56) / 2,
                panelY + panelHeight - 25, 56, 18, Component.translatable("screen.divine_staff.close"), b -> onClose(), false));
    }

    private void act(LocatorNetwork.Row animal, boolean recall) {
        LocatorNetwork.Action action = new LocatorNetwork.Action(animal.animal(), recall);
        if (!ClientPlayNetworking.canSend(LocatorNetwork.ACTION)) return;
        var buffer = PacketByteBufs.create();
        action.write(buffer);
        ClientPlayNetworking.send(LocatorNetwork.ACTION, buffer);
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        StaffUiStyle.sprite(graphics, "settings_background", panelX, panelY, panelWidth, panelHeight);
        StaffUiStyle.singleLineLabel(graphics, font, title, panelX + 8, panelY + 3, panelWidth - 16, 20);
        leftLabel(graphics, PetLocator.tr("name_column"), nameX, panelY + 23, positionX - nameX - 7);
        leftLabel(graphics, PetLocator.tr("position_column"), positionX, panelY + 23, goX - positionX - 7);
        graphics.fill(panelX + 10, rowTop - 2, panelX + panelWidth - 10, rowTop - 1, 0xFF909090);
        if (animals.isEmpty()) {
            StaffUiStyle.singleLineLabel(graphics, font, PetLocator.tr("empty"),
                    panelX + 10, rowTop, panelWidth - 20, ROW_HEIGHT);
        }
        for (int row = 0; row < visible && offset + row < animals.size(); row++) {
            LocatorNetwork.Row animal = animals.get(offset + row);
            int y = rowTop + row * ROW_HEIGHT;
            graphics.renderItem(new ItemStack(icon(animal.type())), panelX + 14, y + 5);
            Component name = animal.name() == null
                    ? Component.translatable("entity." + animal.type().replace(':', '.')) : Component.literal(animal.name());
            String dimensionKey = switch (animal.dimension()) {
                case "minecraft:overworld" -> "overworld";
                case "minecraft:the_nether" -> "nether";
                case "minecraft:the_end" -> "end";
                default -> null;
            };
            Object dimension = dimensionKey == null ? animal.dimension() : PetLocator.tr(dimensionKey);
            var position = PetLocator.tr("coords", dimension, animal.x(), animal.y(), animal.z()).copy();
            if (animal.lastSeen()) position.append(" ").append(PetLocator.tr("last_seen"));
            leftLabel(graphics, name, nameX, y + 8, positionX - nameX - 7);
            leftLabel(graphics, position, positionX, y + 8, goX - positionX - 7);
            if (row + 1 < visible && offset + row + 1 < animals.size())
                graphics.fill(panelX + 10, y + 24, trackX - 6, y + 25, 0xFFAAAAAA);
        }
        graphics.fill(panelX + 10, rowTop + visible * ROW_HEIGHT + 1,
                panelX + panelWidth - 10, rowTop + visible * ROW_HEIGHT + 2, 0xFF909090);
        if (maxOffset() > 0) {
            graphics.fill(trackX, rowTop, trackX + 10, rowTop + trackHeight(), 0xFF828282);
            int thumbY = rowTop + (int) Math.round(offset * (double) travel() / maxOffset());
            StaffUiStyle.sprite(graphics, dragging ? "button_pressed" : "button", trackX, thumbY, 10, thumbHeight());
            for (int line = -2; line <= 2; line += 2) {
                int y = thumbY + thumbHeight() / 2 + line;
                graphics.fill(trackX + 3, y, trackX + 7, y + 1, 0xFF858585);
            }
        }
    }

    private void leftLabel(GuiGraphics graphics, Component text, int x, int y, int available) {
        float scale = Math.min(1.0F, (float)Math.max(1, available) / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, text, 0, 0, 0xFF171717, false);
        graphics.pose().popPose();
    }

    private static Item icon(String kind) {
        return ICONS.computeIfAbsent(kind, key -> {
            int colon = key.indexOf(':');
            String id = key.substring(colon + 1);
            for (Item item : BuiltInRegistries.ITEM) {
                if (BuiltInRegistries.ITEM.getKey(item).toString().equals("minecraft:" + id + "_spawn_egg")) return item;
            }
            return Items.NAME_TAG;
        });
    }

    private int maxOffset() { return Math.max(0, animals.size() - visible); }
    private int trackHeight() { return visible * ROW_HEIGHT - 1; }
    private int thumbHeight() {
        return Math.max(10, trackHeight() * visible / Math.max(visible, animals.size()));
    }
    private int travel() { return Math.max(1, trackHeight() - thumbHeight()); }

    private void scrollTo(int target) {
        int next = Math.max(0, Math.min(maxOffset(), target));
        if (next == offset) return;
        offset = next;
        rebuild();
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double amount) {
        if (amount == 0 || x < panelX || x >= panelX + panelWidth || y < rowTop
                || y >= rowTop + trackHeight() || maxOffset() == 0) return false;
        scrollTo(offset - (amount > 0 ? 1 : -1));
        return true;
    }

    private boolean startDrag(double x, double y, int button) {
        if (button != 0 || maxOffset() == 0 || x < trackX || x >= trackX + 10
                || y < rowTop || y >= rowTop + trackHeight()) return false;
        double thumb = rowTop + (double)offset * travel() / maxOffset();
        grab = y >= thumb && y < thumb + thumbHeight() ? y - thumb : thumbHeight() / 2.0;
        dragging = true;
        dragTo(y);
        return true;
    }

    private void dragTo(double y) {
        scrollTo((int)Math.round((y - rowTop - grab) * maxOffset() / travel()));
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        return startDrag(x, y, button) || super.mouseClicked(x, y, button);
    }
    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        dragTo(y);
        return true;
    }
    @Override public boolean mouseReleased(double x, double y, int button) {
        if (!dragging) return super.mouseReleased(x, y, button);
        dragging = false;
        return true;
    }
}
