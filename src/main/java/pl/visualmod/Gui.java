package pl.visualmod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.*;
import java.util.function.*;

// LPM włącza, PPM otwiera opcje w panelu po prawej
public class Gui extends Screen {
    private static final class Opt {
        String name;
        BooleanSupplier on;           // przełącznik
        IntSupplier get; IntConsumer set; int min, max; // suwak
        Runnable click;
        BooleanSupplier chosen;       // ptaszek przy aktualnym wyborze
        boolean danger;               // wymaga drugiego kliknięcia
    }

    private static final class Item {
        String cat, name, desc = "";
        BooleanSupplier on;
        Runnable click;
        KeyBinding key;
        float anim, hover;
        final List<Opt> opts = new ArrayList<>();

        Item toggle(String n, BooleanSupplier on, Runnable click) {
            Opt o = button(n, click); o.on = on; return this;
        }
        Item slider(String n, IntSupplier get, IntConsumer set, int min, int max) {
            Opt o = button(n, null); o.get = get; o.set = set; o.min = min; o.max = max; return this;
        }
        Opt button(String n, Runnable click) {
            Opt o = new Opt(); o.name = n; o.click = click; opts.add(o); return o;
        }
    }

    private static final String[] CATS = {"Cheaty", "Visuals", "HUD", "Base", "Muzyka", "Wygląd"};
    private static final int W = 420, H = 236, SIDE = 88, LIST_W = 170, ROW = 30, OPT = 22, TOP = 34, VIEW = 180;
    private static final Map<String, String> HELP = Map.ofEntries(
            Map.entry("Auto Repair", "/repair przy kopaniu"), Map.entry("NoFall", "Bez obrażeń z upadku"),
            Map.entry("Auto Totem", "Totem do drugiej ręki"), Map.entry("Auto Armor", "Zakłada lepszą zbroję"),
            Map.entry("Storage ESP", "Ramki na skrzyniach"), Map.entry("Scaffold", "Bloki pod nogami"),
            Map.entry("Auto Walk", "Idzie sam"), Map.entry("Auto Tool", "Najlepsze narzędzie"),
            Map.entry("Kill Aura", "Atakuje w zasięgu"), Map.entry("Auto Base Finder", "Kopie i idzie do bazy"),
            Map.entry("Freecam", "Kamera lata osobno"),
            Map.entry("No Push", "Nic Cię nie wypycha"),
            Map.entry("Toggle Sprint", "Sprint włącza się sam"),
            Map.entry("Tracers", "Linie do celów"),
            Map.entry("ESP", "Ramki wokół celów"),
            Map.entry("Nametagi", "Nick, serca, sprzęt"),
            Map.entry("Friend (celuj)", "Dodaje gracza do listy"),
            Map.entry("Base Finder", "Szuka skrzynek i farm"),
            Map.entry("Zoom (trzymaj)", "Trzymaj klawisz"),
            Map.entry("Freelook", "Rozglądanie na boki"),
            Map.entry("Jump Circle", "Koło po skoku"),
            Map.entry("Lista efektów", "Mikstury i ich czas"),
            Map.entry("Podgląd shulkera", "Zawartość po najechaniu"),
            Map.entry("Niska tarcza", "Tarcza mniej zasłania"),
            Map.entry("Mouse Tweaks", "Szybsze przekładanie"),
            Map.entry("Low Fire", "Ogień niżej na ekranie"),
            Map.entry("No Hurt Cam", "Bez trzęsienia kamery"),
            Map.entry("China Hat", "Kapelusz nad głową"),
            Map.entry("Cząsteczki: ślad", "Ślad za postacią"),
            Map.entry("Cząsteczki: hit", "Efekt przy uderzeniu"),
            Map.entry("Pierścień na celu", "Zaznacza cel"),
            Map.entry("Hit Marker", "Znacznik trafienia"),
            Map.entry("Celownik", "Własny celownik"),
            Map.entry("Dźwięki hita", "Dźwięk przy trafieniu"),
            Map.entry("Ukryj nick", "Podmienia Twój nick"),
            Map.entry("Powiadomienia", "Dymki o zmianach"),
            Map.entry("Wzmianki na czacie", "Gdy ktoś pisze Twój nick"),
            Map.entry("Target HUD", "Info o przeciwniku"),
            Map.entry("Viewmodel", "Ułożenie ręki"),
            Map.entry("Fullbright", "Widać w ciemności"),
            Map.entry("HUD", "Wszystkie napisy HUD"),
            Map.entry("Pasek zbroi", "Wytrzymałość zbroi"),
            Map.entry("Keystrokes", "Klawisze i CPS"),
            Map.entry("Waypointy", "Zapisane miejsca"),
            Map.entry("Player HUD", "Odtwarzacz na ekranie"),
            Map.entry("Informacje", "FPS, koordynaty, ping"),
            Map.entry("Lista modułów", "Co masz włączone"),
            Map.entry("Playlista", "Lista piosenek"),
            Map.entry("Alerty", "Niska wytrzymałość"),
            Map.entry("Menu", "Klawisz tego menu"),
            Map.entry("Styl GUI", "Motyw i kolory"),
            Map.entry("Otwórz folder", "Tu wrzuć mp3 / ogg"),
            Map.entry("Odśwież listę", "Po dodaniu piosenek"));

