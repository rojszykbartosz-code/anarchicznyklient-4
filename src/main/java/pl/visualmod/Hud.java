package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class Hud {
    public static final Deque<Long> LEFT = new ArrayDeque<>(), RIGHT = new ArrayDeque<>();

    // każdy element rysuje się od punktu (0,0); size() mówi, ile zajmuje (null = nie ma czego pokazać)
    public abstract static class Element {
        public final String id, name;
        private final float defX, defY;
        public int x, y, w, h;
        boolean always; // działa też przy wyłączonym całym HUD

        private final Anim appear = new Anim();
        private long lastShown;
        private float drawX, drawY;

        // przycinanie we współrzędnych elementu (np. przewijany tytuł)
        void clip(DrawContext ctx, int cx, int cy, int cw, int ch) {
            ctx.getMatrices().pop();
            ctx.enableScissor((int) drawX + cx, (int) drawY + cy, (int) drawX + cx + cw, (int) drawY + cy + ch);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(drawX, drawY, 0);
        }

        public boolean visible() { return (Config.d.hud || always) && enabled(); }

        Element(String id, String name, float defX, float defY) {
            this.id = id;
            this.name = name;
            this.defX = defX;
            this.defY = defY;
        }

        // pozycja to ułamek wolnego miejsca, więc działa przy każdej rozdzielczości
        public float[] pos() {
            float[] p = Config.d.hudPos.get(id);
            return p != null && p.length == 2 ? p : new float[]{defX, defY};
        }

        abstract boolean enabled();
        abstract int[] size(boolean preview);
        abstract void draw(DrawContext ctx, boolean preview);

        public void render(DrawContext ctx, boolean preview) {
            int[] s = size(preview);
            if (s == null) {
                w = h = 0;
                return;
            }
            w = s[0];
            h = s[1];
            x = 4 + Math.round(pos()[0] * Math.max(0, ctx.getScaledWindowWidth() - w - 8));
            y = 4 + Math.round(pos()[1] * Math.max(0, ctx.getScaledWindowHeight() - h - 8));
            ctx.getMatrices().push();
            // element wjeżdża od najbliższej krawędzi
            long now = System.currentTimeMillis();
            if (now - lastShown > 250) appear.v = 0;
            lastShown = now;
            float left = preview ? 0 : 1 - appear.to(1, 90);
            float side = pos()[0] < 0.35f ? -1 : pos()[0] > 0.65f ? 1 : 0;
            drawX = x + side * left * (w + 8);
            drawY = side == 0 ? y + left * 14 : y;
            ctx.getMatrices().translate(drawX, drawY, 0);
            draw(ctx, preview);
            ctx.getMatrices().pop();
        }
    }

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    // ---------- informacje i waypointy ----------
    private record Line(String label, String value) {}

    private static List<Line> infoLines() {
        var player = mc().player;
        var p = player.getBlockPos();
        List<Line> out = new ArrayList<>();
        if (Config.d.showTitle) out.add(new Line("Klient", "Anarchiczny"));
        if (Config.d.showFps) out.add(new Line("FPS", String.valueOf(mc().getCurrentFps())));
        if (Config.d.showXyz) out.add(new Line("XYZ", p.getX() + "  " + p.getY() + "  " + p.getZ()));
        if (Config.d.showDir) out.add(new Line("Kierunek", switch (player.getHorizontalFacing()) {
            case NORTH -> "północ";
            case SOUTH -> "południe";
            case EAST -> "wschód";
            default -> "zachód";
        }));
        var entry = mc().getNetworkHandler().getPlayerListEntry(player.getUuid());
        if (Config.d.showPing) out.add(new Line("Ping", (entry == null ? 0 : entry.getLatency()) + " ms"));
        if (Config.d.waypoints && Config.d.showPoints) {
            for (var wp : Waypoints.here()) {
                int dist = (int) Math.sqrt(p.getSquaredDistance(wp.x(), wp.y(), wp.z()));
                out.add(new Line(wp.name(), dist + " m  (" + wp.x() + " " + wp.y() + " " + wp.z() + ")"));
            }
        }
        for (var found : BaseFinder.FOUND) {
            if (out.size() > 14) break;
            int dist = (int) Math.sqrt(p.getSquaredDistance(found.pos()));
            out.add(new Line("Baza", dist + " m  (" + found.pos().toShortString() + ") " + found.what()));
        }
        return out;
    }

    private static final Element INFO = new Element("info", "Informacje", 0, 0) {
        boolean enabled() { return Config.d.infoHud; }

        int[] size(boolean preview) {
            var lines = infoLines();
            if (lines.isEmpty()) return preview ? new int[]{80, 21} : null;
            int max = lines.stream().mapToInt(l -> Ui.width(l.label()) + Ui.width(l.value())).max().orElse(50);
            return new int[]{max + 26, lines.size() * 11 + 10};
        }

        void draw(DrawContext ctx, boolean preview) {
            Theme th = Theme.current();
            Ui.panel(ctx, 0, 0, w, h);
            int yy = 5;
            for (Line l : infoLines()) {
                Ui.text(ctx, l.label(), 8, yy, th.muted());
                Ui.right(ctx, l.value(), w - 8, yy, th.text());
                yy += 11;
            }
        }
    };

    // ---------- lista włączonych modułów ----------
    private static List<String> activeModules() {
        List<String> out = new ArrayList<>();
        for (var m : VisualMod.MODULES) {
            if ((m.category().equals("Ruch") || m.category().equals("Cheaty") || m.name().matches("Tracers|ESP|Nametagi|Fullbright"))
                    && m.on().getAsBoolean()) out.add(m.name());
        }
        return out;
    }

    private static final Element MODULES = new Element("modules", "Lista modułów", 1, 0) {
        boolean enabled() { return Config.d.moduleList; }

        int[] size(boolean preview) {
            var list = activeModules();
            if (list.isEmpty()) return preview ? new int[]{70, 13} : null;
            return new int[]{list.stream().mapToInt(Ui::width).max().orElse(60) + 16, list.size() * 14 - 1};
        }

        void draw(DrawContext ctx, boolean preview) {
            var list = activeModules();
            if (list.isEmpty()) list = List.of("Moduły");
            // po prawej stronie ekranu wyrównujemy do prawej
            boolean right = pos()[0] > 0.5f;
            for (int i = 0; i < list.size(); i++) {
                int row = Ui.width(list.get(i)) + 16, rx = right ? w - row : 0, ry = i * 14;
                Ui.panel(ctx, rx, ry, row, 13);
                ctx.fill(right ? rx + row - 3 : rx + 2, ry + 3, right ? rx + row - 2 : rx + 3, ry + 10,
                        Config.color(i));
                Ui.text(ctx, list.get(i), rx + 8, ry + 2, Theme.current().text());
            }
        }
    };

    // ---------- pasek zbroi ----------
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static List<ItemStack> armor(boolean preview) {
        List<ItemStack> out = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR) out.add(mc().player.getEquippedStack(slot));
        if (preview && out.stream().allMatch(ItemStack::isEmpty)) {
            return List.of(new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS));
        }
        return out;
    }

    private static final Element ARMOR_BAR = new Element("armor", "Pasek zbroi", 0.5f, 0.8f) {
        boolean enabled() { return Config.d.armor; }

        int[] size(boolean preview) {
            return armor(preview).stream().allMatch(ItemStack::isEmpty) ? null : new int[]{4 * 27 - 3, 39};
        }

        private final Anim[] wear = {new Anim(), new Anim(), new Anim(), new Anim()};

        void draw(DrawContext ctx, boolean preview) {
            var items = armor(preview);
            for (int i = 0; i < 4; i++) {
                ItemStack s = items.get(i);
                int xx = i * 27;
                Ui.round(ctx, xx, 0, 24, h, 8, Ui.alpha(Theme.current().track(), 0xB0));
                Ui.round(ctx, xx + 1, 1, 22, h - 2, 7, Ui.alpha(Theme.current().window(), Config.d.opacity * 235 / 100));
                if (s.isEmpty()) {
                    Ui.center(ctx, "–", xx + 12, 13, Theme.current().muted());
                    continue;
                }
                int percent = s.isDamageable() ? Warnings.percent(s) : 100;
                int color = percent > 50 ? 0xFF3FBF8F : percent > 20 ? 0xFFE8A04C : 0xFFE5596A;
                // prawie zniszczony kafelek lekko pulsuje na czerwono
                if (percent <= 20) {
                    int glow = 0x28 + (int) (0x28 * Math.abs(Math.sin(System.currentTimeMillis() / 300.0)));
                    Ui.round(ctx, xx + 1, 1, 22, h - 2, 7, Ui.alpha(color, glow));
                }
                ctx.drawItem(s, xx + 4, 4);
                Ui.center(ctx, percent + "%", xx + 12, 22, Theme.current().text());
                Ui.round(ctx, xx + 5, 33, 14, 2.5f, 2, Theme.current().track());
                float part = wear[i].to(percent / 100f, 150);
                Ui.round(ctx, xx + 5, 33, Math.max(2.5f, 14 * part), 2.5f, 2, color);
            }
        }
    };

    // ---------- lista efektów ----------
    private static List<StatusEffectInstance> effects() {
        return new ArrayList<>(mc().player.getStatusEffects());
    }

    private static String duration(StatusEffectInstance e) {
        if (e.isInfinite()) return "∞";
        int s = e.getDuration() / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private static String effectName(StatusEffectInstance e) {
        String name = e.getEffectType().value().getName().getString();
        return e.getAmplifier() > 0 ? name + " " + (e.getAmplifier() + 1) : name;
    }

    private static void effectCard(DrawContext ctx, int y, int w, String name, String time) {
        Ui.panel(ctx, 0, y, w, 23);
        Ui.text(ctx, name, 27, y + 3, Theme.current().text());
        Ui.text(ctx, time, 27, y + 13, Theme.current().muted());
    }

    private static final Element EFFECTS = new Element("effects", "Efekty", 0, 0.4f) {
        boolean enabled() { return Config.d.effects; }

        int[] size(boolean preview) {
            var list = effects();
            if (list.isEmpty()) return preview ? new int[]{90, 23} : null;
            int max = list.stream().mapToInt(e -> Ui.width(effectName(e))).max().orElse(60);
            return new int[]{max + 35, list.size() * 25 - 2};
        }

        void draw(DrawContext ctx, boolean preview) {
            var list = effects();
            if (list.isEmpty()) {
                effectCard(ctx, 0, w, "Szybkość 2", "1:30");
                return;
            }
            int yy = 0;
            for (StatusEffectInstance e : list) {
                effectCard(ctx, yy, w, effectName(e), duration(e));
                ctx.drawSpriteStretched(RenderLayer::getGuiTextured,
                        mc().getStatusEffectSpriteManager().getSprite(e.getEffectType()), 4, yy + 2, 18, 18);
                yy += 25;
            }
        }
    };

    // ---------- klawisze i CPS ----------
    private static final java.util.Map<Integer, Anim> KEY_ANIMS = new java.util.HashMap<>();

    private static void key(DrawContext ctx, String label, boolean down, int x, int y, int w) {
        float t = KEY_ANIMS.computeIfAbsent(y * 100 + x, k -> new Anim()).to(down ? 1 : 0, 45);
        Ui.panel(ctx, x, y, w, 18);
        if (t > 0.02f) Ui.round(ctx, x, y, w, 18, 5, Ui.alpha(Config.color(0), (int) (255 * t)));
        Ui.center(ctx, label, x + w / 2, y + 5, down ? 0xFFFFFFFF : Theme.current().text());
    }

    private static void key(DrawContext ctx, String label, KeyBinding k, int x, int y, int w) {
        key(ctx, label, k.isPressed(), x, y, w);
    }

    private static int cps(Deque<Long> clicks) {
        long limit = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peekFirst() < limit) clicks.pollFirst();
        return clicks.size();
    }

    private static final Element KEYS = new Element("keys", "Klawisze", 1, 1) {
        boolean enabled() { return Config.d.keys; }

        int[] size(boolean preview) { return new int[]{60, 78}; }

        void draw(DrawContext ctx, boolean preview) {
            var o = mc().options;
            key(ctx, "W", o.forwardKey, 21, 0, 18);
            key(ctx, "A", o.leftKey, 0, 20, 18);
            key(ctx, "S", o.backKey, 21, 20, 18);
            key(ctx, "D", o.rightKey, 42, 20, 18);
            key(ctx, "L " + cps(LEFT), o.attackKey.isPressed(), 0, 40, 29);
            key(ctx, "R " + cps(RIGHT), o.useKey.isPressed(), 31, 40, 29);
            key(ctx, "—", o.jumpKey, 0, 60, 60);
        }
    };

    // ---------- odtwarzacz ----------
    private static String time(long ms) {
        return String.format("%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    // ikona play/następny; dir 1 = w prawo, -1 = w lewo
    private static void triangle(DrawContext ctx, int x, int cy, int dir, int color) {
        for (int i = 0; i < 5; i++) {
            int px = x + i * dir;
            ctx.fill(px, cy - 4 + i, px + 1, cy + 5 - i, color);
        }
    }

    // pozycje przycisków są też używane w HudMouse
    private static final Element SPOTIFY = new Element("music", "Player", 0, 1) {
        boolean enabled() { return Config.d.musicHud; }

        private final Anim[] bars = {new Anim(), new Anim(), new Anim(), new Anim()};
        private final Anim progress = new Anim(), volume = new Anim(), button = new Anim(),
                change = new Anim(), shuffle = new Anim();
        private String shown = "";
        private long since;

        int[] size(boolean preview) {
            return Music.track.isEmpty() && !preview ? null : new int[]{210, 84};
        }

        void draw(DrawContext ctx, boolean preview) {
            Theme th = Theme.current();
            int accent = Config.color(0);
            long now = System.currentTimeMillis();
            Ui.panel(ctx, 0, 0, w, h);

            // „okładka” z equalizerem
            Ui.round(ctx, 8, 8, 36, 36, 6, Ui.alpha(accent, 0x38));
            for (int i = 0; i < 4; i++) {
                float goal = Music.playing ? 5 + 17 * (float) Math.abs(Math.sin(now / (190.0 + i * 47) + i * 1.7)
                        * Math.cos(now / (530.0 - i * 60))) : 4;
                float bar = bars[i].to(goal, 70);
                Ui.round(ctx, 15 + i * 6, 36 - bar, 4, bar, 2, accent);
            }

            String title = Music.track.isEmpty() ? "Nazwa piosenki" : Music.track;
            // nowa piosenka: tytuł wsuwa się z prawej; długi tytuł przewija się
            if (!title.equals(shown)) {
                shown = title;
                since = now;
                change.v = 0;
            }
            float slide = (1 - change.to(1, 110)) * 40;
            int over = Math.max(0, Ui.width(title) - 148);
            float scroll = 0;
            if (over > 0 && Config.d.animations) {
                long travel = over * 45L, cycle = 2 * (travel + 1500);
                long t = (now - since) % cycle;
                if (t > travel + 1500) scroll = over - Math.min(over, (t - travel - 1500 - 1500) / 45f);
                else scroll = Math.min(over, Math.max(0, t - 1500) / 45f);
                scroll = Math.max(0, Math.min(over, scroll));
            }
            clip(ctx, 52, 10, 150, 15);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(52 + slide - scroll, 13, 0);
            Ui.text(ctx, Config.d.animations ? title : Ui.trim(title, 148), 0, 0, th.text());
            ctx.getMatrices().pop();
            ctx.disableScissor();
            Ui.text(ctx, Music.playing ? "Teraz gra" : "Wstrzymane", 52, 27, th.muted());

            float pos = Music.position(), length = Math.max(1, Music.duration);
            float done = progress.to(142 * Math.min(1, pos / length), 60);
            Ui.text(ctx, time((long) (pos * 1000)), 8, 49, th.muted());
            Ui.right(ctx, time((long) (Music.duration * 1000)), 202, 49, th.muted());
            Ui.round(ctx, 34, 52, 142, 3, 1, th.track());
            Ui.round(ctx, 34, 52, done, 3, 1, accent);
            Ui.round(ctx, 31 + done, 50, 7, 7, 4, 0xFFFFFFFF);

            float mix = shuffle.to(Config.d.musicShuffle ? 1 : 0, 80);
            Ui.text(ctx, "MIX", 10, 66, Config.d.musicShuffle ? accent : th.muted());
            if (mix > 0.02f) Ui.round(ctx, 19 - 9 * mix, 76, 18 * mix, 2, 1, accent);
            // cienki pasek głośności pod przyciskami
            float level = volume.to(Config.d.musicVolume / 100f, 80);
            Ui.round(ctx, 160, 77, 43, 2, 1, th.track());
            Ui.round(ctx, 160, 77, 43 * level, 2, 1, accent);
            int icon = th.text();
            // poprzedni
            ctx.fill(72, 66, 74, 75, icon);
            triangle(ctx, 80, 70, -1, icon);
            // play / pauza
            // przycisk „pulsuje” po zmianie play / pauza
            float state = button.to(Music.playing ? 1 : 0, 110);
            float grow = 2.5f * state * (1 - state) * 4;
            Ui.round(ctx, 96 - grow / 2, 61 - grow / 2, 18 + grow, 18 + grow, 9 + grow, accent);
            if (Music.playing) {
                ctx.fill(101, 66, 104, 74, 0xFFFFFFFF);
                ctx.fill(106, 66, 109, 74, 0xFFFFFFFF);
            } else triangle(ctx, 103, 70, 1, 0xFFFFFFFF);
            // następny
            triangle(ctx, 130, 70, 1, icon);
            ctx.fill(136, 66, 138, 75, icon);
            Ui.center(ctx, "–", 164, 66, icon);
            Ui.center(ctx, String.valueOf(Config.d.musicVolume), 182, 66, th.muted());
            Ui.center(ctx, "+", 199, 66, icon);
        }
    };

    // ---------- lista piosenek ----------
    public static final int SONG_ROWS = 8;
    public static int songScroll;
    private static String lastTrack = "";

    private static void clampSongs() {
        songScroll = Math.max(0, Math.min(songScroll, Music.songs.size() - SONG_ROWS));
    }

    private static final Element PLAYLIST = new Element("playlist", "Playlista", 1, 0.45f) {
        boolean enabled() { return Config.d.playlist; }

        private final Anim marker = new Anim();

        int[] size(boolean preview) {
            int rows = Math.max(1, Math.min(SONG_ROWS, Music.songs.size()));
            return new int[]{170, 24 + rows * 14};
        }

        void draw(DrawContext ctx, boolean preview) {
            Theme th = Theme.current();
            // po zmianie piosenki przewiń tak, żeby było ją widać
            if (!Music.track.equals(lastTrack)) {
                lastTrack = Music.track;
                for (int i = 0; i < Music.songs.size(); i++) {
                    if (!Music.name(Music.songs.get(i)).equals(lastTrack)) continue;
                    if (i < songScroll) songScroll = i;
                    if (i >= songScroll + SONG_ROWS) songScroll = i - SONG_ROWS + 1;
                }
            }
            clampSongs();
            Ui.panel(ctx, 0, 0, w, h);
            Ui.text(ctx, "Playlista", 8, 5, th.text());
            Ui.right(ctx, String.valueOf(Music.songs.size()), w - 8, 5, th.muted());
            ctx.fill(8, 17, w - 8, 18, th.track());
            if (Music.songs.isEmpty()) {
                Ui.text(ctx, "Brak plików mp3 / ogg", 8, 22, th.muted());
                return;
            }
            for (int i = 0; i < Music.songs.size(); i++) {
                if (!Music.name(Music.songs.get(i)).equals(Music.track)) continue;
                float at = marker.to(i - songScroll, 80);
                if (at > -0.5f && at < SONG_ROWS - 0.5f) {
                    Ui.round(ctx, 4, 20 + at * 14, w - 8, 14, 4, Ui.alpha(Config.color(0), 0x40));
                }
                break;
            }
            for (int row = 0; row < SONG_ROWS && songScroll + row < Music.songs.size(); row++) {
                int i = songScroll + row, yy = 20 + row * 14;
                String name = Music.name(Music.songs.get(i));
                boolean current = name.equals(Music.track);
                Ui.text(ctx, String.valueOf(i + 1), 8, yy + 2, current ? Config.color(0) : th.muted());
                Ui.text(ctx, Ui.trim(name, w - 36), 26, yy + 2, current ? th.text() : th.muted());
            }
        }
    };

    private static final Element NOTIFY = new Element("notify", "Powiadomienia", 1, 0.78f) {
        boolean enabled() { return Config.d.notifications; }

        int[] size(boolean preview) {
            int count = Extras.visibleNotes();
            if (count == 0 && !preview) return null;
            return new int[]{180, Math.max(1, count) * 31 - 3};
        }

        void draw(DrawContext ctx, boolean preview) { Extras.draw(ctx, preview, h, pos()[0] < 0.5f ? -1 : 1); }
    };

    // ---------- ostrzeżenia o niszczeniu ----------
    private static List<ItemStack> damaged(boolean preview) {
        List<ItemStack> out = Warnings.damaged();
        if (preview && out.isEmpty()) return List.of(new ItemStack(Items.ELYTRA));
        return out;
    }

    private static String warning(ItemStack s) {
        return s.getName().getString() + " " + Warnings.percent(s) + "%";
    }

    private static final Element WARNINGS = new Element("warnings", "Ostrzeżenia", 0.5f, 0.22f) {
        boolean enabled() { return Config.d.warn; }

        int[] size(boolean preview) {
            var list = damaged(preview);
            if (list.isEmpty()) return null;
            return new int[]{list.stream().mapToInt(s -> Ui.width(warning(s))).max().orElse(80) + 34, list.size() * 20 - 2};
        }

        void draw(DrawContext ctx, boolean preview) {
            boolean blink = System.currentTimeMillis() / 400 % 2 == 0;
            int yy = 0;
            for (ItemStack s : damaged(preview)) {
                Ui.panel(ctx, 0, yy, w, 18);
                Ui.round(ctx, 2, yy + 3, 2, 12, 1, blink ? 0xFFE5596A : 0xFF7A3038);
                ctx.drawItem(s, 6, yy + 1);
                Ui.text(ctx, warning(s), 26, yy + 5, Theme.current().text());
                yy += 20;
            }
        }
    };

    private static final Element TARGET = new Element("target", "Target HUD", 0.62f, 0.62f) {
        boolean enabled() { return Config.d.targetHud; }

        int[] size(boolean preview) {
            return Effects.target() == null && !preview ? null : new int[]{150, 56};
        }

        void draw(DrawContext ctx, boolean preview) { TargetHud.draw(ctx, preview); }
    };

    public static final List<Element> ELEMENTS =
            List.of(INFO, MODULES, ARMOR_BAR, EFFECTS, KEYS, SPOTIFY, PLAYLIST, WARNINGS, TARGET, NOTIFY);

    static {
        WARNINGS.always = TARGET.always = NOTIFY.always = true;
    }

    public static void render(DrawContext ctx) {
        var mc = mc();
        if (mc.player == null || mc.options.hudHidden || mc.currentScreen instanceof HudEditorScreen) return;
        for (Element e : ELEMENTS) {
            if (e.visible()) e.render(ctx, false);
        }
    }
}
