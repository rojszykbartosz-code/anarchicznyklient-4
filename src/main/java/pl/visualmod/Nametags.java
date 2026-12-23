package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;

public class Nametags {
    private record Tag(PlayerEntity player, int x, int y, int dist) {}

    private static final List<Tag> TAGS = new ArrayList<>();
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND};

    public static void clear() { TAGS.clear(); }

    // przelicza pozycję nad głową gracza na współrzędne ekranu
    public static void project(MinecraftClient mc, Camera cam, Matrix4f projection, float delta) {
        Quaternionf inverse = new Quaternionf(cam.getRotation()).conjugate();
        for (PlayerEntity p : mc.world.getPlayers()) {
            double dist = mc.player.distanceTo(p);
            if (p == mc.player || dist < Config.d.espMin || dist > Config.d.espMax) continue;
            Vec3d pos = p.getLerpedPos(delta).subtract(cam.getPos()).add(0, p.getHeight() + 0.6, 0);
            Vector3f view = new Vector3f((float) pos.x, (float) pos.y, (float) pos.z).rotate(inverse);
            Vector4f clip = projection.transform(new Vector4f(view.x, view.y, view.z, 1));
            if (clip.w <= 0) continue; // za kamerą
            int x = (int) ((clip.x / clip.w * 0.5f + 0.5f) * mc.getWindow().getScaledWidth());
            int y = (int) ((0.5f - clip.y / clip.w * 0.5f) * mc.getWindow().getScaledHeight());
            TAGS.add(new Tag(p, x, y, (int) dist));
        }
    }

    public static void draw(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.d.nametags || mc.world == null || mc.options.hudHidden) return;
        // od najdalszych, żeby bliższe były na wierzchu
        TAGS.sort((a, b) -> b.dist() - a.dist());
        for (Tag t : TAGS) {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(t.x(), t.y(), 0);
            float scale = Config.d.tagScale / 100f;
            ctx.getMatrices().scale(scale, scale, 1);
            tag(ctx, mc, t);
            ctx.getMatrices().pop();
        }
    }

    // rysowane w górę od punktu (0,0) nad głową
    private static void tag(DrawContext ctx, MinecraftClient mc, Tag t) {
        PlayerEntity p = t.player();
        boolean friend = Friends.is(p);
        // bez limitu: tyle serc, ile wyśle serwer
        float health = p.getHealth() + p.getAbsorptionAmount();
        double hearts = Math.ceil(health) / 2;
        float ratio = Math.max(0, Math.min(1, p.getHealth() / Math.max(1f, p.getMaxHealth())));
        int healthColor = 0xFF000000 | java.awt.Color.HSBtoRGB(ratio / 3f, 0.75f, 1f);

        String name = p.getGameProfile().getName();
        String hp = Config.d.tagHealth
                ? "  " + (hearts % 1 == 0 ? String.valueOf((int) hearts) : String.valueOf(hearts)) + " ❤" : "";
        String extra = (Config.d.tagArmor ? "  ⛨ " + p.getArmor() : "")
                + (Config.d.tagDist ? "  " + t.dist() + "m" : "");

        int nameW = mc.textRenderer.getWidth(name), hpW = mc.textRenderer.getWidth(hp);
        int w = nameW + hpW + mc.textRenderer.getWidth(extra) + 10;
        int x = -w / 2, y = -16;
        int bg = (Config.d.tagBg * 255 / 100) << 24 | 0x101018;
        // tło ze ściętymi rogami i kreska w kolorze akcentu
        ctx.fill(x + 1, y, x + w - 1, y + 15, bg);
        ctx.fill(x, y + 1, x + 1, y + 14, bg);
        ctx.fill(x + w - 1, y + 1, x + w, y + 14, bg);
        ctx.fill(x + 1, y, x + w - 1, y + 1, friend ? 0xFF55FF88 : Config.color(0));

        ctx.drawTextWithShadow(mc.textRenderer, name, x + 5, y + 4, friend ? 0xFF55FF88 : 0xFFFFFFFF);
        ctx.drawTextWithShadow(mc.textRenderer, hp, x + 5 + nameW, y + 4, healthColor);
        ctx.drawTextWithShadow(mc.textRenderer, extra, x + 5 + nameW + hpW, y + 4, 0xFFAAB4C8);

        if (Config.d.tagBar) {
            ctx.fill(x + 2, y + 13, x + w - 2, y + 15, 0xA0000000);
            ctx.fill(x + 2, y + 13, x + 2 + (int) ((w - 4) * ratio), y + 15, healthColor);
        }

        if (!Config.d.tagItems) return;
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = p.getEquippedStack(slot);
            if (!stack.isEmpty()) items.add(stack);
        }
        int ix = -items.size() * 9;
        for (ItemStack stack : items) {
            ctx.fill(ix, y - 19, ix + 17, y - 2, bg);
            ctx.drawItem(stack, ix + 1, y - 18);
            ctx.drawStackOverlay(mc.textRenderer, stack, ix + 1, y - 18);
            ix += 18;
        }
    }
}