    public static String wanted;
    private static int tab;
    private static Item selected;
    private final List<Item> items = new ArrayList<>();
    private TextFieldWidget search;
    private KeyBinding binding;
    private Opt dragging, confirm; // confirm: czeka na drugie kliknięcie
    private int scroll, optScroll;
    private final long opened = System.currentTimeMillis();
    private long last = opened;

    public Gui() {
        super(Text.literal("Anarchiczny Klient"));
        // jednorazowo włącza nowy wygląd
        if (Config.d.uiVersion < 2) {
            Config.d.uiVersion = 2;
            Config.d.newLook = true;
            Config.d.theme = 0;
            Config.d.color = Theme.ALL[0].accent();
        }
        Item previous = selected;
        selected = null;
        for (VisualMod.Module m : VisualMod.MODULES) {
            String n = m.name();
            if (n.equals("Gracze") || n.equals("Wrogie moby")) continue; // są w opcjach Tracers/ESP
            boolean spotify = n.startsWith("Muzyka:");
            String cat = n.equals("Menu") ? "Wygląd" : spotify ? "Muzyka"
                    : n.equals("Base Finder") ? "Base"
                    : m.category().equals("Ruch") || m.category().equals("Render") || n.equals("Fullbright") ? "Cheaty"
                    : m.category();
            boolean action = spotify || n.equals("Menu") || n.startsWith("Friend") || n.startsWith("Zoom") || n.equals("Freelook");
            Item i = add(cat, spotify ? n.substring(8) : n, action ? null : m.on(), m.action());
            i.key = m.key();
            if (n.equals("Menu") || n.equals("Freelook")) i.click = () -> {};
            options(i);
        }
        Item alerts = add("HUD", "Alerty", () -> Config.d.warn, () -> Config.d.warn ^= true)
                .toggle("Dźwięk", () -> Config.d.warnSound, () -> Config.d.warnSound ^= true)
                .slider("Próg %", () -> Config.d.warnPercent, v -> Config.d.warnPercent = v, 1, 90)
                .toggle("Kilof", () -> Config.d.warnPick, () -> Config.d.warnPick ^= true)
                .toggle("Miecz", () -> Config.d.warnSword, () -> Config.d.warnSword ^= true)
                .toggle("Elytra", () -> Config.d.warnElytra, () -> Config.d.warnElytra ^= true)
                .toggle("Hełm", () -> Config.d.warnHelmet, () -> Config.d.warnHelmet ^= true)
                .toggle("Klata", () -> Config.d.warnChest, () -> Config.d.warnChest ^= true)
                .toggle("Spodnie", () -> Config.d.warnLegs, () -> Config.d.warnLegs ^= true)
                .toggle("Buty", () -> Config.d.warnBoots, () -> Config.d.warnBoots ^= true);
        alerts.desc = HELP.get("Alerty");

        Music.scan();
        add("Muzyka", "Otwórz folder", null, () -> net.minecraft.util.Util.getOperatingSystem().open(Music.DIR.toFile()));
        add("Muzyka", "Odśwież listę", null, () -> client.setScreen(new Gui()));
        for (int s = 0; s < Music.songs.size(); s++) {
            int song = s;
            add("Muzyka", "♪ " + Music.name(Music.songs.get(s)), null, () -> Music.play(song));
        }

        Item look = add("Wygląd", "Styl GUI", null, () -> {});
        for (int i = 0; i < Theme.ALL.length; i++) {
            int index = i;
            look.button("Motyw: " + Theme.ALL[i].name(), () -> {
                Config.d.theme = index;
                Config.d.color = Theme.ALL[index].accent();
            }).chosen = () -> Theme.current() == Theme.ALL[index];
        }
        look.button("Zmień kolor akcentu", Config::nextColor);
        look.slider("Rogi", () -> Config.d.corners, v -> Config.d.corners = v, 0, 10)
                .slider("Krycie %", () -> Config.d.opacity, v -> Config.d.opacity = v, 40, 100)
                .toggle("Dźwięki menu", () -> Config.d.uiSounds, () -> Config.d.uiSounds ^= true)
                .toggle("Animacje", () -> Config.d.animations, () -> Config.d.animations ^= true)
                .toggle("Przyciemnienie", () -> Config.d.dim, () -> Config.d.dim ^= true);

        if (wanted != null) {
            for (Item i : items) {
                if (!i.name.equals(wanted)) continue;
                selected = i;
                tab = List.of(CATS).indexOf(i.cat);
            }
            wanted = null;
        } else if (previous != null) for (Item i : items) if (i.name.equals(previous.name)) selected = i;
    }

