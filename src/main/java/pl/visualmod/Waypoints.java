package pl.visualmod;

import net.minecraft.client.MinecraftClient;

import java.util.List;

public class Waypoints {
    public record Point(String name, int x, int y, int z, String world) {}

    private static boolean wasDead;

    private static String world() {
        MinecraftClient mc = MinecraftClient.getInstance();
        String server = mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address
                : mc.getServer() != null ? mc.getServer().getSaveProperties().getLevelName() : "?";
        return server + "|" + mc.world.getRegistryKey().getValue();
    }

    public static List<Point> here() {
        String w = world();
        return Config.d.points.stream().filter(p -> p.world().equals(w)).toList();
    }

    public static void add(String name) {
        add(name, MinecraftClient.getInstance().player.getBlockPos());
    }

    public static void add(String name, net.minecraft.util.math.BlockPos p) {
        remove(name);
        Config.d.points.add(new Point(name, p.getX(), p.getY(), p.getZ(), world()));
        VisualMod.msg("Waypoint „" + name + "”: " + p.getX() + " " + p.getY() + " " + p.getZ());
    }

    public static void remove(String name) {
        String w = world();
        Config.d.points.removeIf(p -> p.name().equals(name) && p.world().equals(w));
    }

    public static void tick(MinecraftClient mc) {
        boolean dead = mc.player.getHealth() <= 0;
        if (dead && !wasDead) add("Śmierć");
        wasDead = dead;
    }
}
