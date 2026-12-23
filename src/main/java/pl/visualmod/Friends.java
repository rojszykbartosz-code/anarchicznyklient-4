package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class Friends {
    public static boolean is(PlayerEntity p) {
        return Config.d.friends.contains(p.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT));
    }

    public static void add(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (!Config.d.friends.contains(n)) Config.d.friends.add(n);
        VisualMod.msg("Friend dodany: " + name);
    }

    public static void remove(String name) {
        boolean ok = Config.d.friends.remove(name.toLowerCase(java.util.Locale.ROOT));
        VisualMod.msg(ok ? "Friend usunięty: " + name : "Nie ma takiego frienda: " + name);
    }

    public static void list() {
        VisualMod.msg(Config.d.friends.isEmpty() ? "Brak friendów." : "Friendzi: " + String.join(", ", Config.d.friends));
    }

    // gracz najbliżej celownika (stożek ok. 5 stopni)
    public static void toggleAimed() {
        MinecraftClient mc = MinecraftClient.getInstance();
        Vec3d eye = mc.player.getEyePos(), look = mc.player.getRotationVec(1);
        PlayerEntity best = null;
        double bestDot = 0.996;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double dot = p.getBoundingBox().getCenter().subtract(eye).normalize().dotProduct(look);
            if (dot > bestDot) { bestDot = dot; best = p; }
        }
        if (best == null) VisualMod.msg("Wyceluj w gracza.");
        else if (is(best)) remove(best.getGameProfile().getName());
        else add(best.getGameProfile().getName());
    }
}
