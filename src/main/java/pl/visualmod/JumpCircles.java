package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class JumpCircles {
    public record Circle(Vec3d pos, long time) {}

    public static long life() { return Config.d.jcTime * 100L; }
    public static final List<Circle> LIST = new ArrayList<>();
    private static boolean wasOnGround;
    private static Vec3d ground = Vec3d.ZERO;

    public static void tick(MinecraftClient mc) {
        LIST.removeIf(c -> System.currentTimeMillis() - c.time() > life());
        boolean onGround = mc.player.isOnGround();
        // skok: przed chwilą na ziemi, teraz w powietrzu i leci w górę
        if (Config.d.jumpCircle && wasOnGround && !onGround && mc.player.getVelocity().y > 0) {
            LIST.add(new Circle(ground, System.currentTimeMillis()));
        }
        if (Config.d.jumpCircle && Config.d.jcLand && !wasOnGround && onGround) {
            LIST.add(new Circle(mc.player.getPos(), System.currentTimeMillis()));
        }
        wasOnGround = onGround;
        if (onGround) ground = mc.player.getPos();
    }
}
