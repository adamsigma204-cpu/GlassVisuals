package glass;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class Draw {
    static final int ACCENT = 0xFF7CC8FF;
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of("glass", "ui"));

    static Text t(String s) { return Text.literal(s).setStyle(FONT); }
    static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(t(s)); }
    static void text(DrawContext c, String s, int x, int y, int color) {
        c.drawText(MinecraftClient.getInstance().textRenderer, t(s), x, y, color, false);
    }

    static void round(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double d = r - i - 0.5;
            int in = r - (int) Math.round(Math.sqrt(r * r - d * d));
            c.fill(x + in, y + i, x + w - in, y + i + 1, color);
            c.fill(x + in, y + h - i - 1, x + w - in, y + h - i, color);
        }
    }

    /** Szklany panel: obwódka, przyciemnienie i połysk u góry. */
    static void glass(DrawContext c, int x, int y, int w, int h) {
        round(c, x - 1, y - 1, w + 2, h + 2, 7, 0x40FFFFFF);
        round(c, x, y, w, h, 6, 0x90101620);
        c.fillGradient(x + 3, y + 1, x + w - 3, y + Math.min(h / 2, 12), 0x30FFFFFF, 0x00FFFFFF);
    }
}
