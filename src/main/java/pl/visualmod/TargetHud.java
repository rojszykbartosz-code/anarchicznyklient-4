package pl.visualmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

public class TargetHud {
    private static final Anim HEALTH = new Anim();

    // pozycję ustawia Hud, więc rysujemy od (0,0)
    public static void draw(DrawContext ctx, boolean preview) {
        MinecraftClient mc = MinecraftClient.getInstance();
        LivingEntity t = Effects.target();
        if (t == null && preview) t = mc.player;
        if (t == null) return;
        int x = 0, y = 0;
        Theme th = Theme.current();
        Ui.panel(ctx, x, y, 150, 56);
        if (t instanceof AbstractClientPlayerEntity player) {
            PlayerSkinDrawer.draw(ctx, player.getSkinTextures(), x + 6, y + 6, 26);
        }
        Ui.text(ctx, Ui.trim(t.getName().getString(), 106), x + 38, y + 5, th.text());
        double hearts = Math.ceil(t.getHealth() + t.getAbsorptionAmount()) / 2;
        Ui.text(ctx, hearts + " HP   Zbroja " + t.getArmor(), x + 38, y + 16, th.muted());
        float part = Math.min(1f, t.getHealth() / Math.max(1f, t.getMaxHealth()));
        Ui.round(ctx, x + 38, y + 29, 106, 3, 1, th.track());
        Ui.round(ctx, x + 38, y + 29, 106 * HEALTH.to(part, 120), 3, 1, Config.color(0));
        int ix = x + 38;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
                EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND}) {
            ItemStack stack = t.getEquippedStack(slot);
            if (stack.isEmpty()) continue;
            ctx.drawItem(stack, ix, y + 36);
            ctx.drawStackOverlay(mc.textRenderer, stack, ix, y + 36);
            ix += 18;
        }
    }
}
