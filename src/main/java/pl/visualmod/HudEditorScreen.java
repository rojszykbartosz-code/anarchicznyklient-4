package pl.visualmod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.BooleanSupplier;

// przeciąganie elementów HUD + panel do włączania i wyłączania każdego z nich
public class HudEditorScreen extends Screen {
    private record Switch(String id, String name, BooleanSupplier on, Runnable click) {}

    private static final List<Switch> SWITCHES = List.of(
            new Switch("", "Cały HUD", () -> Config.d.hud, () -> Config.d.hud ^= true),
            new Switch("info", "Informacje", () -> Config.d.infoHud, () -> Config.d.infoHud ^= true),
            new Switch("modules", "Lista modułów", () -> Config.d.moduleList, () -> Config.d.moduleList ^= true),
            new Switch("armor", "Pasek zbroi", () -> Config.d.armor, () -> Config.d.armor ^= true),
            new Switch("effects", "Efekty", () -> Config.d.effects, () -> Config.d.effects ^= true),
            new Switch("keys", "Klawisze", () -> Config.d.keys, () -> Config.d.keys ^= true),
            new Switch("music", "Player", () -> Config.d.musicHud, () -> Config.d.musicHud ^= true),
            new Switch("playlist", "Playlista", () -> Config.d.playlist, () -> Config.d.playlist ^= true),
            new Switch("target", "Target HUD", () -> Config.d.targetHud, () -> Config.d.targetHud ^= true),
            new Switch("warnings", "Ostrzeżenia", () -> Config.d.warn, () -> Config.d.warn ^= true),
            new Switch("notify", "Powiadomienia", () -> Config.d.notifications, () -> Config.d.notifications ^= true),
            new Switch("", "Podgląd shulkera", () -> Config.d.shulker, () -> Config.d.shulker ^= true));

    private static final int W = 250, H = 160;
    private final Screen parent;
    private boolean panel = true;

    public HudEditorScreen(Screen parent) {
        super(Text.literal("Edytor HUD"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x70000000);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        HudMouse.update(mouseX, mouseY);
        if (HudMouse.snapX) ctx.fill(width / 2, 0, width / 2 + 1, height, Config.color(0));
        if (HudMouse.snapY) ctx.fill(0, height / 2, width, height / 2 + 1, Config.color(0));

        Hud.Element hover = HudMouse.drag != null ? HudMouse.drag
                : overPanel(mouseX, mouseY) ? null : HudMouse.at(mouseX, mouseY);
        for (Hud.Element e : Hud.ELEMENTS) {
            if (!e.visible()) continue;
            e.render(ctx, true);
            if (e.w == 0) continue;
            ctx.drawBorder(e.x - 2, e.y - 2, e.w + 4, e.h + 4, e == hover ? Config.color(0) : 0x40FFFFFF);
        }
        if (hover != null) {
            int ly = hover.y > 16 ? hover.y - 14 : hover.y + hover.h + 4;
            int lw = Ui.width(hover.name) + 10;
            int lx = Math.min(hover.x, width - lw);
            Ui.round(ctx, lx, ly, lw, 12, 4, Config.color(0));
            Ui.text(ctx, hover.name, lx + 5, ly + 2, 0xFFFFFFFF);
        }
        // panel znika podczas przeciągania, żeby nie zasłaniał
        if (panel && HudMouse.drag == null) drawPanel(ctx, mouseX, mouseY);
    }

    private int px() { return (width - W) / 2; }
    private int py() { return (height - H) / 2; }

    private boolean overPanel(double mx, double my) {
        return panel && mx >= px() && mx < px() + W && my >= py() && my < py() + H;
    }

    // przełączniki w dwóch kolumnach
    private int cellX(int i) { return px() + 8 + (i % 2) * 119; }
    private int cellY(int i) { return py() + 24 + (i / 2) * 18; }

    private void drawPanel(DrawContext ctx, int mx, int my) {
        Theme th = Theme.current();
        ctx.getMatrices().push();
        ctx.getMatrices().translate(0, 0, 400);
        Ui.panel(ctx, px(), py(), W, H);
        Ui.text(ctx, "Elementy HUD", px() + 10, py() + 8, th.text());
        Ui.right(ctx, "Tab ukrywa panel", px() + W - 10, py() + 8, th.muted());
        for (int i = 0; i < SWITCHES.size(); i++) {
            Switch s = SWITCHES.get(i);
            int x = cellX(i), y = cellY(i);
            boolean over = mx >= x && mx < x + 115 && my >= y && my < y + 16;
            Ui.round(ctx, x, y, 115, 16, 4, over ? th.hover() : th.card());
            Ui.text(ctx, s.name(), x + 6, y + 4, s.on().getAsBoolean() ? th.text() : th.muted());
            Ui.toggle(ctx, x + 93, y + 3, s.on().getAsBoolean() ? 1 : 0);
        }
        Ui.round(ctx, px() + 8, py() + H - 24, 115, 16, 4, th.card());
        Ui.center(ctx, "Resetuj pozycje", px() + 65, py() + H - 20, th.text());
        Ui.round(ctx, px() + 127, py() + H - 24, 115, 16, 4, Config.color(0));
        Ui.center(ctx, "Gotowe", px() + 184, py() + H - 20, 0xFFFFFFFF);
        ctx.getMatrices().pop();
        Ui.center(ctx, "Przeciągaj elementy myszką  ·  PPM na elemencie wyłącza go", width / 2,
                py() + H + 6, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (overPanel(mx, my)) {
            for (int i = 0; i < SWITCHES.size(); i++) {
                if (button == 0 && mx >= cellX(i) && mx < cellX(i) + 115 && my >= cellY(i) && my < cellY(i) + 16) {
                    SWITCHES.get(i).click().run();
                }
            }
            if (button == 0 && my >= py() + H - 24 && my < py() + H - 8) {
                if (mx >= px() + 8 && mx < px() + 123) Config.d.hudPos.clear();
                else if (mx >= px() + 127 && mx < px() + 242) close();
            }
            return true;
        }
        Hud.Element e = HudMouse.at(mx, my);
        if (e == null) return super.mouseClicked(mx, my, button);
        if (button == 0) HudMouse.start(e, mx, my);
        else if (button == 1) {
            for (Switch s : SWITCHES) if (s.id().equals(e.id)) s.click().run();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_TAB) {
            panel = !panel;
            return true;
        }
        if (key == GLFW.GLFW_KEY_R) {
            Config.d.hudPos.clear();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void removed() {
        HudMouse.drag = null;
        Config.save();
    }

    @Override
    public boolean shouldPause() { return false; }
}
