package glass;

import java.util.function.Supplier;

public class Module {
    public final String name, category;
    public final Supplier<String> text;
    public boolean on;
    public int x, y, w, h;

    Module(String category, String name, int x, int y, Supplier<String> text) {
        this.category = category; this.name = name; this.text = text;
        this.x = x; this.y = y;
    }
}
