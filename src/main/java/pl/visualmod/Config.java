package pl.visualmod;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    public static class Data {
        public boolean noPush, tracers, esp, fullbright, hud = true, armor = true, keys = true;
        public boolean players = true, mobs = true, waypoints = true;
        public double speed = 0.6;
        public int zoom = 4;
        public boolean newLook;
        public boolean hitSound, notifications = true, mention = true, hideNick;
        public int hitSoundType, hitVolume = 60;
        public String fakeNick = "Gracz";
        public boolean musicHud = true, musicShuffle;
        public int musicVolume = 60;
        public boolean showTitle, showPing, showFps = true, showXyz = true, showDir = true, showPoints = true;
        public boolean targetRing, hitMarker, crosshair;
        public int sparkStyle, sparkCount = 18, sparkSize = 12, crossGap = 3, crossLen = 4;
        public boolean lookToggle, jcDouble = true, jcLand;
        public int lookDist = 4, jcRadius = 16, jcTime = 12, jcWidth = 30;
        public boolean tagHealth = true, tagBar = true, tagArmor = true, tagItems = true, tagDist = true;
        public int tagScale = 100, tagBg = 65;
        public int tracerMin = 0, tracerMax = 512;
        public int espMin = 0, espMax = 512;
        public int color = 5;
        public boolean nametags, distColor, toggleSprint;
        public boolean viewmodel;
        public int vmX, vmY, vmZ, vmScale = 100, vmRotX, vmRotY, vmRotZ;
        public boolean jumpCircle;
        public boolean lowFire, noHurtCam, chinaHat, trail, hitParticles, targetHud;
        public boolean mouseTweaks = true, animations = true, dim = true;
        public int theme, corners = 10, opacity = 95;
        public boolean lowShield, effects = true, shulker = true;
        public boolean infoHud = true, moduleList = true, playlist = true;
        public int uiVersion;
        public boolean rounded;
        public boolean autoTotem, autoArmor, autoTool, storageEsp, autoRepair, noFall;
        public int repairAt = 100;
        public boolean uiSounds = true;
        public boolean warn = true, warnSound = true, warnPick = true, warnSword = true, warnElytra = true;
        public boolean warnHelmet = true, warnChest = true, warnLegs = true, warnBoots = true;
        public int warnPercent = 10;
        public java.util.Map<String, float[]> hudPos = new java.util.HashMap<>();
        public boolean baseFinder, bfShulkers = true, bfFarms = true, bfMarkers = true;
        public int bfMin = 5, bfRadius = 50;
        public List<String> friends = new ArrayList<>();
        public List<Waypoints.Point> points = new ArrayList<>();
    }

    public static Data d = new Data();
    private static final Gson GSON = new Gson();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualmod.json");
    private static String last = "";
    private static final String[] NAMES = {"Tęcza", "Róż", "Niebieski", "Zielony", "Pomarańcz", "Czerwony", "Fiolet"};
    private static final int[] COLORS = {0, 0xFFE47AB0, 0xFF5B8CFF, 0xFF3FBF8F, 0xFFE8A04C, 0xFFE5596A, 0xFF8B7CF6};

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                Data read = GSON.fromJson(Files.readString(FILE), Data.class);
                if (read != null) d = read;
            }
            // jednorazowo ustawia mocniejsze zaokrąglenie
            if (!d.rounded) {
                d.rounded = true;
                d.corners = 10;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        String json = GSON.toJson(d);
        if (json.equals(last)) return;
        try {
            Files.writeString(FILE, json);
            last = json;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String colorName() { return NAMES[d.color % NAMES.length]; }

    public static void nextColor() { d.color = (d.color + 1) % COLORS.length; }

    // kolor do podglądu motywu; tęcza pokazuje się jako animowana
    public static int paletteColor(int index) {
        int c = COLORS[index];
        if (c != 0) return c;
        return 0xFF000000 | java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f, 0.6f, 1f);
    }

    public static int color(int i) {
        int c = COLORS[d.color % COLORS.length];
        if (c != 0) return c;
        float h = (System.currentTimeMillis() % 4000) / 4000f + i * 0.07f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.6f, 1f);
    }
}
