package cn.quit5700.divinestaff;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class StaffUiStyle {
    private StaffUiStyle() {}

    static void sprite(GuiGraphicsExtractor graphics, String name, int x, int y, int w, int h) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
                Identifier.fromNamespaceAndPath(DivineStaffMod.MOD_ID, "ui/" + name), x, y, w, h);
    }

    /** Keep the entire localized name; wrap first and shrink only when necessary. */
    static void label(GuiGraphicsExtractor graphics, Font font, Component text,
                      int x, int y, int w, int h) {
        var lines = font.split(text, w - 6);
        float scale = Math.min(1.0F, (float) (h - 4) / Math.max(1, lines.size() * font.lineHeight));
        // Reflow at the smaller scale so long translations retain every character.
        if (scale < 1.0F) {
            lines = font.split(text, Math.max(1, (int) ((w - 6) / scale)));
        }
        float lineY = y + (h - lines.size() * font.lineHeight * scale) / 2.0F;
        for (var line : lines) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(x + (w - font.width(line) * scale) / 2.0F, lineY);
            graphics.pose().scale(scale, scale);
            graphics.text(font, line, 0, 0, 0xFF141414, false);
            graphics.pose().popMatrix();
            lineY += font.lineHeight * scale;
        }
    }

    static void singleLineLabel(GuiGraphicsExtractor graphics, Font font, Component text,
                                int x, int y, int width, int height) {
        float scale = Math.min(1.0F, (float) (width - 6) / Math.max(1, font.width(text)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + (width - font.width(text) * scale) / 2.0F,
                y + (height - font.lineHeight * scale) / 2.0F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, 0xFF141414, false);
        graphics.pose().popMatrix();
    }

    static final class GrayButton extends Button {
        private final boolean slot;
        private boolean pressed;
        private boolean singleLine;
        GrayButton singleLine() { singleLine = true; return this; }

        GrayButton(int x, int y, int width, int height, Component message, OnPress action, boolean slot) {
            super(x, y, width, height, message, action, DEFAULT_NARRATION);
            this.slot = slot;
            if (!slot) setTooltip(Tooltip.create(message));
        }

        @Override public void onClick(MouseButtonEvent event, boolean doubleClick) {
            pressed = true;
            super.onClick(event, doubleClick);
        }

        @Override public void onRelease(MouseButtonEvent event) {
            pressed = false;
            super.onRelease(event);
        }

        @Override protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
            String image = slot ? "inventory_slot" : pressed ? "button_pressed"
                    : active && isHoveredOrFocused() ? "button_hover" : "button";
            sprite(graphics, image, getX(), getY(), getWidth(), getHeight());
            if (slot && active && isHoveredOrFocused()) {
                graphics.fill(getX() + 1, getY() + 1, getRight() - 1, getBottom() - 1, 0x40FFFFFF);
            }
            if (!active && !slot) {
                graphics.fill(getX() + 2, getY() + 2, getRight() - 2, getBottom() - 2, 0x50707070);
            }
            if (!slot) {
                if (singleLine) singleLineLabel(graphics, Minecraft.getInstance().font, getMessage(),
                        getX(), getY(), getWidth(), getHeight());
                else label(graphics, Minecraft.getInstance().font, getMessage(),
                        getX(), getY(), getWidth(), getHeight());
            }
        }
    }
}
