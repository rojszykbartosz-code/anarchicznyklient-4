package pl.visualmod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

// cząsteczki bicia, pierścień na celu, hit marker i celownik
public class Sparks {
    private record Spark(Vec3d start, Vec3d velocity, long born, int hue) {}

    private static final List<Spark> LIST = new ArrayList<>();
    private static final long LIFE = 900;
    private static long hitAt;

    public static void clear() {
        LIST.clear();
        hitAt = 0;
    }

    public static void hit(Entity e) {
        long now = System.currentTimeMillis();
        hitAt = now;
        if (!Config.d.hitParticles) return;
        Vec3d center = e.getPos().add(0, e.getHeight() * 0.6, 0);
        for (int i = 0; i < Config.d.sparkCount; i++) {
            double a = Math.random() * Math.PI * 2, speed = 1 + Math.random() * 2;
            Vec3d v = new Vec3d(Math.cos(a) * speed, Math.random() * 3, Math.sin(a) * speed);
            LIST.add(new Spark(center, v, now, i));
        }
        while (LIST.size() > 400) LIST.remove(0);
    }

    public static void world(Matrix4f m, Camera cam, float delta) {
        long now = System.currentTimeMillis();
        LIST.removeIf(s -> now - s.born() >= LIFE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        Vector3f right = new Vector3f(1, 0, 0).rotate(cam.getRotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(cam.getRotation());
        for (Spark s : LIST) {
            float t = (now - s.born()) / 1000f, fade = 1 - (now - s.born()) / (float) LIFE;
            // lot z grawitacją, liczony z czasu, więc płynny przy każdym FPS
            Vec3d p = s.start().add(s.velocity().multiply(t)).add(0, -4 * t * t, 0).subtract(cam.getPos());
            shape(m, p, right, up, Config.d.sparkSize / 100f * (0.4f + 0.6f * fade),
                    Config.color(s.hue()) & 0xFFFFFF, (int) (255 * fade));
        }
        LivingEntity target = Config.d.targetRing ? Effects.target() : null;
        if (target != null) {
            double h = (Math.sin(now / 350.0) + 1) / 2 * target.getHeight();
            Vec3d base = target.getLerpedPos(delta).subtract(cam.getPos()).add(0, h, 0);
            for (int i = 0; i < 48; i++) {
                double a = Math.PI * 2 * i / 48 + now / 500.0;
                Vec3d p = base.add(Math.cos(a) * target.getWidth(), 0, Math.sin(a) * target.getWidth());
                shape(m, p, right, up, 0.07f, Config.color(i / 4) & 0xFFFFFF, 210);
            }
        }
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    // 0 = gwiazdka, 1 = świecąca kulka, 2 = serce
    private static void shape(Matrix4f m, Vec3d c, Vector3f right, Vector3f up, float size, int rgb, int alpha) {
        BufferBuilder fan = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        fan.vertex(m, (float) c.x, (float) c.y, (float) c.z).color(rgb | alpha << 24);
        int style = Config.d.sparkStyle;
        for (int i = 0; i <= 24; i++) {
            double a = Math.PI * 2 * i / 24;
            double x = Math.cos(a), y = Math.sin(a);
            if (style == 0 && i % 6 != 0) {
                x *= 0.25;
                y *= 0.25;
            } else if (style == 2) {
                x = Math.pow(Math.sin(a), 3);
                y = (13 * Math.cos(a) - 5 * Math.cos(2 * a) - 2 * Math.cos(3 * a) - Math.cos(4 * a)) / 16;
            }
            float px = (float) x * size, py = (float) y * size;
            int edge = style == 1 ? 0 : alpha * 2 / 3;
            fan.vertex(m, (float) c.x + right.x * px + up.x * py, (float) c.y + right.y * px + up.y * py,
                    (float) c.z + right.z * px + up.z * py).color(rgb | edge << 24);
        }
        BufferRenderer.drawWithGlobalProgram(fan.end());
    }

    // F3 i widok z trzeciej osoby zostają jak w Minecrafcie
    public static boolean customCrosshair() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return Config.d.crosshair && mc.player != null && mc.options.getPerspective().isFirstPerson()
                && !mc.getDebugHud().shouldShowDebugHud();
    }

    public static void hud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden
                || mc.currentScreen != null && !(mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen)) return;
        int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() / 2;
        if (customCrosshair()) {
            // pasek ładowania ataku, bo znika razem z celownikiem Minecrafta
            float ready = mc.player.getAttackCooldownProgress(0);
            if (ready < 1) {
                int below = y + Config.d.crossGap + Config.d.crossLen + 4;
                ctx.fill(x - 7, below, x + 8, below + 2, 0x80000000);
                ctx.fill(x - 7, below, x - 7 + (int) (15 * ready), below + 2, -1);
            }
            int gap = Config.d.crossGap, len = Config.d.crossLen, color = Config.color(0);
            ctx.fill(x - gap - len, y, x - gap, y + 1, color);
            ctx.fill(x + gap + 1, y, x + gap + len + 1, y + 1, color);
            ctx.fill(x, y - gap - len, x + 1, y - gap, color);
            ctx.fill(x, y + gap + 1, x + 1, y + gap + len + 1, color);
        }
        if (Config.d.hitMarker && System.currentTimeMillis() - hitAt < 250) {
            for (int i = 4; i < 9; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) ctx.fill(x + i * sx, y + i * sy, x + i * sx + 1, y + i * sy + 1, -1);
                }
            }
        }
    }
}