    private Item add(String cat, String name, BooleanSupplier on, Runnable click) {
        Item i = new Item();
        i.cat = cat; i.name = name; i.on = on; i.click = click;
        i.desc = HELP.getOrDefault(name, "");
        items.add(i);
        return i;
    }

    private void options(Item i) {
        switch (i.name) {
            case "Freecam" -> i.slider("Prędkość x10", () -> (int) Math.round(Config.d.speed * 10),
                    v -> Config.d.speed = v / 10.0, 2, 20);
            case "Tracers" -> targets(i.slider("Zasięg od", () -> Config.d.tracerMin,
                            v -> Config.d.tracerMin = Math.min(v, Config.d.tracerMax), 0, 512)
                    .slider("Zasięg do", () -> Config.d.tracerMax,
                            v -> Config.d.tracerMax = Math.max(v, Config.d.tracerMin), 0, 512));
            case "ESP", "Nametagi" -> {
                i.slider("Zasięg od", () -> Config.d.espMin, v -> Config.d.espMin = Math.min(v, Config.d.espMax), 0, 512)
                        .slider("Zasięg do", () -> Config.d.espMax, v -> Config.d.espMax = Math.max(v, Config.d.espMin), 0, 512);
                if (i.name.equals("ESP")) targets(i);
                else tags(i);
            }
            case "Zoom (trzymaj)" -> i.slider("Przybliżenie", () -> Config.d.zoom, v -> Config.d.zoom = v, 2, 10);
            case "Base Finder" -> {
                i.slider("Min. skrzynek", () -> Config.d.bfMin, v -> Config.d.bfMin = v, 1, 100)
                        .slider("Promień", () -> Config.d.bfRadius, v -> Config.d.bfRadius = v, 8, 128)
                        .toggle("Shulkery", () -> Config.d.bfShulkers, () -> Config.d.bfShulkers ^= true)
                        .toggle("Farmy", () -> Config.d.bfFarms, () -> Config.d.bfFarms ^= true)
                        .toggle("Znaczniki", () -> Config.d.bfMarkers, () -> Config.d.bfMarkers ^= true);
                i.button("Zapisz jako waypointy", BaseFinder::saveWaypoints);
                i.button("Wyczyść listę", BaseFinder::clear).danger = true;
            }
            case "Viewmodel" -> i.button("Ustaw rękę", () -> client.setScreen(new ViewmodelScreen(this)));
            case "HUD" -> {
                i.button("Edytor HUD", () -> client.setScreen(new HudEditorScreen(this)));
                i.toggle("FPS", () -> Config.d.showFps, () -> Config.d.showFps ^= true)
                        .toggle("Koordynaty", () -> Config.d.showXyz, () -> Config.d.showXyz ^= true)
                        .toggle("Strona świata", () -> Config.d.showDir, () -> Config.d.showDir ^= true)
                        .toggle("Ping", () -> Config.d.showPing, () -> Config.d.showPing ^= true)
                        .toggle("Nazwa klienta", () -> Config.d.showTitle, () -> Config.d.showTitle ^= true)
                        .toggle("Lista waypointów", () -> Config.d.showPoints, () -> Config.d.showPoints ^= true);
            }
            case "Cząsteczki: hit" -> {
                i.button("Styl: Gwiazdki", () -> Config.d.sparkStyle = 0).chosen = () -> Config.d.sparkStyle == 0;
                i.button("Styl: Kulki", () -> Config.d.sparkStyle = 1).chosen = () -> Config.d.sparkStyle == 1;
                i.button("Styl: Serca", () -> Config.d.sparkStyle = 2).chosen = () -> Config.d.sparkStyle == 2;
                i.slider("Ilość", () -> Config.d.sparkCount, v -> Config.d.sparkCount = v, 4, 60)
                        .slider("Wielkość", () -> Config.d.sparkSize, v -> Config.d.sparkSize = v, 4, 40);
            }
            case "Dźwięki hita" -> {
                for (int k = 0; k < Extras.SOUNDS.length; k++) {
                    int type = k;
                    i.button("Styl: " + Extras.SOUNDS[k], () -> {
                        Config.d.hitSoundType = type;
                        Extras.playHit(); // od razu słychać wybór
                    }).chosen = () -> Math.floorMod(Config.d.hitSoundType, Extras.SOUNDS.length) == type;
                }
                i.slider("Głośność %", () -> Config.d.hitVolume, v -> Config.d.hitVolume = v, 0, 100);
            }
            case "Auto Repair" -> i.slider("Próg użyć", () -> Config.d.repairAt, v -> Config.d.repairAt = v, 20, 500);
            case "Celownik" -> i.slider("Przerwa", () -> Config.d.crossGap, v -> Config.d.crossGap = v, 0, 10)
                    .slider("Długość", () -> Config.d.crossLen, v -> Config.d.crossLen = v, 1, 12);
            case "Waypointy" -> {
                i.button("Dodaj tutaj", () -> Waypoints.add("WP" + (Waypoints.here().size() + 1)));
                i.button("Usuń z tego świata", () -> Config.d.points.removeAll(Waypoints.here())).danger = true;
            }
            case "Freelook" -> i.toggle("Przełączanie", () -> Config.d.lookToggle, () -> {
                        Config.d.lookToggle ^= true;
                        Freelook.latched = false;
                    })
                    .slider("Odległość", () -> Config.d.lookDist, v -> Config.d.lookDist = v, 2, 10);
            case "Jump Circle" -> i.slider("Wielkość", () -> Config.d.jcRadius, v -> Config.d.jcRadius = v, 6, 40)
                    .slider("Czas x0.1s", () -> Config.d.jcTime, v -> Config.d.jcTime = v, 4, 30)
                    .slider("Grubość", () -> Config.d.jcWidth, v -> Config.d.jcWidth = v, 5, 80)
                    .toggle("Podwójny", () -> Config.d.jcDouble, () -> Config.d.jcDouble ^= true)
                    .toggle("Też przy lądowaniu", () -> Config.d.jcLand, () -> Config.d.jcLand ^= true);
            case "Player HUD" -> {
                i.toggle("Losowo", () -> Config.d.musicShuffle, () -> Config.d.musicShuffle ^= true)
                        .slider("Głośność", () -> Config.d.musicVolume, v -> Music.volume(v - Config.d.musicVolume), 0, 100);
            }
            default -> {}
        }
    }

