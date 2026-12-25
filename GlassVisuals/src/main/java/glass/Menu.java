package glass;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.List;

public class Menu extends Screen {
    private static final List<String> CATS = List.of("HUD", "Świat", "Gracz", "Visual");
    private Module dragged;
    private int dx, dy;

    Menu() { super(Draw.t("Glass")); }

    private int left() { return (width - 4 * 108) / 2; }

    @Override
    public void render(DrawContext c, int mx, int my, float delta) {
        renderBackground(c, mx, my, delta);
        for (int i = 0; i < CATS.size(); i++) {
            int x = left() + i * 108, y = 40;
            var mods = Glass.MODULES.stream().filter(m -> m.category.equals(CATS.get(i(x)))).toList();
            Draw.glass(c, x, y, 102, 22 + mods.size() * 16);
            Draw.text(c, CATS.get(i), x + 8, y + 7, Draw.ACCENT);
            int row = y + 22;
            for (Module m : mods) {
                boolean hover = mx >= x && mx < x + 102 && my >= row && my < row + 16;
                if (m.on) Draw.round(c, x + 3, row, 96, 15, 5, 0x707CC8FF);
                else if (hover) Draw.round(c, x + 3, row, 96, 15, 5, 0x30FFFFFF);
                Draw.text(c, m.name, x + 8, row + 3, m.on ? 0xFFFFFFFF : 0xFFB0B8C4);
                row += 16;
            }
        }
    }

    private int i(int x) { return (x - left()) / 108; }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < CATS.size(); i++) {
            int x = left() + i * 108, row = 62;
            for (Module m : Glass.MODULES) {
                if (!m.category.equals(CATS.get(i))) continue;
                if (mx >= x && mx < x + 102 && my >= row && my < row + 16) { m.on = !m.on; return true; }
                row += 16;
            }
        }
        for (Module m : Glass.MODULES) {
            if (m.on && mx >= m.x && mx < m.x + m.w && my >= m.y && my < m.y + m.h) {
                dragged = m; dx = (int) mx - m.x; dy = (int) my - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double ox, double oy) {
        if (dragged == null) return false;
        dragged.x = (int) mx - dx;
        dragged.y = (int) my - dy;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) { dragged = null; return true; }

    @Override
    public void close() { Glass.save(); super.close(); }

    @Override
    public boolean shouldPause() { return false; }
}
