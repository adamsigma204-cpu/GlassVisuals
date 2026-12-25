package glass;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.world.LightType;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Supplier;

public class Glass implements ClientModInitializer {
    static final List<Module> MODULES = new ArrayList<>();
    static final MinecraftClient mc = MinecraftClient.getInstance();
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("glass.properties");
    private final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private boolean wasLeft, wasRight, zooming, bright;
    private int oldFov;

    @Override
    public void onInitializeClient() {
        add("HUD", "Watermark", () -> "Glass Visuals");
        add("HUD", "FPS", () -> mc.getCurrentFps() + " FPS");
        add("HUD", "Ping", () -> {
            var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            return (e == null ? 0 : e.getLatency()) + " ms";
        });
        add("HUD", "CPS", () -> "CPS " + left.size() + " | " + right.size());
        add("HUD", "Zegar", () -> LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        add("HUD", "Pamięć", () -> {
            Runtime r = Runtime.getRuntime();
            return "RAM " + (r.totalMemory() - r.freeMemory()) / 1048576 + " MB";
        });
        add("Świat", "Koordynaty", () -> "XYZ " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        add("Świat", "Kierunek", () -> "Kierunek: " + mc.player.getHorizontalFacing().asString());
        add("Świat", "Biom", () -> mc.world.getBiome(mc.player.getBlockPos()).getKey()
                .map(k -> k.getValue().getPath()).orElse("?"));
        add("Świat", "Dzień", () -> "Dzień " + mc.world.getTimeOfDay() / 24000);
        add("Świat", "Godzina w grze", () -> {
            long t = (mc.world.getTimeOfDay() + 6000) % 24000;
            return String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000);
        });
        add("Świat", "Światło", () -> "Światło " + mc.world.getLightLevel(LightType.BLOCK, mc.player.getBlockPos()));
        add("Gracz", "Prędkość", () -> String.format("%.1f m/s",
                Math.hypot(mc.player.getX() - mc.player.prevX, mc.player.getZ() - mc.player.prevZ) * 20));
        add("Gracz", "Zdrowie", () -> String.format("HP %.1f", mc.player.getHealth()));
        add("Gracz", "Głód", () -> "Głód " + mc.player.getHungerManager().getFoodLevel());
        add("Gracz", "Przedmiot", () -> mc.player.getMainHandStack().isEmpty() ? "Pusta ręka"
                : mc.player.getMainHandStack().getName().getString());
        add("Gracz", "Mikstury", () -> "");
        add("Gracz", "Zbroja", () -> "");
        add("Visual", "Keystrokes", () -> "");
        add("Visual", "Celownik", null);
        add("Visual", "Fullbright", null);
        add("Visual", "Zoom (C)", null);
        add("Visual", "Lista modułów", () -> "");
        load();

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding("Glass menu",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Glass"));
        KeyBinding zoom = KeyBindingHelper.registerKeyBinding(new KeyBinding("Glass zoom",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "Glass"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.wasPressed()) client.setScreen(new Menu());
            long now = System.currentTimeMillis();
            boolean l = client.options.attackKey.isPressed(), r = client.options.useKey.isPressed();
            if (l && !wasLeft) left.add(now);
            if (r && !wasRight) right.add(now);
            wasLeft = l; wasRight = r;
            left.removeIf(t -> now - t > 1000);
            right.removeIf(t -> now - t > 1000);

            boolean z = get("Zoom (C)").on && zoom.isPressed();
            if (z && !zooming) { oldFov = client.options.getFov().getValue(); client.options.getFov().setValue(30); }
            if (!z && zooming) client.options.getFov().setValue(oldFov);
            zooming = z;

            if (client.player == null) return;
            if (get("Fullbright").on) {
                client.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 400, 0, false, false, false));
                bright = true;
            } else if (bright) {
                client.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
                bright = false;
            }
        });

