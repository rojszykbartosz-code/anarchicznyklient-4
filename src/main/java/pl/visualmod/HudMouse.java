package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

// mysz na HUD (czat i edytor): LPM przeciąga lub klika przyciski, PPM otwiera opcje
public class HudMouse {
    public static Hud.Element drag;
    public static boolean snapX, snapY; // przyciągnięto do środka (edytor rysuje linie)
    private static int dx, dy;

    public static Hud.Element at(double mx, double my) {
        for (int i = Hud.ELEMENTS.size() - 1; i >= 0; i--) {
            Hud.Element e = Hud.ELEMENTS.get(i);
            // w == 0 albo ukryty element nie może łapać myszy
            if (e.visible() && e.w > 0 && mx >= e.x && mx < e.x + e.w && my >= e.y && my < e.y + e.h) return e;
        }
        return null;
    }

    public static boolean press(double mx, double my, int button) {
        Hud.Element e = at(mx, my);
        if (e == null) return false;
        if (button == 1) {
            Gui.wanted = switch (e.id) {
                case "info" -> "Informacje";
                case "modules" -> "Lista modułów";
                case "music" -> "Player HUD";
                case "playlist" -> "Playlista";
                case "armor" -> "Pasek zbroi";
                case "effects" -> "Lista efektów";
                case "keys" -> "Keystrokes";
                case "target" -> "Target HUD";
                case "warnings" -> "Alerty";
                case "notify" -> "Powiadomienia";
                default -> "HUD";
            };
            MinecraftClient.getInstance().setScreen(new Gui());
            return true;
        }
        if (button != 0) return false;
        // w edytorze klik zawsze przeciąga, przyciski działają na czacie
        boolean editor = MinecraftClient.getInstance().currentScreen instanceof HudEditorScreen;
        int rx = (int) mx - e.x, ry = (int) my - e.y;
        if (!editor && e.id.equals("music") && music(rx, ry)) return true;
        if (!editor && e.id.equals("playlist") && playlist(ry)) return true;
        start(e, mx, my);
        return true;
    }

    public static void start(Hud.Element e, double mx, double my) {
        drag = e;
        dx = (int) mx - e.x;
        dy = (int) my - e.y;
    }

    // układ przycisków taki sam jak w Hud (Player)
    private static boolean music(int x, int y) {
        if (x >= 32 && x < 178 && y >= 47 && y < 59) Music.seek((x - 34) / 142f);
        else if (y < 61 || y >= 79) return false;
        else if (x >= 6 && x < 32) Music.toggleShuffle();
        else if (x >= 66 && x < 86) Music.previous();
        else if (x >= 95 && x < 115) Music.toggle();
        else if (x >= 124 && x < 144) Music.next();
        else if (x >= 156 && x < 172) Music.volume(-10);
        else if (x >= 192 && x < 207) Music.volume(10);
        else return false;
        return true;
    }

    private static boolean playlist(int y) {
        if (y < 20) return false;
        int song = Hud.songScroll + (y - 20) / 14;
        if (song >= Music.songs.size()) return false;
        Music.play(song);
        return true;
    }

    // kółko nad playlistą przewija piosenki
    public static boolean scroll(double mx, double my, double amount) {
        Hud.Element e = at(mx, my);
        if (e == null || !e.id.equals("playlist") || amount == 0) return false;
        Hud.songScroll -= (int) Math.signum(amount);
        return true;
    }

    // wywoływane co klatkę; kończy przeciąganie po puszczeniu przycisku
    public static void update(double mx, double my) {
        snapX = snapY = false;
        if (drag == null) return;
        var window = MinecraftClient.getInstance().getWindow();
        if (GLFW.glfwGetMouseButton(window.getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS) {
            drag = null;
            return;
        }
        int spaceX = window.getScaledWidth() - drag.w - 8, spaceY = window.getScaledHeight() - drag.h - 8;
        int left = (int) mx - dx - 4, top = (int) my - dy - 4;
        // przyciąganie do krawędzi i środka
        if (Math.abs(left) < 6) left = 0;
        if (Math.abs(left - spaceX) < 6) left = spaceX;
        if (Math.abs(left - spaceX / 2) < 6) { left = spaceX / 2; snapX = true; }
        if (Math.abs(top) < 6) top = 0;
        if (Math.abs(top - spaceY) < 6) top = spaceY;
        if (Math.abs(top - spaceY / 2) < 6) { top = spaceY / 2; snapY = true; }
        Config.d.hudPos.put(drag.id, new float[]{fraction(left, spaceX), fraction(top, spaceY)});
    }

    private static float fraction(int value, int space) {
        return space <= 0 ? 0 : Math.max(0, Math.min(1, value / (float) space));
    }
}
