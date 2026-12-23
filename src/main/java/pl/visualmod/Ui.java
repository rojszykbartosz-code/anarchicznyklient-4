package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

// wspólny wygląd: czcionka Inter, gładkie zaokrąglenia, panele i przełączniki
public class Ui {
    private static final Style FONT = Style.EMPTY.withFont(Identifier.of("visualmod", "ui"));

    private static Text styled(String s) { return Text.literal(s).setStyle(FONT); }

    public static int width(String s) { return MinecraftClient.getInstance().textRenderer.getWidth(styled(s)); }

    public static void text(DrawContext ctx, String s, int x, int y, int color) {
        ctx.drawText(MinecraftClient.getInstance().textRenderer, styled(s), x, y, color, false);
    }

    public static void right(DrawContext ctx, String s, int x, int y, int color) {
        text(ctx, s, x - width(s), y, color);
    }

    public static void center(DrawContext ctx, String s, int x, int y, int color) {
        text(ctx, s, x - width(s) / 2, y, color);
    }

    public static String trim(String s, int max) {
        if (width(s) <= max) return s;
        int end = s.length();
        while (end > 0 && width(s.substring(0, end) + "…") > max) end--;
        return s.substring(0, end) + "…";
    }

    public static int alpha(int color, int a) { return (color & 0xFFFFFF) | (a << 24); }

    // rysowany w prawdziwych pikselach ekranu, z wygładzonymi rogami
    public static void round(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
        double s = MinecraftClient.getInstance().getWindow().getScaleFactor();
        int px = (int) Math.round(x * s), py = (int) Math.round(y * s);
        int pw = (int) Math.round(w * s), ph = (int) Math.round(h * s);
        if (pw <= 0 || ph <= 0) return;
        int pr = Math.min((int) Math.round(Math.min(r, Config.d.corners) * s), Math.min(pw, ph) / 2);
        ctx.getMatrices().push();
        ctx.getMatrices().scale((float) (1 / s), (float) (1 / s), 1);
        ctx.fill(px, py + pr, px + pw, py + ph - pr, color);
        for (int i = 0; i < pr; i++) {
            double dy = pr - i - 0.5;
            double cut = pr - Math.sqrt(pr * pr - dy * dy);
            int full = (int) Math.ceil(cut);
            int edge = alpha(color, (int) ((color >>> 24) * (full - cut)));
            for (int yy : new int[]{py + i, py + ph - 1 - i}) {
                ctx.fill(px + full, yy, px + pw - full, yy + 1, color);
                if (full > 0 && edge >>> 24 > 0) {
                    ctx.fill(px + full - 1, yy, px + full, yy + 1, edge);
                    ctx.fill(px + pw - full, yy, px + pw - full + 1, yy + 1, edge);
                }
            }
        }
        ctx.getMatrices().pop();
    }

    // tło elementu HUD w kolorach motywu, z cienką obwódką
    public static void panel(DrawContext ctx, int x, int y, int w, int h) {
        Theme th = Theme.current();
        round(ctx, x, y, w, h, 8, alpha(th.track(), 0xB0));
        round(ctx, x + 1, y + 1, w - 2, h - 2, 7, alpha(th.window(), Config.d.opacity * 235 / 100));
    }

    // t: 0 = wyłączony, 1 = włączony
    public static void toggle(DrawContext ctx, int x, int y, float t) {
        int off = Theme.current().track(), on = Config.color(0), mixed = 0;
        for (int s = 0; s < 32; s += 8) {
            int a = off >>> s & 255, b = on >>> s & 255;
            mixed |= (int) (a + (b - a) * t) << s;
        }
        round(ctx, x, y, 18, 10, 5, mixed);
        round(ctx, x + 1 + Math.round(8 * t), y + 1, 8, 8, 4, 0xFFFFFFFF);
    }
}
