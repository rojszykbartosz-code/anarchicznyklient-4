package pl.visualmod;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;


public class Render {
    public static void world(WorldRenderContext ctx) {
        Nametags.clear();
        if (!Config.d.tracers && !Config.d.esp && !Config.d.nametags && !Config.d.waypoints && !Config.d.jumpCircle && !Config.d.chinaHat && !Config.d.baseFinder && !Config.d.storageEsp
                && !Config.d.hitParticles && !Config.d.targetRing) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.player == null) return;
        Camera cam = ctx.camera();
        Vec3d c = cam.getPos();
        float delta = ctx.tickCounter().getTickDelta(false);
        MatrixStack ms = ctx.matrixStack();
        ms.push();
        Matrix4f m = ms.peek().getPositionMatrix();
        Vec3d start = Vec3d.fromPolar(cam.getPitch(), cam.getYaw());
        BufferBuilder buf = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.DEBUG_LINES, VertexFormats.POSITION_COLOR);

        for (Entity e : mc.world.getEntities()) {
            boolean player = e instanceof PlayerEntity;
            if (player ? !Config.d.players : !(Config.d.mobs && e instanceof HostileEntity)) continue;
            if (e == mc.player && !Freecam.active) continue;
            int color = player ? 0xFF55FFFF : 0xFFFF5555;
            if (Config.d.distColor) color = 0xFF000000 | java.awt.Color.HSBtoRGB(
                    Math.min(mc.player.distanceTo(e) / 64f, 1f) / 3f, 1f, 1f);
            if (e instanceof PlayerEntity pl && Friends.is(pl)) color = 0xFF55FF55;
            Vec3d p = e.getLerpedPos(delta).subtract(c);
            // odległość od postaci (nie od kamery freecama); własne ciało widać zawsze
            double dist = mc.player.distanceTo(e);
            boolean self = e == mc.player;
            if (Config.d.tracers && (self || inRange(dist, Config.d.tracerMin, Config.d.tracerMax))) line(buf, m, start, p.add(0, e.getHeight() / 2, 0), color);
            if (Config.d.esp && (self || inRange(dist, Config.d.espMin, Config.d.espMax))) {
                double w = e.getWidth() / 2;
                box(buf, m, new Box(p.x - w, p.y, p.z - w, p.x + w, p.y + e.getHeight(), p.z + w), color);
            }
        }

        if (Config.d.waypoints) {
            for (var w : Waypoints.here()) {
                Vec3d p = new Vec3d(w.x() + 0.5, w.y(), w.z() + 0.5).subtract(c);
                if (p.length() > 128) p = p.normalize().multiply(128);
                line(buf, m, p, p.add(0, 40, 0), 0xFFFFDD55);
            }
        }

        for (var s : Cheats.STORAGE) {
            Vec3d p = Vec3d.of(s.pos()).subtract(c);
            box(buf, m, new Box(p.x, p.y, p.z, p.x + 1, p.y + 1, p.z + 1), s.color());
        }

        if (Config.d.baseFinder && Config.d.bfMarkers) {
            for (var found : BaseFinder.FOUND) {
                Vec3d p = Vec3d.ofCenter(found.pos()).subtract(c);
                box(buf, m, new Box(p.x - 2, p.y - 2, p.z - 2, p.x + 2, p.y + 2, p.z + 2), 0xFF55FF55);
                line(buf, m, p, p.add(0, 100, 0), 0xFF55FF55);
            }
        }

        BuiltBuffer built = buf.endNullable();
        if (built != null) {
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferRenderer.drawWithGlobalProgram(built);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
        if (Config.d.nametags && Config.d.players) Nametags.project(mc, cam, ctx.projectionMatrix(), delta);
        if (Config.d.jumpCircle) circles(m, c);
        if (Config.d.chinaHat) hats(mc, m, c, delta);
        Sparks.world(m, cam, delta);
        ms.pop();
    }

    // świecące pierścienie: szybko rosną, potem łagodnie znikają
    private static void circles(Matrix4f m, Vec3d camera) {
        for (var circle : JumpCircles.LIST) {
            float age = (System.currentTimeMillis() - circle.time()) / (float) JumpCircles.life();
            if (age >= 1) continue;
            double grow = 1 - Math.pow(1 - age, 3);
            float fade = 1 - age * age;
            double radius = 0.2 + Config.d.jcRadius / 10.0 * grow;
            double width = Config.d.jcWidth / 100.0;
            Vec3d center = circle.pos().subtract(camera).add(0, 0.03, 0);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.depthMask(false);
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            // delikatne wypełnienie, poświata do środka, jasny brzeg, poświata na zewnątrz
            band(m, center, 0, radius, 0, (int) (45 * fade), age);
            band(m, center, Math.max(0, radius - width), radius, 0, (int) (235 * fade), age);
            band(m, center, radius, radius + width * 0.4, (int) (235 * fade), 0, age);
            if (Config.d.jcDouble) {
                double r = radius * 0.6;
                band(m, center, Math.max(0, r - width * 0.5), r, 0, (int) (170 * fade), age);
                band(m, center, r, r + width * 0.2, (int) (170 * fade), 0, age);
            }
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static void band(Matrix4f m, Vec3d c, double in, double out, int alphaIn, int alphaOut, float spin) {
        BufferBuilder strip = Tessellator.getInstance()
                .begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 72; i++) {
            double a = Math.PI * 2 * i / 72;
            // kolory przechodzą po obwodzie i się obracają
            int rgb = Config.color((int) (Math.abs((i / 72f + spin) % 1 - 0.5f) * 14)) & 0xFFFFFF;
            strip.vertex(m, (float) (c.x + Math.cos(a) * in), (float) c.y, (float) (c.z + Math.sin(a) * in))
                    .color(rgb | alphaIn << 24);
            strip.vertex(m, (float) (c.x + Math.cos(a) * out), (float) c.y, (float) (c.z + Math.sin(a) * out))
                    .color(rgb | alphaOut << 24);
        }
        BufferRenderer.drawWithGlobalProgram(strip.end());
    }

    // stożek nad głową: Twój (poza pierwszą osobą) i friendów
    private static void hats(MinecraftClient mc, Matrix4f m, Vec3d camera, float delta) {
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) {
                if (mc.options.getPerspective().isFirstPerson() && !Freecam.active) continue;
            } else if (!Friends.is(p)) continue;
            if (p.isInvisible()) continue;
            Vec3d base = p.getLerpedPos(delta).subtract(camera).add(0, p.getHeight() + 0.02, 0);
            BufferBuilder fan = Tessellator.getInstance()
                    .begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
            fan.vertex(m, (float) base.x, (float) base.y + 0.3f, (float) base.z)
                    .color((Config.color(0) & 0xFFFFFF) | 0xE0000000);
            for (int i = 0; i <= 48; i++) {
                double a = Math.PI * 2 * i / 48;
                fan.vertex(m, (float) (base.x + Math.cos(a) * 0.55), (float) base.y,
                        (float) (base.z + Math.sin(a) * 0.55))
                        .color((Config.color(i / 6) & 0xFFFFFF) | 0x90000000);
            }
            RenderSystem.enableBlend();
            RenderSystem.disableCull();
            RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
            BufferRenderer.drawWithGlobalProgram(fan.end());
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
    }

    private static boolean inRange(double dist, int min, int max) {
        return dist >= min && dist <= max;
    }

    private static void line(BufferBuilder b, Matrix4f m, Vec3d a, Vec3d z, int color) {
        b.vertex(m, (float) a.x, (float) a.y, (float) a.z).color(color);
        b.vertex(m, (float) z.x, (float) z.y, (float) z.z).color(color);
    }

    private static void box(BufferBuilder b, Matrix4f m, Box x, int color) {
        for (int i = 0; i < 8; i++) {
            for (int bit = 1; bit <= 4; bit <<= 1) {
                if ((i & bit) == 0) line(b, m, corner(x, i), corner(x, i | bit), color);
            }
        }
    }

    private static Vec3d corner(Box b, int i) {
        return new Vec3d((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY,
                (i & 4) == 0 ? b.minZ : b.maxZ);
    }
}