    private void tags(Item i) {
        i.button("Styl: Pełny", () -> preset(true, true, true, true, true, 100, 65));
        i.button("Styl: PvP", () -> preset(true, true, false, true, false, 115, 80));
        i.button("Styl: Minimalny", () -> preset(true, false, false, false, true, 85, 35));
        i.toggle("Serca", () -> Config.d.tagHealth, () -> Config.d.tagHealth ^= true)
                .toggle("Pasek życia", () -> Config.d.tagBar, () -> Config.d.tagBar ^= true)
                .toggle("Punkty zbroi", () -> Config.d.tagArmor, () -> Config.d.tagArmor ^= true)
                .toggle("Przedmioty", () -> Config.d.tagItems, () -> Config.d.tagItems ^= true)
                .toggle("Dystans", () -> Config.d.tagDist, () -> Config.d.tagDist ^= true)
                .slider("Rozmiar %", () -> Config.d.tagScale, v -> Config.d.tagScale = v, 50, 200)
                .slider("Tło %", () -> Config.d.tagBg, v -> Config.d.tagBg = v, 0, 100);
    }

    private static void preset(boolean health, boolean bar, boolean armor, boolean items, boolean dist,
                               int scale, int bg) {
        Config.d.tagHealth = health;
        Config.d.tagBar = bar;
        Config.d.tagArmor = armor;
        Config.d.tagItems = items;
        Config.d.tagDist = dist;
        Config.d.tagScale = scale;
        Config.d.tagBg = bg;
    }

