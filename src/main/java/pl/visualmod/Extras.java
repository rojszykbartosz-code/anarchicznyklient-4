package pl.visualmod;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.*;
import java.util.regex.Pattern;

// dźwięki hita, powiadomienia i wzmianki na czacie
public class Extras {
    private record Note(String title, String text, int color, long born) {}

    private static final List<Note> NOTES = new ArrayList<>();
    private static final Map<String, Boolean> STATES = new HashMap<>();
    private static List<String> friends;
    private static String sent = "";
    private static long sentAt;
    private static final long LIFE = 2500;
    public static final String[] SOUNDS = {"Klik", "Bańka", "Kryształ", "Stuk"};
    private static final String[] FILES = {"hit_klik", "hit_banka", "hit_krysztal", "hit_stuk"};

    public static void playHit() {
        Sounds.play(FILES[Math.floorMod(Config.d.hitSoundType, FILES.length)], Config.d.hitVolume / 100f);
    }

    public static void notify(String title, String text, int color) {
        if (!Config.d.notifications) return;
        NOTES.add(new Note(title, text, color, System.currentTimeMillis()));
        if (NOTES.size() > 5) NOTES.remove(0);
    }

    // wykrywa włączenie/wyłączenie modułów (z GUI i z bindów) oraz zmiany friendów
    public static void tick() {
        for (var m : VisualMod.MODULES) {
            if (m.name().startsWith("Zoom") || m.name().equals("Freelook")) continue;
            boolean on = m.on().getAsBoolean();
            Boolean before = STATES.put(m.name(), on);
            if (before != null && before != on) {
                Sounds.ui(on ? "on" : "off");
                notify(m.name(), on ? "włączone" : "wyłączone", on ? 0xFF55FF88 : 0xFFFF5566);
            }
        }
        if (friends != null && !friends.equals(Config.d.friends)) {
            for (String f : Config.d.friends) if (!friends.contains(f)) notify("Friend dodany", f, 0xFF55FF88);
            for (String f : friends) if (!Config.d.friends.contains(f)) notify("Friend usunięty", f, 0xFFFF5566);
            friends = null;
        }
        if (friends == null) friends = new ArrayList<>(Config.d.friends);
    }

    public static void registerChat() {
        ClientSendMessageEvents.CHAT.register(message -> {
            sent = message;
            sentAt = System.currentTimeMillis();
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            var mc = MinecraftClient.getInstance();
            if (sender == null || mc.player == null || !mc.player.getUuid().equals(sender.getId())) {
                mention(message.getString());
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) mention(message.getString());
        });
    }

    private static void mention(String message) {
        var mc = MinecraftClient.getInstance();
        if (!Config.d.mention || mc.player == null || message.contains("[Anarchiczny]")) return;
        // własna wiadomość odesłana przez serwer
        if (!sent.isEmpty() && System.currentTimeMillis() - sentAt < 3000 && message.contains(sent)) return;
        String nick = mc.getSession().getUsername();
        if (!Pattern.compile("(?i)(?<![A-Za-z0-9_])" + Pattern.quote(nick) + "(?![A-Za-z0-9_])")
                .matcher(message).find()) return;
        Sounds.play("notify", 0.8f);
        notify("Ktoś o Tobie pisze", mc.textRenderer.trimToWidth(message, 170), 0xFFFFDD55);
    }

    // ile powiadomień jest teraz widocznych (stare są usuwane)
    public static int visibleNotes() {
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.born() >= LIFE);
        return NOTES.size();
    }

    private static void card(DrawContext ctx, int x, int y, String title, String text, int color, float left) {
        Ui.panel(ctx, x, y, 180, 28);
        Ui.round(ctx, x + 6, y + 6, 2, 16, 1, color);
        Ui.text(ctx, Ui.trim(title, 160), x + 13, y + 4, Theme.current().text());
        Ui.text(ctx, Ui.trim(text, 160), x + 13, y + 15, Theme.current().muted());
        ctx.fill(x + 13, y + 26, x + 13 + (int) (160 * left), y + 27, color);
    }

    // pozycję ustawia Hud, więc rysujemy od (0,0); najnowsze na dole
    public static void draw(DrawContext ctx, boolean preview, int height, int side) {
        if (NOTES.isEmpty()) {
            if (preview) card(ctx, 0, height - 28, "Powiadomienie", "tak będzie wyglądać", Config.color(0), 0.6f);
            return;
        }
        long now = System.currentTimeMillis();
        int y = height - 28;
        for (int i = NOTES.size() - 1; i >= 0; i--) {
            Note n = NOTES.get(i);
            // wjazd i wyjazd od strony krawędzi ekranu
            long age = now - n.born();
            float out = Math.max(Math.max(0, 1 - age / 220f), Math.max(0, (age - LIFE + 280) / 280f));
            ctx.getMatrices().push();
            if (Config.d.animations) ctx.getMatrices().translate(side * out * out * out * 190, 0, 0);
            card(ctx, 0, y, n.title(), n.text(), n.color(), Math.max(0, 1 - age / (float) LIFE));
            ctx.getMatrices().pop();
            y -= 31;
        }
    }
}