        HudRenderCallback.EVENT.register((ctx, counter) -> {
            if (mc.player == null || mc.options.hudHidden) return;
            MODULES.stream().filter(m -> m.on).forEach(m -> draw(ctx, m));
        });
    }

    private static void add(String cat, String name, Supplier<String> text) {
        int i = MODULES.size();
        Module m = new Module(cat, name, 6 + (i / 12) * 130, 6 + (i % 12) * 20, text);
        m.on = i < 4;
        MODULES.add(m);
    }

    static Module get(String name) {
        return MODULES.stream().filter(m -> m.name.equals(name)).findFirst().orElseThrow();
    }

    private void draw(DrawContext c, Module m) {
        switch (m.name) {
            case "Celownik" -> {
                int x = c.getScaledWindowWidth() / 2, y = c.getScaledWindowHeight() / 2;
                Draw.round(c, x - 2, y - 2, 4, 4, 2, Draw.ACCENT);
            }
            case "Keystrokes" -> {
                var o = mc.options;
                key(c, "W", m.x + 22, m.y, 20, o.forwardKey.isPressed());
                key(c, "A", m.x, m.y + 22, 20, o.leftKey.isPressed());
                key(c, "S", m.x + 22, m.y + 22, 20, o.backKey.isPressed());
                key(c, "D", m.x + 44, m.y + 22, 20, o.rightKey.isPressed());
                key(c, "SPACE", m.x, m.y + 44, 64, o.jumpKey.isPressed());
                m.w = 64; m.h = 64;
            }
            case "Zbroja" -> {
                Draw.glass(c, m.x, m.y, m.w = 84, m.h = 24);
                for (int i = 0; i < 4; i++) {
                    ItemStack s = mc.player.getInventory().armor.get(3 - i);
                    c.drawItem(s, m.x + 3 + i * 20, m.y + 4);
                    c.drawItemInSlot(mc.textRenderer, s, m.x + 3 + i * 20, m.y + 4);
                }
            }
            case "Mikstury" -> list(c, m, mc.player.getStatusEffects().stream()
                    .map(e -> e.getEffectType().value().getName().getString() + "  " + e.getDuration() / 20 + "s").toList());
            case "Lista modułów" -> list(c, m, MODULES.stream().filter(o -> o.on && o != m).map(o -> o.name).toList());
            default -> { if (m.text != null) list(c, m, List.of(m.text.get())); }
        }
    }

    private static void list(DrawContext c, Module m, List<String> lines) {
        if (lines.isEmpty()) { m.w = m.h = 0; return; }
        m.w = lines.stream().mapToInt(Draw::width).max().orElse(0) + 14;
        m.h = lines.size() * 11 + 6;
        Draw.glass(c, m.x, m.y, m.w, m.h);
        for (int i = 0; i < lines.size(); i++) Draw.text(c, lines.get(i), m.x + 7, m.y + 4 + i * 11, 0xFFFFFFFF);
    }

    private static void key(DrawContext c, String s, int x, int y, int w, boolean down) {
        Draw.glass(c, x, y, w, 20);
        if (down) Draw.round(c, x, y, w, 20, 6, 0x807CC8FF);
        Draw.text(c, s, x + (w - Draw.width(s)) / 2, y + 6, 0xFFFFFFFF);
    }

    static void save() {
        Properties p = new Properties();
        MODULES.forEach(m -> p.setProperty(m.name, m.on + "," + m.x + "," + m.y));
        try (var w = Files.newBufferedWriter(CONFIG)) { p.store(w, "Glass"); }
        catch (IOException e) { e.printStackTrace(); }
    }

    private static void load() {
        if (!Files.exists(CONFIG)) return;
        Properties p = new Properties();
        try (var r = Files.newBufferedReader(CONFIG)) {
            p.load(r);
            for (Module m : MODULES) {
                String[] v = p.getProperty(m.name, "").split(",");
                if (v.length != 3) continue;
                m.on = Boolean.parseBoolean(v[0]);
                m.x = Integer.parseInt(v[1]);
                m.y = Integer.parseInt(v[2]);
            }
        } catch (IOException | NumberFormatException e) { e.printStackTrace(); }
    }
}