    private void targets(Item i) {
        i.toggle("Gracze", () -> Config.d.players, () -> Config.d.players ^= true)
                .toggle("Wrogie moby", () -> Config.d.mobs, () -> Config.d.mobs ^= true)
                .toggle("Kolor wg dystansu", () -> Config.d.distColor, () -> Config.d.distColor ^= true);
    }

    // w zakładce Muzyka szuka piosenek, w pozostałych modułów
    private List<Item> visible() {
        String q = plain(search.getText().trim());
        boolean music = tab == 4;
        return items.stream().filter(i -> q.isEmpty() ? i.cat.equals(CATS[tab])
                : (!music || i.name.startsWith("♪")) && plain(i.name).contains(q)).toList();
    }

    // bez wielkości liter i polskich znaków: "lodz" znajdzie "Łódź"
    private static String plain(String s) {
        return java.text.Normalizer.normalize(s.toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('ł', 'l');
    }

    // moduły bez akcji pod lewym przyciskiem otwierają od razu ustawienia
    private static boolean onlyOptions(Item i) {
        return i.name.equals("Menu") || i.name.equals("Freelook") || i.name.startsWith("Zoom") || i.name.equals("Styl GUI");
    }

    private static boolean hasOptions(Item i) { return i.key != null || !i.opts.isEmpty(); }

    // opis wybranego modułu połamany na linie
    private List<String> about() {
        List<String> out = new ArrayList<>();
        if (selected == null || selected.desc.isEmpty()) return out;
        String line = "";
        for (String word : selected.desc.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (Ui.width(next) > optW() - 16 && !line.isEmpty()) {
                out.add(line);
                line = word;
            } else line = next;
        }
        out.add(line);
        return out;
    }

    // wysokość nagłówka panelu opcji
    private int head() { return 22 + about().size() * 10; }

    private int maxScroll(int count) { return Math.max(0, count * ROW - VIEW); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }
    private int listX() { return left() + SIDE + 6; }
    private int optX() { return listX() + LIST_W + 6; }
    private int optW() { return left() + W - 6 - optX(); }
    private int viewH() { return VIEW; }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int x = a >>> s & 255, y = b >>> s & 255;
            out |= (int) (x + (y - x) * t) << s;
        }
        return out;
    }

    private String keyName(KeyBinding k) {
        return k.isUnbound() ? "brak" : k.getBoundKeyLocalizedText().getString();
    }

    @Override
    protected void init() {
        String query = search == null ? "" : search.getText();
        // pole jest niewidoczne, tekst rysujemy sami naszą czcionką
        search = new TextFieldWidget(textRenderer, searchX(), top() + 9, 130, 16, Text.literal("Szukaj"));
        search.setText(query);
        search.setChangedListener(s -> scroll = 0);
        addSelectableChild(search);
    }

    private int searchX() { return left() + W - 222; }
    private int editorX() { return left() + W - 84; }

    private float smooth;
    private final Anim tabMarker = new Anim();

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        long now = System.currentTimeMillis();
        float ease = Config.d.animations ? Math.min(1, (now - last) / 80f) : 1;
        float open = Config.d.animations ? Math.min(1, (now - opened) / 150f) : 1;
        last = now;
        smooth += (scroll - smooth) * ease;
        Theme th = Theme.current();
        int x = left(), y = top(), accent = Config.color(0);

        if (Config.d.dim) ctx.fill(0, 0, width, height, mix(0, 0xA0000000, open));

        // okno
        Ui.round(ctx, x - 1, y - 1, W + 2, H + 2, 8, th.track());
        Ui.round(ctx, x, y, W, H, 7, Ui.alpha(th.window(), Config.d.opacity * 255 / 100));
        ctx.fill(x, y + TOP - 2, x + W, y + TOP - 1, th.track());
        ctx.fill(x + SIDE, y + TOP - 1, x + SIDE + 1, y + H, th.track());

        // nagłówek
        Ui.round(ctx, x + 10, y + 12, 3, 9, 1, accent);
        Ui.text(ctx, "Anarchiczny", x + 18, y + 12, th.text());
        Ui.text(ctx, "klient", x + 21 + Ui.width("Anarchiczny"), y + 12, th.muted());
        Ui.round(ctx, searchX(), y + 8, 132, 17, 5, search.isFocused() ? th.hover() : th.card());
        String query = search.getText();
        String shown = query.isEmpty() && !search.isFocused() ? (tab == 4 ? "Szukaj piosenki" : "Szukaj modułu") : query;
        String caret = search.isFocused() && now / 500 % 2 == 0 ? "|" : "";
        Ui.text(ctx, Ui.trim(shown, 116) + caret, searchX() + 7, y + 12, query.isEmpty() ? th.muted() : th.text());
        Ui.round(ctx, editorX(), y + 8, 76, 17, 5, inside(mx, my, editorX(), y + 8, 76, 17) ? th.hover() : th.card());
        Ui.center(ctx, "Edytor HUD", editorX() + 38, y + 12, th.text());

        // zakładki; podświetlenie płynnie przesuwa się do wybranej
        if (tabMarker.v == 0) tabMarker.v = tab * 22 + 1;
        Ui.round(ctx, x + 6, y + TOP + 1 + tabMarker.to(tab * 22 + 1, 60), SIDE - 12, 19, 5, Ui.alpha(accent, 0x30));
        for (int c = 0; c < CATS.length; c++) {
            int by = y + TOP + 2 + c * 22;
            boolean hover = inside(mx, my, x + 6, by, SIDE - 12, 19);
            if (hover && c != tab) Ui.round(ctx, x + 6, by, SIDE - 12, 19, 5, th.card());
            Ui.text(ctx, CATS[c], x + 14, by + 5, c == tab || hover ? th.text() : th.muted());
            String cat = CATS[c];
            long active = items.stream().filter(i -> i.cat.equals(cat) && i.on != null && i.on.getAsBoolean()).count();
            if (active > 0) Ui.right(ctx, String.valueOf(active), x + SIDE - 11, by + 5, accent);
        }

        // lista modułów
        List<Item> list = visible();
        ctx.enableScissor(listX(), y + TOP, listX() + LIST_W, y + TOP + VIEW);
        for (int i = 0; i < list.size(); i++) {
            Item it = list.get(i);
            int cy = y + TOP + i * ROW - Math.round(smooth);
            if (cy + ROW < y + TOP || cy > y + TOP + VIEW) continue;
            boolean hover = inside(mx, my, listX(), cy, LIST_W, ROW - 3);
            boolean song = it.name.startsWith("♪");
            boolean on = it.on != null && it.on.getAsBoolean() || it.name.equals("♪ " + Music.track);
            it.hover += ((hover ? 1 : 0) - it.hover) * ease;
            it.anim += ((on ? 1 : 0) - it.anim) * ease;
            if (it == selected) Ui.round(ctx, listX(), cy, LIST_W, ROW - 3, 5, Ui.alpha(accent, 0x90));
            Ui.round(ctx, listX() + 1, cy + 1, LIST_W - 2, ROW - 5, 4, mix(th.card(), th.hover(), it.hover));
            int room = LIST_W - (it.on != null ? 56 : 34);
            Ui.text(ctx, Ui.trim(song ? it.name.substring(2) : it.name, room), listX() + 9,
                    cy + (it.desc.isEmpty() ? 9 : 4), on && song ? accent : th.text());
            if (!it.desc.isEmpty()) Ui.text(ctx, Ui.trim(it.desc, room), listX() + 9, cy + 15, th.muted());
            if (it.on != null) Ui.toggle(ctx, listX() + LIST_W - 25, cy + 8, it.anim);
            // trzy kropki = ustawienia
            if (hasOptions(it)) {
                int bx = listX() + LIST_W - (it.on != null ? 45 : 23);
                boolean over = inside(mx, my, bx, cy + 5, 16, 16);
                Ui.round(ctx, bx, cy + 5, 16, 16, 4, over ? Ui.alpha(accent, 0x70) : th.track());
                for (int d = 0; d < 3; d++) ctx.fill(bx + 4 + d * 3, cy + 12, bx + 6 + d * 3, cy + 14, th.text());
            }
        }
        ctx.disableScissor();
        if (maxScroll(list.size()) > 0) {
            int bar = Math.max(16, VIEW * VIEW / (list.size() * ROW));
            int by = y + TOP + Math.round((VIEW - bar) * Math.min(1, smooth / maxScroll(list.size())));
            ctx.fill(listX() + LIST_W + 2, by, listX() + LIST_W + 4, by + bar, th.muted());
        }

        // panel opcji
        Ui.round(ctx, optX(), y + TOP + 1, optW(), VIEW - 1, 6, th.side());
        if (selected == null) {
            int tx = optX() + 8, ty = y + TOP + 10;
            Ui.text(ctx, "Jak to działa", tx, ty, th.text());
            String[][] tips = {{"Kliknij moduł", "włącza / wyłącza"}, {"Kliknij kropki", "ustawienia i klawisz"},
                    {"Zacznij pisać", "szuka modułu"}, {"Edytor HUD", "układa ekran"}};
            for (int i = 0; i < tips.length; i++) {
                Ui.text(ctx, tips[i][0], tx, ty + 20 + i * 28, accent);
                Ui.text(ctx, tips[i][1], tx, ty + 31 + i * 28, th.muted());
            }
        } else {
            Ui.text(ctx, Ui.trim(selected.name, optW() - 16), optX() + 8, y + TOP + 7, th.text());
            List<String> lines = about();
            for (int i = 0; i < lines.size(); i++) Ui.text(ctx, lines.get(i), optX() + 8, y + TOP + 18 + i * 10, th.muted());
            ctx.fill(optX() + 8, y + TOP + head() - 2, optX() + optW() - 8, y + TOP + head() - 1, th.track());
            ctx.enableScissor(optX(), y + TOP + head(), optX() + optW(), y + TOP + VIEW - 3);
            int oy = y + TOP + head() - optScroll, ox = optX() + 8, ow = optW() - 16;
            if (selected.key != null) {
                Ui.round(ctx, ox - 4, oy, ow + 8, OPT - 3, 4, binding != null ? th.hover() : th.card());
                Ui.text(ctx, "Klawisz", ox, oy + 5, th.text());
                Ui.right(ctx, binding == selected.key ? "…" : Ui.trim(keyName(selected.key), 60), ox + ow, oy + 5,
                        accent);
                oy += OPT;
            }
            for (Opt o : selected.opts) {
                Ui.round(ctx, ox - 4, oy, ow + 8, OPT - 3, 4,
                        inside(mx, my, ox - 4, oy, ow + 8, OPT - 3) ? th.hover() : th.card());
                String label = o == confirm ? "Kliknij ponownie" : o.name;
                Ui.text(ctx, Ui.trim(label, ow - 24), ox, oy + (o.get != null ? 2 : 5), o.danger ? 0xFFE5596A : th.text());
                if (o.chosen != null && o.chosen.getAsBoolean()) Ui.right(ctx, "✓", ox + ow, oy + 5, accent);
                if (o.on != null) Ui.toggle(ctx, ox + ow - 18, oy + 4, o.on.getAsBoolean() ? 1 : 0);
                else if (o.get != null) {
                    Ui.right(ctx, String.valueOf(o.get.getAsInt()), ox + ow, oy + 2, accent);
                    int fill = ow * Math.max(0, Math.min(o.max, o.get.getAsInt()) - o.min) / (o.max - o.min);
                    Ui.round(ctx, ox, oy + 14, ow, 2, 1, th.track());
                    Ui.round(ctx, ox, oy + 14, fill, 2, 1, accent);
                    Ui.round(ctx, ox + fill - 3, oy + 12, 6, 6, 3, 0xFFFFFFFF);
                }
                oy += OPT;
            }
            ctx.disableScissor();
        }

        if (list.isEmpty()) Ui.text(ctx, "Nic nie znaleziono", listX() + 8, y + TOP + 8, th.muted());
        String help = tab == 4 ? "Kliknij piosenkę, żeby ją włączyć" : "Kliknij, żeby włączyć  ·  Esc zamyka";
        if (binding != null) help = "Naciśnij klawisz  ·  Esc usuwa bind";
        Ui.text(ctx, help, listX(), y + H - 16, th.muted());
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (binding != null) {
            if (button >= 2) bind(InputUtil.Type.MOUSE.createFromCode(button));
            else binding = null;
            return true;
        }
        if (button == 0 && inside(mx, my, editorX(), top() + 8, 76, 17)) {
            client.setScreen(new HudEditorScreen(this));
            return true;
        }
        for (int c = 0; c < CATS.length; c++) {
            if (inside(mx, my, left() + 6, top() + TOP + 2 + c * 22, SIDE - 12, 19)) {
                tab = c;
                scroll = 0;
                search.setText("");
                setFocused(null);
                return true;
            }
        }
        List<Item> list = visible();
        if (inside(mx, my, listX(), top() + TOP, LIST_W, viewH())) {
            int i = (int) (my - top() - TOP + scroll) / ROW;
            if (i < list.size()) {
                Item it = list.get(i);
                int cy = top() + TOP + i * ROW - scroll;
                int bx = listX() + LIST_W - (it.on != null ? 45 : 23);
                boolean dots = hasOptions(it) && inside(mx, my, bx, cy + 5, 16, 16);
                if (button == 1 && hasOptions(it) || button == 0 && (dots || onlyOptions(it))) {
                    selected = it;
                    optScroll = 0;
                    confirm = null;
                    Sounds.ui("ui");
                } else if (button == 0) it.click.run();
                return true;
            }
        }
        if (selected != null && button == 0 && inside(mx, my, optX(), top() + TOP + head(), optW(), VIEW - head() - 3)) {
            int i = (int) (my - top() - TOP - head() + optScroll) / OPT;
            if (selected.key != null) {
                if (i == 0) {
                    binding = selected.key;
                    setFocused(null);
                    return true;
                }
                i--;
            }
            if (i < selected.opts.size()) {
                Opt o = selected.opts.get(i);
                if (o.get != null) {
                    dragging = o;
                    slide(mx);
                } else if (o.danger && confirm != o) {
                    confirm = o;
                } else {
                    confirm = null;
                    o.click.run();
                }
                return true;
            }
        }
        if (super.mouseClicked(mx, my, button)) return true;
        setFocused(null);
        return false;
    }

    private void slide(double mx) {
        double t = Math.max(0, Math.min(1, (mx - optX() - 8) / (optW() - 16)));
        dragging.set.accept(dragging.min + (int) Math.round(t * (dragging.max - dragging.min)));
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(mx, my, button, dx, dy);
        slide(mx);
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int step = (int) Math.signum(vertical);
        if (selected != null && mx >= optX()) {
            int count = selected.opts.size() + (selected.key != null ? 1 : 0);
            optScroll = Math.max(0, Math.min(count * OPT - (VIEW - head() - 3), optScroll - step * OPT));
        } else {
            scroll = Math.max(0, Math.min(visible().size() * ROW - viewH(), scroll - step * ROW));
        }
        return true;
    }

    // pisanie od razu trafia do wyszukiwarki
    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (binding == null && !search.isFocused()) setFocused(search);
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (binding != null) {
            bind(key == GLFW.GLFW_KEY_ESCAPE ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(key, scan));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER && tab == 4 && search.isFocused() && !search.getText().isBlank()) {
            List<Item> found = visible();
            if (!found.isEmpty()) found.get(0).click.run();
            return true;
        }
        boolean typing = search.isFocused();
        if (!typing && VisualMod.MODULES.get(0).key().matchesKey(key, scan)) {
            close();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void bind(InputUtil.Key key) {
        binding.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        binding = null;
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
