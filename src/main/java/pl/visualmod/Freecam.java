package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class Freecam {
    public static boolean active;
    public static Vec3d pos = Vec3d.ZERO, prev = Vec3d.ZERO;
    public static float yaw, pitch;

    public static void toggle() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (active) { disable(mc); return; }
        pos = prev = mc.player.getEyePos();
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        mc.chunkCullingEnabled = false;
        active = true;
    }

    public static void disable(MinecraftClient mc) {
        if (!active) return;
        active = false;
        mc.chunkCullingEnabled = true;
    }

    public static void look(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = MathHelper.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        if (!mc.player.isAlive()) { disable(mc); return; }
        prev = pos;
        if (mc.currentScreen != null) return;
        double step = mc.options.sprintKey.isPressed() ? Config.d.speed * 2.5 : Config.d.speed;
        Vec3d f = Vec3d.fromPolar(0, yaw), r = Vec3d.fromPolar(0, yaw + 90), m = Vec3d.ZERO;
        if (mc.options.forwardKey.isPressed()) m = m.add(f);
        if (mc.options.backKey.isPressed()) m = m.subtract(f);
        if (mc.options.rightKey.isPressed()) m = m.add(r);
        if (mc.options.leftKey.isPressed()) m = m.subtract(r);
        if (mc.options.jumpKey.isPressed()) m = m.add(0, 1, 0);
        if (mc.options.sneakKey.isPressed()) m = m.add(0, -1, 0);
        if (m.lengthSquared() > 0) pos = pos.add(m.normalize().multiply(step));
    }
}
